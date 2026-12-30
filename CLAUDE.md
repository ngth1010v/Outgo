# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

Outgo — a lightweight, fast-starting Android expense tracker (Kotlin + Jetpack Compose, Material 3).
App module `:app`, plus `:baselineprofile` (Baseline Profile generator + macrobenchmarks,
never shipped). The full design (data model, triggers, screens, navigation, backup
format, perf budget) lives in `architecture.md` (written in Vietnamese, uses Mermaid diagrams
heavily) — read it before making non-trivial changes, especially to the DB schema or cold-start path.
`README.md` has the build instructions and a section listing what's implemented vs. `architecture.md`
(a few deferred items: "manage imported icons" screen, per-account history entry point).

## Build

Requires JDK 17+ and the Android SDK (`ANDROID_HOME`/`ANDROID_SDK_ROOT` or `local.properties`).

```bash
build.bat            # debug APK -> app\build\outputs\apk\debug\app-debug.apk
build.bat release     # release APK, minified (R8 full mode), unsigned unless a signing config is added
build.bat clean       # clean, then debug APK
build.bat bundle      # release AAB for Google Play -> app\build\outputs\bundle\release\app-release.aab
```

Two app ids, picked in `app/build.gradle.kts` from the requested Gradle tasks (`playBundle`), so raw
Gradle gets them right too:

- any **bundle** task (the AAB uploaded to Google Play) -> `io.github.ngth1010v.outgo`
- everything else (APKs) -> the beta app `io.github.ngth1010v.outgo.beta`; debug adds `.debug`
  (`io.github.ngth1010v.outgo.beta.debug`). GitHub releases ship the beta release APK as `Outgo.apk`.

They are separate apps that install side by side. Never change either id: Android treats a new id as
a new app (users lose their update path), and Google Play locks the id after the first upload. The
baseline-profile module targets the beta id (`PACKAGE` in `BaselineProfileGenerator.kt`), since its
connected tests build an APK.

Equivalent raw Gradle (useful for targeted tasks the wrapper script doesn't expose):

```bash
gradlew.bat assembleDebug
gradlew.bat assembleRelease
gradlew.bat lint                  # Android Lint
gradlew.bat test                  # JVM unit tests (none exist yet — module has no src/test)
gradlew.bat connectedAndroidTest  # instrumented tests (none exist yet — module has no src/androidTest)
gradlew.bat :app:installBenchmarkRelease   # release-like build signed with the debug key, for local perf testing
```

### Baseline Profile (why the first animations are smooth)

`app/src/main/generated/baselineProfiles/{baseline,startup}-prof.txt` are generated, committed, and
AOT-compile the startup path and every animated transition. Without them Compose runs interpreted/JIT
on the first launches and the first screen switches, sheets and scrolls stutter. **Regenerate after UI changes** that add
screens or transitions, with an API 33+ emulator (English UI) connected:

```bash
gradlew.bat :app:generateBaselineProfile -Pandroid.testInstrumentationRunnerArguments.class=io.github.ngth1010v.outgo.baselineprofile.BaselineProfileGenerator
```

The user journey lives in `baselineprofile/.../BaselineProfileGenerator.kt` (`animationJourney`), and
it finds views by their English text and content descriptions, so update it if those labels change.
`StartupBenchmark` and `FrameBenchmark` in the same module measure cold start and first-pass frame
times, with and without the profile (`connectedBenchmarkReleaseAndroidTest`). Never judge animation
smoothness on the debug build: it is debuggable, which makes Compose much slower.

There is currently no test source set in `app/`. If you add tests, they'll need `src/test/` (JVM/Robolectric) or `src/androidTest/` (instrumented) directories created first.

## Architecture

### Layering (strict, one-directional)

```
UI (Compose screens, one package per screen under ui/)
  -> ViewModel (StateFlow<UiState>, exposes event handlers)
    -> Repository (data/repo/*) — suspend fns + Flow, never touches main thread
      -> Room DAOs (data/db/dao/*) -> OutgoDatabase (single SQLite file)
```

- No UseCase layer. Business logic lives in repositories; balance/stat bookkeeping lives in **SQL
  triggers**, not Kotlin.
- No DI framework. `di/AppContainer.kt` is a hand-rolled graph of `by lazy` properties, built in
  `OutgoApp.onCreate`. Adding a new repository/manager means adding a `by lazy` property there, not
  wiring a module/component.
- `domain/` (Enums.kt, Models.kt) has zero Android dependencies — keep it that way.

### The single-SQLite-file model

Everything the user owns — accounts, categories, trades, budgets, settings, and **imported icon PNGs
as BLOBs** — lives in one `outgo.sqlite` file (`data/db/OutgoDatabase.kt`), so backup/restore is a
single-file copy (`VACUUM INTO`, see `data/backup/BackupManager.kt` and architecture.md §9).
`SharedPreferences` is used only as a startup mirror of theme/locale (so the first frame can paint
correctly without opening the DB) — never as a source of truth for user data.

Money is stored as `Long` in hundredths of the currency unit (schema 21+, `Money.SCALE`; no floating point). Format with
`Money.format`/`groupThousands` and take input through `MoneyTextField`/`Money.cleanInput`+`parseInput`, never `toLong()`. Time is stored as both
`occurred_at` (epoch ms UTC) and `month_key` (int `yyyyMM`, local time) so monthly queries can use an
indexed integer instead of date functions.

### Triggers, not app-layer bookkeeping

`OutgoCallback.onCreate` in `OutgoDatabase.kt` creates three triggers (`trg_trade_ai/ad/au`) that Room
doesn't know about (they're invisible to Room schema validation/migrations — added as raw SQL, not
`@Entity`). On every trade insert/delete/update, these triggers:

