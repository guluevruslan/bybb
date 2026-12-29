# bybb

Build Your Beautiful Body: a diary of workouts, body measurements, food, supplements and vitamins for Android.
Everything stays on the phone: no account, no ads, no analytics, and no permission to use the internet.

<p>
<img src="docs/store/screens/store-1-log-en.png" width="200" alt="Logging a set">
<img src="docs/store/screens/store-2-home-en.png" width="200" alt="Programs">
<img src="docs/store/screens/store-3-food-en.png" width="200" alt="Food diary">
<img src="docs/store/screens/store-7-calendar-en.png" width="200" alt="Calendar">
</p>

- 120 exercises with animated figures, your own exercises, programs with a schedule, rest and exercise timers
- Food diary with calories, protein, fat and carbohydrates, your own products and dishes
- Weight and measurements with charts
- Supplements and vitamins with optional reminders
- Backup to a file, with a password if you wish
- Light and dark theme, English and Russian

## Status

The first version for Google Play is being prepared. An iOS version is planned; the shared code already builds for it.

The app needs Android 10 or newer.

## For developers

Kotlin Multiplatform and Compose Multiplatform. The modules:

| Module | What is in it |
|---|---|
| `core` | rules and calculations, pure Kotlin |
| `data` | the Room database and backups |
| `ui` | the screens |
| `app` | the Android app: notifications, alarms, files |

- [CONTRIBUTING.md](CONTRIBUTING.md): how to build, check and propose a change
- [docs/DESIGN.md](docs/DESIGN.md): what we build and why
- [docs/UI_GUIDELINES.md](docs/UI_GUIDELINES.md): how the screens look and behave
- [docs/DATABASE.md](docs/DATABASE.md): the tables and the rules for changing them
- [docs/BUILD.md](docs/BUILD.md): the checks on GitHub and the releases

## Privacy

[Privacy policy](docs/PRIVACY.md), [for iPhone](docs/PRIVACY_IOS.md)

## License

[MIT](LICENSE). The fonts have their own licenses, see [licenses](licenses).
