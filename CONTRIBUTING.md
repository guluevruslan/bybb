# Contributing

Thank you for the interest. Bug reports, ideas and pull requests are welcome, in English or in Russian.

## Before you write code

- **A bug:** open an issue with the phone, the Android version, the version of the app and the steps. Remove personal data
  from screenshots, and never attach a backup file: it holds your whole diary.
- **A new feature or a visible change:** open an issue first. What we build is described in [docs/DESIGN.md](docs/DESIGN.md),
  and some things are left out on purpose.
- **A small fix:** a pull request is enough.

Decisions that do not change:

- All data stays on the phone. No account, no analytics, no ads, no permission to use the internet.
- The app gives no medical advice and has no section for medicines.
- Android 10 is the oldest supported version.

## Build

You need JDK 21 or newer. For the app itself you also need the Android SDK and the variable `ANDROID_HOME`; without it Gradle
builds only the shared modules.

```sh
./gradlew ktlintCheck :core:build :data:build :ui:jvmTestClasses   # style, shared code and its tests
./gradlew :app:assembleDebug                                       # the app, needs ANDROID_HOME
./gradlew :ui:jvmTest -PuiTests=true                               # screen tests, need several GB of memory
```

The screen tests are switched off by default because they can hang a small computer. GitHub runs them for every pull request,
so you do not have to.

## Rules for the code

- Comments, commits and documents are in English. Texts of the interface exist in both languages, English and Russian.
- The style is checked by ktlint. `./gradlew ktlintFormat` corrects most findings.
- A change of behaviour comes with a test. Tests of coroutines use virtual time, without real delays.
- Screens follow [docs/UI_GUIDELINES.md](docs/UI_GUIDELINES.md) and work at a width of 320 dp, with a big font, in both themes.
- Rules and calculations go into `core`, not into the screens.
- The database: read "Rules for changes" in [docs/DATABASE.md](docs/DATABASE.md) first. The files of released versions in
  `data/schemas` never change.
- A new library needs a reason in the pull request.

## Pull requests

1. Fork the repository and make a branch from `main`.
2. Keep one topic in one pull request.
3. Describe what changes for the user and how you checked it. For a screen add pictures before and after.
4. Wait for the check `Build`. For a first contribution the maintainer has to start it by hand.

The check of a pull request has no access to signing keys, so its APK does not install over another build of the app.

By contributing you agree that your work is published under the [MIT license](LICENSE).

## Security

If you find a problem that puts the data of people at risk, please do not open a public issue. Write to
guluevruslan@yandex.ru.