- adjust the owning `account.balance`,
- upsert `category_month_stat` (total + trade_count per category per month, used by the Home chart),
- maintain `category.use_count` / `last_used_at` (no longer read by the Trade screen's quick-pick
  rows: `CategoryRepository.getPicker` ranks from `CategoryDao.useStats` over `trade` plus the
  unpushed drafts, by trade date and 90-day use).

**If you change trade semantics (new trade type, new balance-affecting field), update the trigger SQL
in `OutgoDatabase.kt`, not just the Kotlin repository layer** — the repository never manually updates
balances/stats, it relies entirely on these triggers firing.

### Cold start (why things are lazy)

The whole point of `AppContainer` being `by lazy` and `OutgoApp.onCreate` kicking off
`appScope.launch(Dispatchers.IO) { database.openHelper.writableDatabase }` is that the first Compose
frame (`Trade` screen, which is `startDestination`) must render before the DB is open. Don't add
synchronous DB/IO work to `OutgoApp.onCreate`, `MainActivity.onCreate`, or the first composition of
`TradeScreen` — it defeats this design. See architecture.md §4 for the full budget (target: TTFF <
400ms, TTFD < 600ms).

### Navigation

Plain string routes (`ui/nav/Routes.kt`) — no Safe Args/type-safe nav library, deliberately, since the
route set is small and fixed. The initial tab is `Routes.TRADE` (opening the app goes straight to
"add expense", not Home — this is a hard requirement, not a default that can be casually changed).
Seven bottom-nav tabs (Home, Balance, Category, Trade, Analysis, History, Setting) live *outside* the NavHost
in `OutgoRoot`: each stays composed once visited (the rest are prewarmed ~1s after launch) and a tab
switch only changes which one is placed, so no screen is rebuilt on tap. The NavHost holds only an
empty `Routes.TABS` start destination plus the parameterized history/trade-edit/analysis-sub routes
pushed on top. Tab screens therefore never leave composition: re-read one-shot data when a tab is
shown again (see `HistoryTabScreen(visible)`), not in a plain `LaunchedEffect(Unit)`.

### Icons

