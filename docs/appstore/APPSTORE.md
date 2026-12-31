# App Store: answers for App Store Connect

The answers describe the app as it is. Check them again before every release that adds a permission, a library or a network connection.

| Form | Answer |
|---|---|
| Bundle id, SKU | `io.github.guluevruslan.bybb`, `bybb` |
| Category | Health & Fitness |
| Price | Free, no purchases |
| Privacy policy | https://guluevruslan.github.io/bybb/PRIVACY_IOS.html |
| Support | https://guluevruslan.github.io/bybb/SUPPORT.html |
| App privacy | Data not collected: records never leave the phone, a letter to the developer is sent by the person from their own mail app |
| Encryption | Only the encryption of iOS itself (CryptoKit, CommonCrypto) for the password of a backup; `ITSAppUsesNonExemptEncryption` is `false` |
| Sign-in for review | Not needed, everything is available without an account |
| Medical device | No. A diary; estimates of calories come from published formulas named in the app |
| Third-party content | Fonts under the SIL Open Font License, no other content |

`PrivacyInfo.xcprivacy` explains the system calls for which Apple wants a reason; `ios-release-check.yml` fails when a new kind of
call appears without an explanation.

Notes for the review:

> bybb is an offline diary of workouts, body measurements, food and supplements. There is no account and no server. The app gives no medical advice and recommends no supplements or doses: the person enters their own list. The calorie calculator uses the published formulas of Mifflin and St Jeor (1990), Harris and Benedict (1984 revision) and Katch and McArdle; they are named and described in the app next to the choice, and the result is called an estimate. Notifications are optional and local. Face ID is used only for the optional lock.

## Steps

1. Apple Developer Program, one person (owner).
2. App Store Connect: a new app with the bundle id and both languages (owner).
3. The team in `iosApp/Local.xcconfig`, one line: `DEVELOPMENT_TEAM = XXXXXXXXXX`. The file is not in git and survives `xcodegen generate`.
4. Xcode: any iOS device, Product, Archive, Distribute App, App Store Connect (owner).
5. TestFlight: internal testing, the owner's iPhone; the list in [IOS.md](../IOS.md).
6. Pictures, texts and forms, then the review.
