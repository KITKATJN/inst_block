# A Kotlin tour of Blockerator

This app is written in **Kotlin**, with the screens in **Jetpack Compose**. This tour
walks through the real code in the order that's easiest to learn it. Each Kotlin idea
is explained the first time it shows up. You don't need any Android knowledge to start.

> Tip: open the project in your IDE and keep each file side by side with this page.

## 0. Opening the project

**Android Studio** is the easiest choice: it's IntelliJ IDEA with the Android tools
already set up, and it's free. Plain **IntelliJ IDEA** works too, through its Android
plugin, but it sometimes lags behind the newest Android Gradle plugin this project uses.

1. Unzip `inst_block-project.zip`, or `git clone` the repository.
2. Android Studio → **Open** → pick the `inst_block` folder (the one with `settings.gradle.kts`).
3. Wait for "Gradle sync" to finish: the first time, it downloads the Android SDK pieces.
4. To run it, connect your phone with USB debugging on, or start an emulator, then press ▶.

The fastest way to play with Kotlin here, with no phone needed, is the unit tests.
Open `app/src/test/java/app/blockerator/core/RulesTest.kt` and click the green ▶
next to the class name. The tests run on your computer in a few seconds.

## 1. The map

```
app/src/main/java/app/blockerator/
├── core/      pure Kotlin: rules, math problems, history  ← start here
├── data/      Prefs: settings + today's usage, saved on the phone
├── guard/     the engine: detects the open app, shows the gates
└── ui/        Jetpack Compose screens
    ├── theme/     colors, fonts, shapes
    └── screens/   Setup, Home, Settings, Guide, Apps, Pause/Challenge
app/src/main/res/values*/strings.xml   texts in en / de / ru / zh
app/src/test/                          unit + screenshot tests
```

`core/` has no Android code at all, only plain Kotlin, so it's the gentlest place to start.

---

## 2. `core/Rules.kt`: functions, `object`, expressions

```kotlin
object Rules {
    const val MINUTE_MS = 60_000L

    fun requiredLevel(usedMs: Long, freeMinutes: Int, stepMinutes: Int): Int {
        val free = max(0, freeMinutes) * MINUTE_MS
        val step = max(1, stepMinutes) * MINUTE_MS
        if (usedMs < free) return 0
        return 1 + ((usedMs - free) / step).toInt()
    }
```

- **`object Rules`** is a *singleton*: exactly one instance exists, and you call it as
  `Rules.requiredLevel(...)`. It's like a Java class full of `static` methods.
- **`fun name(param: Type): ReturnType`**: types come *after* names.
- **`val`** is read-only, like Java's `final`. **`var`** can change. Use `val` wherever you can.
- **Type inference**: `val free = ...` has no type written. Kotlin works out that it's a `Long`.
- **`60_000L`**: underscores make numbers readable, and `L` makes it a `Long`.
- **`.toInt()`**: Kotlin never converts number types on its own, so you write it out.

Now look further down:

```kotlin
fun problemsForLevel(level: Int): Int = when {
    level <= 3 -> 1
    level <= 5 -> 2
    else -> 3
}
```

- **`= when { ... }`**: a function whose body is a single expression can use `=` instead of `{ return ... }`.
- **`when`** is Kotlin's much stronger `switch`. It *returns a value*, and every branch can
  be any condition.

Then `streak(...)`:

```kotlin
if ((history[day] ?: 0) > goalMinutes) break
```

- **`history[day]`** reads a `Map`. If that day isn't there, the result is `null`.
- **`?:`** is the "Elvis operator": *if the left side is null, use the right side*.

🧪 **Try it:** in `RulesTest.kt`, add a test that `requiredLevel` returns `2` after
12 minutes with 5 free minutes and a 5-minute step. Run it.

## 3. `core/ChallengeGenerator.kt`: `data class`, string templates, default arguments

