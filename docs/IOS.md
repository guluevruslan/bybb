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
- The Kotlin part is also compiled for iOS on Linux (`ios-compile.yml`), so a compiler error is seen without waiting for a Mac.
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
3. **Planners.** The rules of reminders move from `app` to `core` and `data`; `NotificationPlan` plans at most 64
   notifications ahead, see below.
4. **Notifications.** Reminders with actions, the end of rest and of timers, permission.
5. **Lock and settings.** Face ID, hidden content in the app switcher, theme, language, screen kept on during a workout.
6. **Backup.** Encryption, file window; the same golden files are read by both systems.
7. **Look.** All screens on small and big iPhones, safe areas, keyboard, swipe back, VoiceOver.
8. **TestFlight.** The Apple account, the first upload from Xcode, the test on a real iPhone, see [APPSTORE.md](appstore/APPSTORE.md).

Steps 1 to 7 need nothing from Apple.

## Notifications ahead

`NotificationPlan` in `data` gives the same moments and texts that the alarms on Android would show one after another; a test
compares the two. The app makes the plan again at every start, after every change and after a tap on a button.

| Places | For what |
|---|---|
| 8 | the end of rest and of timers in a running workout |
| 56 | reminders: the nearest 40 workout reminders, first supplement reminders and course notices, then repeats |

- Free places of one kind go to the other. A supplement repeated every 15 minutes cannot push out the reminders of the next days.
- Reminders are planned 60 days ahead, repeats 7 days ahead.
- During a workout nothing reminds of another workout on the same day.
- When the app is not opened and no button is tapped for a long time, the reminders end. With three supplement times a day
  that is after about two weeks.

## Notifications in the app

- Texts, buttons and the meaning of a tap are shared code (`ui/notification`), the writes of the buttons are in `ReminderStore`
  in `data`; `ui/ios` only talks to the system.
- iOS hides the text on a locked screen itself, unless the person chose to show previews always. In that case the names of
  supplements are left out when the supplement does not allow to show them.
- With the app lock on and previews always shown the program, the exercise and the set are left out too.
- While the app is on screen it sounds the signals of a workout itself, also when notifications are off, as on Android. A
  reminder is shown as a banner.
- iOS plans to the second, so the switch "exact time" is not shown.

## Lock and language

- The lock uses the rules of `AppLock`; the choice is kept on the phone and never goes into a backup file.
- When the app stops being in front, a plain view covers the content before the system takes its picture for the list of open
  apps.
- The language is kept where iOS keeps the choice made in the settings of the phone, so both places show the same.

## Backup

- The format and the repository are shared, so a file made on one system opens on the other.
- The key comes from the password by PBKDF2 of CommonCrypto, called from Kotlin. AES-GCM is only in CryptoKit, which cannot be
  called from Kotlin: `BackupCipher.swift` implements `IosCipher` and is given to the shared code at the start.
- Unfinished backups are in their own temporary folder, which is emptied at every start.

## Differences in look and texts

- `LocalPhoneSystem` tells the shared screens that they run on an iPhone. It is used only where the difference cannot be avoided.
- The bottom bar adds no space of its own above the home indicator.
- The clock and the battery follow the top of the screen, not the theme of the phone. SwiftUI does not pass this wish of an inner
  controller to the system, so the shell is made with UIKit.
  iOS keeps the class of the window delegate between starts: an app that changes it (SwiftUI to UIKit) stops when it is hidden
  until its saved window state is removed. Do not change `SceneDelegate` after the release without a check of an update.
- The swipe from the left edge does the same as the back button of Android; the screen changes at the end of the swipe.
- The privacy policy has its own texts and page, [PRIVACY_IOS.md](PRIVACY_IOS.md); a test compares the page with the app.

## To check on a real iPhone

- Which 64 notifications iOS keeps when more are added: sources disagree, so the app never adds more.
- The sound of the rest signal with the silent switch on.
- The time change and a change of the time zone with planned notifications.
- A button of a notification while the app is closed: the mark is written and the notification goes away.
- The question of Face ID after the start, after a return and after a cancelled question; the phone code instead of a face.
- The picture in the list of open apps with the lock on.
- The change of the language without a new start of the app.
- A backup with a password made on Android opens on the iPhone and the other way round, also with a Cyrillic password.
- The names of files and the windows for saving and opening them.
