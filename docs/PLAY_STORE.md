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

## 3. Sensitive permissions
Blockerator doesn't use the Accessibility API. It uses:
- **Usage access** (`PACKAGE_USAGE_STATS`) to see which app is in front.
- **Display over other apps** (`SYSTEM_ALERT_WINDOW`) to show the pause and challenge on top.
- **A foreground service of type `specialUse`.** Fill in the *Foreground service permissions*
  declaration in Play Console (App content). Describe it as: *"Digital wellbeing: while the
  user's self-set limit for the apps they chose is active, the service checks which app is in
  front once a second and shows a breathing pause or a math challenge. A low-priority
  notification shows that protection is on."* Attach a short video: setup → pick apps →
  open one → pause → challenge.
- **Package visibility:** the app picker uses a `<queries>` block for launcher activities, so it
  does **not** need `QUERY_ALL_PACKAGES` (which has its own Play declaration).

The in-app setup explains each permission before it sends the user to the settings page.

## 4. App content forms
- **Privacy policy:** required because the app uses usage access. Host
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
  > • Any app: block Instagram, TikTok, YouTube, or any other app on your phone. One shared
  >   daily budget, so hopping between feeds doesn't help.
  > • Mindful pause: a short breathing screen every time you open a blocked app.
  > • Make it invisible: get a random new hiding spot for the app icon every week.
  > • Habit tracker: streaks under your daily goal, and "never miss twice".
  > • Strict mode: lock your settings behind a hard challenge.
  >
  > Built on the four laws of behavior change from Atomic Habits. Private by design: no account,
  > no internet access, nothing leaves your phone. In English, German, Russian and Chinese.
  >
  > Blockerator uses Usage access only to detect when one of the apps you chose is open. It
  > never sees what's on your screen.
- **Translations:** the app ships in en, de, ru and zh-CN. In Play Console → *Store presence →
  Store listings → Manage translations*, add de-DE, ru-RU and zh-CN listings. The in-app texts
  in `res/values-*/strings.xml` are a good base for those.
- **Graphics:** 512×512 icon, 1024×500 feature graphic, at least 2 phone screenshots (main screen,
  challenge, pause screen, habit guide).

## 6. Before submitting
- [ ] Test on at least one real phone: run the setup, pick two apps, open one, wait for the free
      minutes, solve a challenge, answer wrong, check the pause screen, switch to the other
      blocked app (the time keeps adding up), reboot the phone and check again.
- [ ] Switch the phone (or, on Android 13+, just Blockerator) to German, Russian and Chinese and
      check that no text is cut off.
- [ ] On Samsung / Xiaomi / Huawei, check that the guard survives a few hours with the screen off.
      If it doesn't, set Blockerator's battery usage to "Unrestricted".
- [ ] `versionCode` bumped, release bundle signed, privacy policy URL live.