```kotlin
data class Problem(val text: String, val answer: Int)

class ChallengeGenerator(private val random: Random = Random.Default) {

    fun generate(level: Int): Problem = when (level.coerceAtLeast(1)) {
        1 -> {
            val a = r(1, 9); val b = r(1, 9)
            Problem("$a + $b", a + b)
        }
        ...
    }

    private fun r(lo: Int, hi: Int) = random.nextInt(lo, hi + 1)
}
```

- **`data class`**: one line gives you a constructor, properties, `equals`, `hashCode`,
  `toString()` (`Problem(text=2 + 4, answer=6)`) and `copy(...)`.
- **The class header is the constructor.** `private val random` declares a parameter
  *and* a private property in one go.
- **`= Random.Default`** is a *default argument*. The app calls `ChallengeGenerator()`,
  while the tests call `ChallengeGenerator(Random(42))` so the "random" numbers are the
  same every run.
- **`"$a + $b"`** is a *string template*. For expressions, write `"${a * b}"`.
- **No `new`**: you create an object with just `Problem(...)`.

🧪 **Try it:** make level 1 easier: `r(1, 5)` instead of `r(1, 9)`. Run
`ChallengeGeneratorTest`. It still passes, because it checks that the answers are correct,
not which numbers come up.

## 4. `data/Prefs.kt`: properties with `get()`/`set()`, null safety, `companion object`

```kotlin
var freeMinutes: Int
    get() = sp.getInt(K_FREE, 5)
    set(v) = sp.edit { putInt(K_FREE, v) }
```

To the rest of the app, `prefs.freeMinutes = 10` looks like setting a field, but it
runs `set(v)` and saves to the phone's storage. These are **custom getters and setters**.

`sp.edit { putInt(...) }` uses a **lambda**, a block of code passed to a function.
When a function's last parameter is a lambda, it goes *outside* the parentheses.

**Null safety** is Kotlin's best feature:

```kotlin
var replacementHabit: String
    get() = sp.getString(K_REPLACEMENT, "") ?: ""
```

`getString` is Java code, so it *might* return `null`. Kotlin's types say whether null is
allowed: `String` never holds null, `String?` might. The `?: ""` turns "maybe null" into
"definitely a String". The compiler won't let you forget.

```kotlin
var targetPackages: Set<String>
    get() = sp.getStringSet(K_TARGETS, null) ?: DEFAULT_TARGETS
```

This is the list of apps you chose to block. It's a **`Set`**, so the same app can't be
in it twice. Elsewhere, `prefs.targetPackages + pkg` and `- pkg` build a *new* set with
one app added or removed. Kotlin collections are read-only by default.

```kotlin
companion object {
    const val INSTAGRAM = "com.instagram.android"
    @Volatile private var instance: Prefs? = null

    fun get(context: Context): Prefs = instance ?: synchronized(this) {
        instance ?: Prefs(...).also { instance = it }
    }
}
```

- A **`companion object`** holds what Java would call `static` members: `Prefs.get(context)`, `Prefs.INSTAGRAM`.
- **`.also { instance = it }`**: inside a lambda with one parameter, that parameter is
  called **`it`**. `also` runs the block and then returns the object unchanged.
- **`private constructor`** (at the top of the class) forces everyone to use `Prefs.get(...)`.

## 5. `guard/InstalledApps.kt`: collection pipelines

This is the code behind "choose any app from the list of installed apps":

```kotlin
return activities
    .map { AppInfo(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
    .filter { it.pkg != context.packageName }
    .distinctBy { it.pkg }
    .sortedBy { it.label.lowercase() }
```

Read it top to bottom: *turn each launcher entry into an `AppInfo` → drop Blockerator
itself → keep one entry per app → sort by name*. `map`, `filter`, `sortedBy`, `groupBy`,
`sumOf` and friends replace most hand-written loops.

```kotlin
fun label(context: Context, pkg: String): String = runCatching {
    ...
}.getOrDefault(pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() })
```

