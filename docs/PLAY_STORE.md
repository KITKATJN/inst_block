# Publishing Blockerator on Google Play

This is a checklist, in order. Google's rules change often, so check each step against the
current Play Console help before you rely on it.

## 1. Developer account
- Create a Google Play developer account (one-time $25 fee, identity verification).
- **New personal accounts** must run a **closed test with at least 12 testers opted in for 14
  days in a row** before they can publish to production. Line up your testers (friends who also
  want to quit Reels) early.

## 2. Upload key and signed bundle
```bash
keytool -genkeypair -v -keystore upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
```
Create `keystore.properties` in the project root. It's in .gitignore, **never commit it**:
```properties
storeFile=upload.jks
storePassword=...
keyAlias=upload
keyPassword=...
```
Then run `./gradlew bundleRelease` and upload `app/build/outputs/bundle/release/app-release.aab`.
Enroll in **Play App Signing** (the default). Back up `upload.jks` and the passwords somewhere safe.

Raise `versionCode` in `app/build.gradle.kts` for every upload.

## 3. Accessibility API: the part that needs the most care
Google restricts the AccessibilityService API. Blockerator isn't an accessibility tool
(`android:isAccessibilityTool="false"`), so you must:
- **Prominent disclosure in the app.** This is already built in: the "Before you turn it on"
  dialog appears before the user is sent to Accessibility settings and says what is accessed and
  that nothing leaves the device. Don't remove it.
- **Fill in the Accessibility declaration** in Play Console (App content → Sensitive permissions
  and APIs). Describe it as: *"Detects when Instagram is in the foreground to time the session and
  show a pause screen / math challenge over it (digital wellbeing). Reads only the foreground
  app's package name, plus Instagram's view ids if the user turns on the optional Reels-only
  mode. No data is collected or transmitted."*
- **Record a short video** (YouTube unlisted link): open Blockerator → disclosure dialog → enable
  the service → open Instagram → breathing pause → math challenge. Reviewers ask for this.

## 4. App content forms
- **Privacy policy:** required because of the accessibility API. Host
  [PRIVACY_POLICY.md](PRIVACY_POLICY.md) at a public URL (e.g. GitHub Pages or a Google Site).
- **Data safety:** "No data collected" and "No data shared". All data stays on the device and the
  app has no internet permission.
- **Ads:** none. **Target audience:** 13+ or 18+ (not designed for children).
- **Content rating:** fill in the questionnaire (utility/productivity, no sensitive content).
- **Category:** Productivity (or Health & Fitness).

## 5. Store listing
- **App name:** `Blockerator: Stop Reels Scrolling`. Don't put "Instagram" or "Insta" in the
  name or icon, and don't use Instagram's logo or colors. That counts as impersonation or
  trademark misuse and will get the app rejected. Naming it in the description to explain what
  the app works with is generally fine.
- **Short description (≤ 80 chars):**
  `Break the endless scroll: timers, math challenges and habit tracking.`
- **Full description (draft):**
  > Caught in the endless Reels scroll? Blockerator adds friction where you need it.
  >
  > • Free minutes: set how long you can scroll for free each day.
  > • Escalating math challenges: after that, keep scrolling only by solving a problem, and each
  >   one is harder than the last (2 + 4 → 37 − 8 → 7 × 23 → …).
  > • Mindful pause: a short breathing screen every time you open Instagram.
  > • Make it invisible: get a random new hiding spot for the app icon every week.
  > • Habit tracker: streaks under your daily goal, and "never miss twice".
  > • Strict mode: lock your settings behind a hard challenge.
  >
  > Built on the four laws of behavior change from Atomic Habits. Private by design: no account,
  > no internet access, nothing leaves your phone.
  >
  > Blockerator uses the Accessibility Service API only to detect when Instagram is open. It
  > does not read your messages or anything you type.
- **Graphics:** 512×512 icon, 1024×500 feature graphic, at least 2 phone screenshots (main screen,
  challenge, pause screen, habit guide).

## 6. Before submitting
- [ ] Test on at least one real phone: enable the guard, open Instagram, wait for the free minutes,
      solve a challenge, answer wrong, check the pause screen, reboot the phone and check again.
- [ ] Test the Reels-only mode against the current Instagram version. If it doesn't detect Reels,
      update `REELS_ID_MARKERS` in `GuardService.kt` (check view ids with Android Studio's Layout
      Inspector or `adb shell uiautomator dump`).
- [ ] `versionCode` bumped, release bundle signed, privacy policy URL live.
