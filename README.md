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

- `GuardService` is an Android **AccessibilityService**. It only uses the package name of the app
  in front. While Instagram is open it adds time to today's total once a second, and it puts
  `PauseActivity` or `ChallengeActivity` on top of Instagram when needed.
- **Reels-only mode (experimental):** time counts only while Instagram shows a view whose id
  starts with `clips_viewer`. That depends on Instagram's internal layout and may break when
  Instagram updates. That's why it's off by default.
- Everything is stored in `SharedPreferences` on the device. There's no network permission at all.

```
app/src/main/java/app/blockerator/
├── core/        Rules (escalation, streaks), ChallengeGenerator, History  ← pure Kotlin, unit-tested
├── data/        Prefs: settings + today's usage
├── service/     GuardService: the accessibility service
└── ui/          Main, Settings, Habit guide, Challenge and Pause screens
```

## Build

Requires JDK 17+ and the Android SDK (platform 36).

```bash
./gradlew testDebugUnitTest assembleDebug   # debug APK → app/build/outputs/apk/debug/
./gradlew bundleRelease                     # Play Store bundle → app/build/outputs/bundle/release/
```

Install the debug APK on a phone (`adb install app/build/outputs/apk/debug/app-debug.apk`), open
Blockerator, tap **Turn on scroll guard** and enable *Blockerator scroll guard* in Accessibility
settings. Then open Instagram.

> On Android 13+ a sideloaded APK can't get the accessibility permission until you allow it:
> Settings → Apps → Blockerator → ⋮ → **Allow restricted settings**. Apps installed from Google
> Play don't need this step.

Publishing to Google Play: see [docs/PLAY_STORE.md](docs/PLAY_STORE.md).
