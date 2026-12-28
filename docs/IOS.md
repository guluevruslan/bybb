# iOS version

The plan for the iOS app. What we build is the same as on Android, see [DESIGN.md](DESIGN.md); this file is only about the
differences.

## Decisions

- The screens, the database and the calculations are shared. The iOS app is a thin shell in the folder `iosApp`, written in
  Swift only where Kotlin has no way to the system.
- The Xcode project is not kept in the repository. It is made from `iosApp/project.yml` with XcodeGen, so that changes can be read.
- Oldest version: iOS 16. Phones only, portrait and landscape.
- Bundle id: `io.github.guluevruslan.bybb`, version from the tag `ios-MAJOR.MINOR.PATCH`.
- Everything is built on GitHub (`macos-26`, Xcode 26): the development machine cannot build for iOS. Apple accepts only
  uploads made with the iOS 26 SDK or newer ([requirements](https://developer.apple.com/support/upcoming-requirements/)).
- The paid Apple account is not needed until TestFlight. Until then the app runs on the simulator.

## What is different on iOS

| Subject | Android | iOS |
|---|---|---|
| Reminders | an alarm wakes the app, which then looks what is due | the app cannot be woken: all notifications are planned ahead |
| Number of reminders | no limit in practice | at most 64 waiting; the nearest are planned, and planned again at every start and change |
| End of rest | a service with a running countdown | a notification with a sound, planned when the rest starts and cancelled when it ends early |
| Countdown on the lock screen | in the notification | a Live Activity, after the first version |
| Buttons of a reminder | "Taken", "In 30 minutes", "Skip" | the same, as actions of a notification category |
| App lock | fingerprint, face or the phone code | Face ID, Touch ID or the phone code |
| Backup file | system file window | system file window; the same `.bybb` format in both directions |
| Encryption of a backup | Java cryptography | CryptoKit and CommonCrypto in Swift, behind the interface `BackupCrypto` |
| Cloud copy of the system | switched off | the database is excluded from the iCloud backup of the phone |

## Steps

1. **Shell.** `iosApp`, the shared framework, the database in the folder of the app, the first screen. CI starts the app on a
   simulator and keeps pictures.
2. **Common start.** Opening the database, the repositories and the background work move from `BybbApplication` to shared code.
3. **Planners.** The rules of reminders and of the rest signal move from `app` to `core`; a new rule plans at most 64
   notifications ahead.
4. **Notifications.** Reminders with actions, the end of rest and of timers, permission.
5. **Lock and settings.** Face ID, hidden content in the app switcher, theme, language, screen kept on during a workout.
6. **Backup.** Encryption, file window; the same golden files are read by both systems.
7. **Look.** All screens on small and big iPhones, safe areas, keyboard, swipe back, VoiceOver.
8. **TestFlight.** The Apple account, the workflow for tags `ios-*`, the test on a real iPhone.

Steps 1 to 7 need nothing from Apple.

## To check on a real iPhone

- Which 64 notifications iOS keeps when more are added: sources disagree, so the app never adds more.
- The sound of the rest signal with the silent switch on.
- The time change and a change of the time zone with planned notifications.