**`runCatching { }`** wraps a try/catch into a value. If the app isn't installed, the
label falls back to the end of the package name: `com.reddit.frontpage` becomes `Frontpage`.

## 6. `guard/GuardService.kt`: the engine (Android + `lateinit` + anonymous objects)

The service runs in the background while protection is on. Once a second it asks
Android "which app is in front?":

```kotlin
private lateinit var prefs: Prefs
```

**`lateinit`** means "not null, but set later" (in `onCreate`). It's how Kotlin fits
Android, where the system creates the object and only gives you a `Context` afterwards.

```kotlin
private val ticker = object : Runnable {
    override fun run() {
        tick()
        if (ticking) handler.postDelayed(this, TICK_MS)
    }
}
```

**`object : Runnable { ... }`** is an *anonymous object*: a one-off class that
implements an interface right where it's used.

The heart of it is `tick()`:

```kotlin
val pkg = if (unlocked) detector.poll(now) else null
val isTarget = pkg != null && pkg in prefs.targetPackages
```

- **`if` is an expression** too, which is why it can sit on the right of `=`.
- **`in`** checks membership: `pkg in set` means `set.contains(pkg)`.
- **Smart cast**: after `pkg != null &&`, Kotlin *knows* `pkg` is a `String`, so you
  don't need to cast it.

Then:

- `onTargetTick` adds the elapsed time to today's total.
- `challengeNeeded()` compares it with `Rules.requiredLevel(...)`.
- `launchGate(...)` opens the breathing pause or a math problem on top of the blocked app.

## 7. Jetpack Compose: the screens are functions

Android screens used to be XML layouts. With **Compose**, a screen is a Kotlin function
marked **`@Composable`**. It describes what the UI *looks like for the current data*.
When the data changes, Compose calls the function again and redraws what changed.

### A simple one: `ui/Components.kt` → `BigButton`

```kotlin
@Composable
fun BigButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    ...
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().height(58.dp),
        shape = RoundedCornerShape(18.dp),
        ...
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}
```

- **`onClick: () -> Unit`** is a *function type*: "a function with no parameters that
  returns nothing". The caller passes a lambda: `BigButton("Continue", onClick = { step++ })`.
- **Named arguments** (`enabled = false`) let you skip defaults and keep calls readable.
- **`Modifier`** chains describe size, padding, background and clicks, applied in order.
- **`58.dp`** is an *extension property*: Compose adds `.dp` to `Int`. You can write your
  own extensions too. See `fun Context.goHome()` in `ui/Nav.kt`.

### State: `ui/screens/AppsScreen.kt` → `AppIcon`

```kotlin
@Composable
fun AppIcon(pkg: String, label: String, size: Dp = 40.dp) {
    val context = LocalContext.current
    val icon by produceState<ImageBitmap?>(InstalledApps.cachedIcon(pkg), pkg) {
        if (value == null) value = withContext(Dispatchers.IO) { InstalledApps.icon(context, pkg) }
    }
    val bitmap = icon
    if (bitmap != null) {
        Image(bitmap, ...)
    } else {
        Box(...) { Text(label.take(1).uppercase()) }   // letter placeholder
    }
}
```

- **`produceState`** starts with a value: the cached icon, or `null`. A *coroutine*
  then loads the real icon, and when `value` changes, Compose redraws.
- **`withContext(Dispatchers.IO) { ... }`** is a **coroutine**: it runs slow work off
  the main thread without callbacks. It reads like normal top-to-bottom code.
- **`val icon by ...`**: **`by`** is *property delegation*. Reading `icon` reads the
  state's current value.
- **Plain `if`/`else` builds the UI**: while there's no icon, you see a letter; once it
  loads, the real icon replaces it.

### Lists: `AppPicker`

```kotlin
LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
    section(blockingTitle, blocking, selected, onToggle)
    section(suggestedTitle, suggested, selected, onToggle)
    section(allTitle, rest, selected, onToggle)
}
```

