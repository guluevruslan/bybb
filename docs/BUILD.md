# Builds

CI builds every push and produces `app-debug.apk` as an artifact.

## Coverage

Line coverage of `core` and `data` is measured with Kover (`org.jetbrains.kotlinx.kover`). Run it locally after the
tests:

```sh
./gradlew :core:koverLog :data:koverLog
./gradlew :core:koverXmlReport :data:koverXmlReport :core:koverHtmlReport :data:koverHtmlReport
```

`koverLog` prints the total line coverage of each module. The XML reports go to `core/build/reports/kover/report.xml`
and `data/build/reports/kover/report.xml`; the HTML reports open at `core/build/reports/kover/html/index.html` and
`data/build/reports/kover/html/index.html`. Generated code is excluded: Room `*_Impl` classes (including nested
classes) and the `androidx.room3` package. There is no coverage minimum yet, so the build never fails because of
coverage.

`ui` is not measured: its Compose tests are heavy and run only in GitHub Actions, where the coverage step does not
run them a second time. The CI `Build` workflow generates the `core` and `data` reports in the same Gradle invocation
as the main build and prints both numbers as a notice and in the job summary; a missing report is reported as
missing and does not fail the job.

## Pull requests

The workflow `Build` also checks pull requests, including pull requests from
forks, with the same job. A pull request from a branch of this repository is
already checked by `push`, so the job skips it.

A `pull_request` run gets no secret. The test signing key is not prepared and
the build signs the debug APK with the debug key of the run, as it does when
the secret is missing. Because of that, the debug APK of a pull request does not
install over builds signed with the test key (and the other way round); uninstall
the old app before installing it, which erases its data. The artifact of a pull
request is named `app-debug-pr`.

## Release check

The workflow `Release check` runs on pushes to `main` and to branches named
`release/**`, and on manual `workflow_dispatch`. It builds the release APK and
bundle shrunk by R8 (`isMinifyEnabled` and `isShrinkResources` in
`app/build.gradle.kts`), then installs the APK on an emulator and checks that
the app starts, starts again after a force-stop, and survives turning the
screen. It also fails when logcat holds a fatal exception or an ANR of the app.
Screenshots, logcat and `mapping.txt` are kept as the `release-check` artifact
for 7 days; the APK and the bundle are not uploaded.

The APK is signed with a throwaway key generated for each run and thrown away
with the runner, so no repository secret is used and nobody can install the
artifact. When the shrunk build crashes, the stack trace is mapped with
`mapping.txt` and fixed with a narrow rule in `app/proguard-rules.pro` that
explains why the class or member must be kept.

## iOS check

The workflow `iOS` runs separately from the Android build, on a macOS runner. It
runs on pushes to `main` and to branches named `ios/**`, and on manual
`workflow_dispatch`. It compiles `core`, `data` and `ui` for `iosArm64` and `iosSimulatorArm64` and runs
the common tests of `core` and `data` on the iOS simulator. It needs no signing,
no Apple account and no app shell yet.

The iOS targets exist only when Gradle gets `-Pios=true`; the workflow sets it
and caches `~/.konan`. Without the property the default build has no iOS target,
task or Kotlin/Native download, so builds on Linux work as before. Kotlin/Native
cannot run on Linux ARM64, so the iOS check never runs on the development machine.

## Test signing key

Without a test key every run signs the debug APK with a new debug key, so a new
build does not install over the old one and the app data is lost. To keep builds
installable over each other, the repository owner creates one permanent key and
stores it only in GitHub secrets. The key, its password and its fingerprint must
never appear in the repository or in the log.

### Create the key

Run on your own machine, in a folder outside the repository. `keytool` asks for the
password itself, so it does not stay in the shell history. The alias must be `bybb-test`:

```sh
mkdir -p ~/bybb-signing && cd ~/bybb-signing && umask 077
keytool -genkeypair -keystore test.p12 -storetype PKCS12 -alias bybb-test \
  -keyalg RSA -keysize 4096 -validity 10000 -dname 'CN=bybb test builds'
base64 -w0 test.p12 > test.p12.b64
```

On macOS use `base64 -i test.p12 -o test.p12.b64`. Keep a copy of `test.p12` and the password
in a safe place (a password manager) and delete `test.p12.b64` after adding the secret.

### Add the secrets

In the GitHub repository: Settings → Secrets and variables → Actions → New
repository secret.

- `TEST_KEYSTORE_BASE64`: the contents of `test.p12.b64` (the PKCS12 file in
  base64).
- `TEST_KEYSTORE_PASSWORD`: the same password for the store and the key.

The workflow decodes the key to a temporary file, signs the debug build with it,
checks the signature with `apksigner verify` and deletes the file at the end of
the run. When `TEST_KEYSTORE_BASE64` is missing, the build uses the debug key of
the run and logs a notice.

The debug build gets version code `${{ github.run_number }}` and version name
`1.0-test.<versionCode>`, so a newer build installs over an older one.

### Notes

- This key is only for test builds from CI. Google holds the app signing key
  (Play App Signing); the release workflow has only the upload key, stored in
  the `android-release` environment. The key and its password must never appear
  in the repository or in the log.
- If the test key is lost, create a new one and add the new secrets. One more
  clean install (uninstall the old app, which erases its data) will then be
  needed.

## Release for Android

A release is made from a git tag `android-MAJOR.MINOR.PATCH` whose commit is in
`main`:

```sh
git tag android-1.0.0 <commit-on-main>
git push origin android-1.0.0
```

Only the tag `android-MAJOR.MINOR.PATCH` starts the workflow `Release Android`:
no leading zeros, `MAJOR` 1..2000, `MINOR` and `PATCH` 0..999. The tag must be
on `main`. Pushing any other tag or a tag of another branch changes nothing or
fails the job with a clear message.

The version name comes from the tag. The version code is counted from the three
numbers:

```
VERSION_CODE = MAJOR * 1000000 + MINOR * 1000 + PATCH
```

so `android-1.0.0` is version code `1000000` and `android-1.12.3` is `1012003`;
a newer version always has a higher code.

The job runs in the GitHub environment `android-release`, where the signing
secrets are readable:

- `UPLOAD_KEYSTORE_BASE64`: the upload key store (PKCS12) in base64.
- `UPLOAD_KEYSTORE_PASSWORD`: the password of the store and of the key.
- `UPLOAD_KEY_ALIAS`: the alias of the upload key.

A missing secret fails the job at once and names only the missing secret. The
key store is written to the runner's temporary folder, removed at the end of the
run, and no secret value is printed. The workflow performs the same build, unit
tests and lint as the normal build, then builds the signed release bundle and
checks its signature. The certificate SHA-256, version name and version code
are printed as a job notice.

The artifact `android-release` holds `app-release.aab` (at
`app/build/outputs/bundle/release/app-release.aab` in the build) and
`mapping.txt`, and is kept for 90 days. The workflow does not upload to Google
Play: releases there are uploaded by hand from this artifact.