Two sources, both resolved through `data/icon/IconStore.kt` + `IconCache` (an in-memory
`LruCache<Long, ImageBitmap>` — no Coil/Glide, deliberately, per architecture.md's decision table):
built-in icons ship as PNGs under `app/src/main/assets/icons/` and are referenced by `asset_key`;
user-imported icons are normalized, deduped by SHA-256, and stored as BLOBs in the `icon` table so
they travel with backups.

The category picker also offers Tabler Icons as VectorDrawables (`res/drawable/ic_cat_tabler_*.xml`,
`asset_key` `tabler_<name>`, drawn to a bitmap by `IconStore`). They are generated: edit
`tools/tabler-icons/icons.txt` and run `python tools/tabler-icons/gen_tabler_icons.py`, which also
rewrites `data/icon/TablerIcons.kt`. Never remove or rename a shipped icon key: it is stored in users'
databases and backups.

### Simple and expert mode

`util/AppMode.simple` (snapshot state, mirrored in SharedPreferences like the theme) says which mode the
app is in; `data/repo/AppModeRepository.kt` owns the switch. The mode is the `app_mode` setting: no row
means expert, so updates and older backups stay in it. Only `OutgoCallback`'s seed writes `mode_pending`,
which makes a new install ask first (`ui/mode/ModeDialog.kt`), before the tour.

- Simple mode only **hides** things (Accounts tab, income, transfers, savings, balances). Never delete or
  rewrite data because of the mode, and keep the schema the same in both: one backup must open in either.
- New expenses in simple mode go to the system account, "Cash", an ordinary account whose subaccount id is
  in `system_account_id`. The first real edit of it in expert mode clears the mark
  (`AccountRepository.releaseSystemAccount`), and the next switch to simple mode makes a new one. A new way
  to edit an account must call `releaseSystemAccount` too. Old expenses keep their own account.
- Analysis saves simple mode's layout under `<key>_simple`. A new chart about accounts, income, transfers
  or savings must be left out in `ChartType.inSimpleMode`.
- Read `AppMode.simple` in composition, not inside a `LazyColumn`'s content lambda: the mode is written
  from a background thread, and the list would re-measure before it is recomposed and crash.
- `guide_simple_*` images and strings are the guides' simple-mode versions (`Guide.shownPages`).

### Guides

`ui/guide/Guide.kt` lists every guide: the first-launch tour (`Guide.TOUR`) and the questions on
Settings' "How to use the app". `GuideDialog` is shown from `OutgoRoot`, which blurs the app behind it.
The tour opens once, only when the `tour_pending` setting is "1"; only `OutgoCallback`'s seed writes
that, so updates and older backups never open it.

Each image exists twice under the same name, `res/drawable-nodpi/guide_*.webp` (English UI) and
`res/drawable-vi-nodpi/guide_*.webp` (Vietnamese UI): 540x1164, status bar cropped off, taken with
sample data at **font scale 1.0**. Stills, animated WebP and GIF all work (the platform's
`ImageDecoder`, no image library). Show a multi-step route as short animations: normally start from
Home, with at most 3-4 steps per page. Each step's red number matches the number in the page's text
and counts on across pages of one route. Save animations as lossless WebP with the colours reduced
to about 256 (keep the flat fills exact): smaller than lossy, and no ghosting. Retake them, and check
the guide's text, when a screen they show changes.

### Large fonts

`OutgoTheme` caps the font scale at 1.3 (`MaxFontScale` in `ui/theme/Theme.kt`); design and test up to
that. On a debug emulator: `adb shell settings put system font_scale 1.3`.

- A container that holds `Text` takes `heightIn(min = …)`, never a fixed `height(…)`. A fixed height
  cuts the text once the font grows. A size that must stay compact grows by exactly what its label's
  line grows (see the Month / Year switch in `AnalysisScreen.kt`).
- The bottom bar (`ui/nav/BottomBar.kt`) is 40dp x the font scale (1-1.3), its icons scaled alike, with the system navigation
  inset added under it, never taken out of it.
- Names (category, account, budget…) and notes: `maxLines = ThemePrefs.nameLines, overflow = TextOverflow.Ellipsis`
  (Settings' "Long names and notes"; 1 by default). Their rows must be able to grow. Buttons, toggles,
  tables and chart labels stay `maxLines = 1`.
- A short label that may not fit falls back to a shorter string through `onTextLayout` +
  `hasVisualOverflow` (see `ExpenseIncomeToggle` in `TradeScreen.kt`, "Chuyển khoản" -> "CK", and
  the Analysis header, "Tháng 11, 2026" -> "11/2026").

### Key implementation detail: manual dependency wiring

When adding a new screen/feature, the pattern is: entity (`data/db/entity/`) -> DAO
(`data/db/dao/`) -> repository (`data/repo/`) -> register in `AppContainer` as `by lazy` -> ViewModel
(constructed via `LocalAppContainer`, see `ui/LocalAppContainer.kt`) -> screen composable in its own
`ui/<feature>/` package. There's no code generation or module scanning tying these together — every
step is an explicit line you have to add.