`LazyColumn` only builds the rows that are on screen (Android's old `RecyclerView`).
`section(...)` is a helper written as an **extension function on `LazyListScope`**:
`private fun LazyListScope.section(...)`. That's why it can be called inside the block
as if it belonged there.

### Navigation: `ui/MainActivity.kt`

```kotlin
private enum class Screen { SETUP, HOME, SETTINGS, GUIDE, APPS }
private var screen by mutableStateOf(Screen.HOME)
...
when (screen) {
    Screen.SETUP -> SetupRoot(tick)
    Screen.HOME -> HomeScreen(...)
    ...
}
```

No navigation library is needed. `screen` is a piece of state; setting `screen = Screen.APPS`
redraws with a different screen. When `when` is used on an `enum` like this, it must
cover every case, so if you add a screen and forget it here, the code won't compile.

## 8. Languages: `res/values-*/strings.xml`

The code never contains display text. It asks for it by name:

```kotlin
Text(stringResource(R.string.apps_title))
Text(pluralStringResource(R.plurals.apps_blocking, apps.size, apps.size))
```

Android picks the file that matches the phone's language:

| Folder | Language |
|---|---|
| `values/` | English (default) |
| `values-de/` | German |
| `values-ru/` | Russian |
| `values-zh-rCN/` | Chinese (Simplified) |

**Plurals** exist because languages count differently. English has *1 app / 2 apps*.
Russian has *1 приложение / 3 приложения / 5 приложений*: the `one`, `few` and `many`
forms in `values-ru/strings.xml`.

`res/xml/locales_config.xml` lists the four languages. On Android 13+ that lets people
choose Blockerator's language in system settings, separately from the phone's.

🧪 **Try it:** add Spanish. Copy `values/strings.xml` to `values-es/strings.xml`,
translate a few strings and add `<locale android:name="es"/>` to `locales_config.xml`.
Any string you don't translate falls back to English.

## 9. Tests: `app/src/test/`

- `RulesTest`, `ChallengeGeneratorTest`: plain JUnit tests of `core/`. Fast, a good playground.
- `ScreenshotTest`: draws every screen with fake data on your computer (using Robolectric)
  and saves PNGs to `app/build/screenshots/`. It's a quick way to see a UI change without a phone:

```bash
./gradlew testDebugUnitTest
```

## 10. Kotlin cheat sheet

| Kotlin | Meaning |
|---|---|
| `val x = 1` / `var y = 2` | read-only / changeable |
| `String` vs `String?` | never null / may be null |
| `a ?: b` | `a`, or `b` if `a` is null |
| `a?.length` | `a.length`, or null if `a` is null |
| `"Hi $name, ${list.size}"` | string template |
| `fun f(x: Int = 0) = x * 2` | default argument, expression body |
| `when (x) { 1 -> ...; else -> ... }` | switch that returns a value |
| `list.filter { it > 0 }.map { it * 2 }` | collection pipeline; `it` = the single parameter |
| `data class P(val a: Int)` | value class with equals/copy/toString |
| `object O` / `companion object` | singleton / "static" members |
| `fun String.shout() = uppercase() + "!"` | extension function |
| `lateinit var x: T` | non-null, set later |
| `val v by state` | delegated property |
| `scope.launch { }` / `withContext(IO) { }` | coroutines: async code that reads like sync code |

## Where to go next

- **[Kotlin Koans](https://play.kotlinlang.org/koans)**: small in-browser exercises, about 2 hours total.
- **[Kotlin docs → Basic syntax](https://kotlinlang.org/docs/basic-syntax.html)**
- **[Jetpack Compose tutorial](https://developer.android.com/develop/ui/compose/tutorial)**
- Then come back and change something real. Good first ideas:
  - Add an app to `Prefs.SUGGESTED`.
  - Change a color in `ui/theme/Theme.kt`.
  - Add a level 8 problem in `ChallengeGenerator`.
