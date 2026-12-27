# Builds

CI builds every push and produces `app-debug.apk` as an artifact.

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

- This key is only for test builds from CI. Google Play gets a different key
  that is never shared with the workflow.
- If the test key is lost, create a new one and add the new secrets. One more
  clean install (uninstall the old app, which erases its data) will then be
  needed.
