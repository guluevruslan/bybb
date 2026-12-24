# Design

Status: draft. Nothing is implemented yet. The workout part is being designed first.

## Goal

bybb (Build Your Beautiful Body) is a training and body diary for Android, published on Google Play, with an iOS
version later. It is the successor of the FitBot Telegram bot and covers more than workouts: body measurements, food,
supplements, the menstrual cycle, activity and sleep.

## Decisions

- **Data stays on the device.** No account, no server of our own. The app works fully offline.
- **Backup is required.** The user can restore everything on a new phone through their own Google (Android) or Apple
  (iOS) storage, and can also save a backup to a file. The exact mechanism and its encryption are open.
- **Kotlin Multiplatform from the first day**, with shared logic and Compose Multiplatform UI.
- **Languages:** Russian and English in the first version, more later. No text is hard-coded.
- **App lock** by fingerprint or face.
- **Exercise illustrations are our own.** Each movement is a small set of joint positions drawn and animated by code,
  with the working muscles highlighted. No GIF files. The images of `free-exercise-db` must not be used: its README
  says their copyright is unclear. Its text data is released under the Unlicense.

## Order of work

1. Workouts
2. Body state: weight, height, measurements, body fat, muscle, water
3. Health Connect: energy, steps, sleep (the Google Fit API reaches end of service at the end of 2026)
4. Food diary and supplements
5. Menstrual cycle
6. Lab results

Export and statistics grow with every step. Goals and links between metrics in statistics are planned. The "Today"
screen is under discussion. Water, wellbeing, progress photos and reminders come later.

## Workouts, first version

- Programs with an ordered list of exercises. During a workout, exercises are done in any order.
- One open workout at a time. It survives closing the app.
- A set is weight and reps, prefilled from the last time. Plus and minus change them by a step; tapping the number opens
  a keypad for an exact value (weight with up to two decimals). Other exercise types: body
  weight, time, distance with time.
- Creating an exercise: name, a similar movement for the picture, muscle group, what is logged in a set, and a color for
  the picture. Creating a program: name, color and exercises. The program color marks its workouts in the calendar.
- Warm-up sets are marked and excluded from statistics and records.
- Rest timer with a notification. Only logging a new set starts it, and only the user's +30 s or skip changes it.
  Correcting a set, typing numbers, leaving the screen or closing the app does not affect it. While the keypad covers
  the timer bar, the remaining rest is shown in the header.
- Correcting the previous set replaces it in place and then restores the values prepared for the next set.
- Last result and a note for each exercise.
- Exercise catalogue with muscle groups and the user's own exercises. It opens on all groups. Search works in every
  app language at once (a Russian interface also finds English names), tolerates typos and the wrong keyboard layout,
  and knows synonyms. The first release has 100 to 150 exercises.
- History with a calendar. Past workouts can be edited and deleted.
- Summary with records after a workout.
- Export, and import of the FitBot history.

Later: supersets, planned sets and reps, RPE, estimated one-rep maximum, weight suggestions, plate calculator.

## Screens

Workouts, Program, Workout in progress, Set logging, Workout summary, Exercise picker, Exercise card, New
exercise, New program, History, Settings.

The bottom bar has two tabs, Workouts and History. The exercise catalogue is not a tab: it opens as a picker from a
program or a workout in progress.
The mockups are awaiting the user's review.

## Open questions

- Application ID.
- Minimum Android version.
- Backup mechanism and encryption.
- Dark theme.
- Main navigation once the other sections exist.
