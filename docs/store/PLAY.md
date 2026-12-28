# Google Play: answers for the console

The answers describe the app as it is. Check them again before every release that adds a permission, a library or a network connection.

| Form | Answer |
|---|---|
| Category | Health & Fitness, app, free |
| Ads | No |
| App access | Everything is available without an account |
| Target audience | 18 and over |
| Privacy policy | page of `docs/PRIVACY.md` |
| Data safety | No data collected, no data shared: records never leave the phone, the app has no internet permission. A letter to the developer is sent by the person from their own mail app |
| Health apps declaration | Activity and fitness; nutrition and weight management. Not a medical device. Supplements are declared truthfully: a diary with reminders, no advice, no medicines |
| Foreground service `health` | The timer of a set, an activity or a rest started by the person in a workout; it must signal on time with the screen off. A short video is needed: start a workout, start a timer, lock the phone, the signal |
| Exact alarms (`SCHEDULE_EXACT_ALARM`) | Optional, given by the person in the phone settings, for reminders at the exact time |

## Steps

1. Account and identity check (owner).
2. App in the console, Play App Signing, upload key in GitHub (owner, by instructions).
3. Internal test: the first bundle, checked on the owner's phone. The store build does not install over a CI build: save a backup, uninstall, install, restore.
4. Closed test: at least 12 people opted in without a break for 14 days; 15 or more are invited. They must really use the app, Google asks about it.
5. Request for production access with the results of the test, then the release.
