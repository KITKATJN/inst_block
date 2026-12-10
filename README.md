# Blockerator (inst blockerator)

An Android app that breaks the endless Reels scroll. You decide how many minutes of Instagram
you get for free. After that, staying in the app costs a math problem, and every problem is
harder than the last.

| Time in Instagram today | What happens |
|---|---|
| 0–5 min | Scroll freely |
| 5 min | Level 1: `2 + 4` |
| 10 min | Level 2: `37 − 8` |
| 15 min | Level 3: `68 + 27` |
| 20 min | Level 4: `7 × 23` (2 in a row) |
| 25 min | Level 5: `6 × 31 + 47` (2 in a row) |
| 30 min | Level 6: `17 × 22 − 58` (3 in a row) |
| 35 min+ | Level 7: `(312 + 245) × 7 − 480` (3 in a row) |

All of these numbers can be changed in Settings. A wrong answer gives you a new problem, restarts
the series and locks the button for a few seconds, longer each time. Guessing doesn't pay.

## The habit-breaking playbook

The app is built on the four laws of behavior change from *Atomic Habits* (James Clear), turned
around to **break** a bad habit:

1. **Make it invisible.** Get Instagram off your home screen and out of the dock and bury it in a
   dull folder. The **Shuffle** button picks a random new hiding spot ("last home screen page,
   folder called *Taxes*, as the last icon"). After a week the app tells you to move it again, so
   your thumb never learns the way. There's also a shortcut to turn off Instagram's notifications.
2. **Make it unattractive.** Each time you open Instagram you get a short **breathing pause**
   (10 s by default) that shows how many minutes you've spent today and what you said you'd do
   instead.
3. **Make it difficult.** Each extra stretch of scrolling needs a **math challenge**, and they
   keep getting harder. **Strict mode** is a commitment device: changing settings needs a
   level-5 challenge first, so you can't raise the limit in a weak moment.
4. **Make it unsatisfying.** A **habit tracker** counts your streak of days under your daily goal
   and shows the last 7 days. If you slip, it reminds you to *never miss twice*.

### About moving the Instagram icon

Android doesn't let one app move another app's icon on your home screen. The launcher owns the
home screen layout and offers no API for this. So Blockerator gives you the spot and a weekly
reminder, and you move the icon yourself. Doing the move by hand is part of what makes it work.

## How it works

- **First launch** walks you through four steps: welcome, your limits, two permissions, and a
  hiding spot. For each permission, Blockerator opens the right settings page. As soon as you
  flip the switch it brings you back automatically.
- **Permissions** (no Accessibility, nothing scary):
  - *Display over other apps*: to show the pause and the challenge on top of Instagram.
  - *Usage access*: to see which app is open. It sees app names only, never screen content.
  - *Notifications* (optional): a quiet "Guarding Instagram · 12 min today" notice.
- `GuardService` is a foreground service. While the screen is on, it checks the foreground app
  once a second using `UsageStatsManager` events. It counts Instagram time and opens
  `PauseActivity` or `ChallengeActivity` on top when needed. It restarts after a reboot.
- Everything is stored in `SharedPreferences` on the device. There's no network permission at all.

```
app/src/main/java/app/blockerator/
├── core/        Rules (escalation, streaks), ChallengeGenerator, History  ← pure Kotlin, unit-tested
├── data/        Prefs: settings + today's usage
├── guard/       GuardService, ForegroundDetector, Permissions, BootReceiver
└── ui/          Jetpack Compose: setup, home, settings, habit guide, challenge and pause gates
```

## Build

Requires JDK 17+ and the Android SDK (platform 36).

```bash
./gradlew testDebugUnitTest assembleDebug   # debug APK → app/build/outputs/apk/debug/
./gradlew assembleSideload                  # APK to install from a file → app/build/outputs/apk/sideload/
./gradlew bundleRelease                     # Play Store bundle → app/build/outputs/bundle/release/
```

The `sideload` build is signed with a test key committed in the repo (`app/sideload-test.keystore`),
so each new APK installs as an update. Google Play builds use your own key from `keystore.properties`.

`./gradlew testDebugUnitTest` also renders every screen to `app/build/screenshots/` (Robolectric),
so you can review the UI without a phone.

Install the APK, open Blockerator and follow the setup.

> **Installed from a file instead of Google Play?** On Android 15, these switches can be greyed
> out ("Restricted setting"). The setup screen detects this and shows the fix: App info → ⋮ →
> **Allow restricted settings**. Apps installed from Google Play (including internal testing)
> never see this.

Publishing to Google Play: see [docs/PLAY_STORE.md](docs/PLAY_STORE.md).
