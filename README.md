<div align="center">

# Outgo

**A small, fast, offline expense tracker for Android.**

Open the app and you are already on the "add expense" screen.<br>
Type the amount, tap a category, save. That's it.

[![Latest release](https://img.shields.io/github/v/release/ngth1010v/Outgo)](https://github.com/ngth1010v/Outgo/releases/latest)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
![Android 11+](https://img.shields.io/badge/Android-11%2B-3DDC84?logo=android&logoColor=white)
![Kotlin + Jetpack Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)

<img src="docs/add.png" width="24%" alt="Add screen" />&nbsp;
<img src="docs/home.png" width="24%" alt="Home screen" />&nbsp;
<img src="docs/analysis-categories.png" width="24%" alt="Analysis screen" />&nbsp;
<img src="docs/history.png" width="24%" alt="History screen" />

<a href="https://play.google.com/store/apps/details?id=io.github.ngth1010v.outgo"><img src="https://img.shields.io/badge/Google_Play-Get_it_now-01875F?style=for-the-badge&logo=googleplay&logoColor=white" alt="Get Outgo on Google Play" height="36" /></a>&nbsp;
<a href="https://github.com/ngth1010v/Outgo/releases/latest"><img src="https://img.shields.io/github/v/release/ngth1010v/Outgo?style=for-the-badge&logo=android&logoColor=white&label=Download%20beta&color=3DDC84" alt="Download the beta APK" height="36" /></a>&nbsp;
<a href="https://outgo.ngth1010v.workers.dev/"><img src="https://img.shields.io/badge/Website-Visit-0A84FF?style=for-the-badge&logo=googlechrome&logoColor=white" alt="Website" height="36" /></a>

</div>

## Why Outgo

- **Built for logging fast.** The app opens on the add screen, so a purchase takes a few taps.
- **Private.** No account, no network, no ads. Your data stays on your phone.
- **100+ charts, your layout.** Build your own day, month and year dashboards from accounts, categories, transactions, savings, budgets and an overview of income and expense.
- **One file holds everything.** Back up and restore with a single `.sqlite` file.
- **Light.** About 12 MB, starts quickly, and stays smooth on older phones.
- **Your colors, light or dark.** Pick a theme color or mix your own, and switch dark mode on or off.
- **Simple or expert.** Track only spending and budgets, or everything. Switch at any time.
- **English and Vietnamese.**

## Features

### Simple or expert mode

- **Simple mode** is for tracking spending only: add expenses, set budgets, see where the money goes. Accounts, income, transfers and savings are hidden.
- **Expert mode** has everything below.
- A new install asks which one you want. Switch at any time in **Settings → App mode**: nothing is deleted, and the same backup file works in both.

### Quick entry

<img src="docs/add-expense.gif" align="right" width="240" alt="Logging a coffee in a few taps" />

- **Expense, Income and Transfer** share one form. Swipe left or right to switch.
- **Smart category grid:** one card holds two rows: your 5 most recent categories and your 5 most used. Most entries need one tap. **All ›** opens the full list, which you can search. Tap a picked category again to clear it.
- **Predictions:** empty fields are guessed from your past transactions and shown faded. Tap a field to clear its guess. You can turn this off or set how sure a guess must be.
- **Quick picks for transfers:** a transfer shows a **From account** row and a **To account** row, each with 5 accounts, the ones you last used first. **All ›** opens the full list. Tap a picked account again to clear it. **From budget** and **To budget** share one row.
- Pick the account, date, time and an optional note. After **Save** the amount and note clear (or the whole form, with **Settings → Autofill → Clear the form after adding**), and a snackbar offers **Undo**. Swipe the snackbar away to dismiss it.
- The round red **Clean** button next to **Add to draft** and **Save** clears the whole form, with **Undo**.
- The amount cursor goes where you tap, so you can fix one digit in the middle of a number.

<br clear="right" />

### Draft list

<img src="docs/draft.png" align="right" width="240" alt="Draft list with six transactions" />

Back from a trip with a stack of receipts? Collect them first, save them together.

- Tap **Add to draft** instead of **Save**. While the draft has items, the buttons become **Draft (n) ›** and **Add to draft**, so nothing goes to History by accident.
- Expenses, incomes and transfers can be mixed.
- In the list: tap a row to edit it, **x** to remove it, **Clear draft**, or **Save to history** to save everything at once.
- Drafts that point to a deleted or archived account or category are flagged and stay in the list.
- The **Impact** tab shows what saving the drafts would do to this month's budgets and savings targets: each one's change, and its bar now and after.
- The draft lives in memory only. It is gone when the app is closed.

<br clear="right" />

### Home

<img src="docs/home.png" align="right" width="240" alt="Home dashboard" />

- **Free, budgets, savings, available and total balance** at a glance. Tap the ⓘ next to one to see what it is, what it is for and how it is calculated, or the eye to hide it.
- **Budgets** for this month: amount spent, left or over, and the change against last month. A warning shows when your available money can't cover what your budgets still need.
- **Savings** progress toward each savings account's monthly target.
- Tap a budget or savings bar to open its **pace panel**: what is left per remaining day, and this month's running total against a straight line to the limit or target. The gap is shaded green when you are on track and red when you are not.

<br clear="right" />

### Accounts and savings

<img src="docs/accounts.png" align="right" width="240" alt="Accounts" />

- Several accounts, for example cash, bank and e-wallet, each with its own icon and color, and subaccounts inside them.
- **Savings accounts** can have a monthly target. A progress bar tracks it and turns green when you reach it.
- Edit a balance directly. Outgo records the difference as a balance adjustment, so the balance always matches the history. A new account's first balance is its opening balance, dated the day you choose.
- Accounts with history are archived, not deleted, so past records stay correct.
- **Drag to reorder:** long-press an account, drag it, let go. The order is used everywhere. Drop it on the red zone at the right edge to delete (or archive) it, after a confirm.

<br clear="right" />

### Categories and budgets

<img src="docs/categories.png" align="right" width="240" alt="Categories and budgets" />

- **Two-level categories** (category and subcategory) for expense and income. A default set is created on first launch.
- A **monthly budget** on any expense category. A category's budget counts the spending of all its subcategories.
- The bar shows what is left. It turns red, with the amount over, when you go past the budget.
- **253 built-in icons**, grouped by theme in the picker, or **import your own PNG**. Imported icons are stored in the database, so backups include them. The picker opens at the current icon and marks it with a ring.
- Set a category's icon and color from one row: **Select color** and **Select icon** each open a sheet. Accounts work the same way. The color sheet's **Custom** tab mixes any color, and your custom colors are kept for next time.
- **Drag to reorder:** long-press a category or subcategory, drag it, let go. Hold a subcategory over a folded category for a moment and it opens, so you can move the subcategory into it. Its past transactions and budget spending move with it. Drop a row on the red zone at the right edge to delete (or archive) it, after a confirm.

<br clear="right" />

### Analysis

<p>
  <img src="docs/analysis.png" width="240" alt="Cash flow chart" />&nbsp;
  <img src="docs/analysis-categories.png" width="240" alt="Category charts" />
</p>

**100+ charts to build your own dashboard**: 20 for a day, 48 for a month and 52 for a year. Pick the ones you care about and lay them out your way.

- **One page per day, per month and per year.** Switch with **Day / Month / Year** and swipe between pages. Tap the date in the top bar to pick a day, month or year, **Now** to jump to today, this month or this year, or a double arrow to move a whole month (days) or year (months). Swipe right off December to reach that year's page.
- **Day page:** the day against the day before, income, expense and net hour by hour, category pies, every transaction of the day, transactions by hour, and each category's money added up hour by hour.
- **Your own layout:** a page is a list of chart cards you arrange. Long-press a card to drag it. Drag it to the right edge to remove it (with **Undo**). **Add chart** at the bottom offers every chart, grouped and with icons. Press and hold one to read what it shows. A star marks the recommended ones. The layout is saved in the database, so it travels with backups.
- **Settings behind a gear:** each chart's options (expense or income, amount or number of transactions, which account or category, what to hide) sit behind the **gear** in its top-right corner, so the chart itself stays clean.
- **Full screen:** any chart opens full screen for a bigger view.

| Group | What you can chart |
|---|---|
| **Accounts** | Balance day by day (or month by month on the year page), a pie of the balances with each one's change, and the last 5 months (or 5 years). For all accounts, or the subaccounts of one. |
| **Categories** | The same three charts for expense and income, by category or by the subcategories of one, in money or in **number of transactions**. The year page adds each category's **average per month**: only months with some spending (or income) count, and the month still under way is left out. |
| **Transactions** | A day calendar shaded by spending, a weekday × time-of-day grid, transaction sizes, the largest transactions, how often you spend, transfers between accounts, and a **cash flow** chart from where money came in, through your accounts, to where it went. |
| **Savings** | Pace against your targets, a month burn-up, the streak of targets hit, savings rate, and what moved one account's balance. |
| **Budgets** | A month-end forecast for each budget, burn-down, the last months' use of each limit, how a limit came about, spending inside and outside budgets, and the day each budget ran out. |
| **Other** | A **summary** with the net as the headline and its change against the period before, then income, expense and transfers, each with its change in percent. Income, expense and net added up day by day (month by month on the year page), the share of income kept so far, and an **income vs expense** pie cut into the smaller of the two and the net. |

### History

<img src="docs/history.png" align="right" width="240" alt="Transaction history" />

- Every transaction, grouped by day, with daily totals.
- Filter by type, account, category, date range, amount or note text. Pick as many accounts, subaccounts, categories and subcategories as you like.
- Tap a transaction to edit or delete it. You can change its type too, between expense, income and transfer. Swipe a row to the left for **Edit** and **Delete**, or long-press it for the same menu.
- Tap a day's header to open that day in Analysis.
- **Delete many at once:** the trash icon in the filter bar puts a tick box on every row. Tick the ones to go, then **Delete all**. It asks once more first.

<br clear="right" />

### Built-in guides

- **A short tour** opens on the first launch. Close it with the **x**, the last page's button or a tap outside. To see it again, open **Settings → How to use the app → Welcome guide**.
- **Settings → How to use the app** lists 21 questions. Tap one to see each step in order, mostly as animated screenshots with numbered taps, in the app's language.

### Settings and data

- **Language:** English or Vietnamese, or follow the system.
- **Theme color:** the phone's own colors, one of 75 colors, or any color you mix. A red or yellow theme asks first, since it would hide the app's warning colors.
- **Dark mode:** an on/off switch. A new install follows the phone until you flip it.
- **Font size:** follow the phone, or turn on **Custom font size** and pick x0.7 to x1.3 (in steps of 0.05) on a slider.
- **Disable animations:** for the best performance on slow phones. Swiping between pages stays animated.
- **Long names and notes:** cut them with "…", or let them continue on new lines, up to 2 lines, 3 lines or without a limit.
- **Currency:** 20 common symbols, or type your own. Choose the **number format** (for example `1,234.56` or `1.234,56`) and **0, 1 or 2 decimal places**.
- **Date and time formats:** `dd/mm/yyyy` or `mm/dd/yyyy`, and 24-hour or AM/PM.
- **Backup and restore to one `.sqlite` file.** It holds everything: accounts, categories, transactions, budgets, settings and imported icons. A restore first keeps a safety copy of your current data on the device.

## Download

**[Get Outgo on Google Play](https://play.google.com/store/apps/details?id=io.github.ngth1010v.outgo)**, the recommended way to install it. Google Play also keeps it up to date.

Outgo comes in two editions. They are separate apps, so you can install both side by side:

| Edition | Where | App id |
| --- | --- | --- |
| Outgo | [Google Play](https://play.google.com/store/apps/details?id=io.github.ngth1010v.outgo) | `io.github.ngth1010v.outgo` |
| Outgo beta | APK on [GitHub Releases](https://github.com/ngth1010v/Outgo/releases/latest) | `io.github.ngth1010v.outgo.beta` |

New versions usually reach the beta first, so Google Play can be a version behind.

To install the beta APK:

1. Go to the [Releases page](https://github.com/ngth1010v/Outgo/releases/latest).
2. Download `Outgo.apk` from the latest release.
3. Open the file on your phone to install it. The first time, Android asks for permission to install apps from this source. Allow it, then tap **Install**.
4. Open **Outgo** from your app drawer.

Requires Android 11 (API 30) or newer. New beta versions install over the old one and keep your data.
To move your data between the two editions, use **Settings → Export backup** in one and **Settings → Restore from backup** in the other. A backup from a newer version may need the same or a newer version to restore.

> **Installed v5.1.1 from GitHub?** That release used the Google Play app id, and has been withdrawn. The beta is a different app, so it installs next to it instead of updating it. Export a backup in the old app, restore it in the beta, then uninstall the old app. To move to the Google Play edition instead, export the backup, uninstall the old app, install Outgo from Google Play, then restore.

> **Updating from v1.5.1 or older?** Starting with v1.6.0, releases are signed with a new key, so Android will not install them over an older version. First export a backup in **Settings → Export backup**. Then uninstall the old app, install the new one, and use **Settings → Restore from backup**.

## Build from source

Requirements: JDK 17+ and the Android SDK (`ANDROID_HOME` or `local.properties`).

```bash
build.bat            # debug APK   -> app\build\outputs\apk\debug\app-debug.apk
build.bat release    # release APK (R8 minified; needs a signing config, see below)
build.bat bundle     # release AAB for Google Play -> app\build\outputs\bundle\release\app-release.aab
build.bat clean      # clean, then debug APK
```

Or run Gradle directly: `gradlew.bat assembleDebug`, `gradlew.bat assembleRelease`, `gradlew.bat bundleRelease`.

The app id follows the Gradle task (see `app/build.gradle.kts`): a bundle task (the AAB for Google Play)
builds `io.github.ngth1010v.outgo`, everything else builds the beta app, `io.github.ngth1010v.outgo.beta`
(`io.github.ngth1010v.outgo.beta.debug` for debug builds). GitHub releases ship the beta APK.

### Release signing

`build.bat release` signs with the keystore named by `keystore.properties`. Both that file and the
`keystore/` directory are gitignored: a signing key in a public repository lets anyone build an APK
that Android installs straight over yours as an update. Without them the build still succeeds, but
the APK is unsigned and will not install.

Create your own once:

```bash
keytool -genkeypair -v -keystore keystore/outgo-release.jks -alias outgo \
        -keyalg RSA -keysize 4096 -validity 10000
```

Then write `keystore.properties` in the repository root (`storeFile` is resolved from there):

```properties
storeFile=keystore/outgo-release.jks
storePassword=…
keyAlias=outgo
keyPassword=…
```

Keep that keystore backed up somewhere private. Losing it means existing installs can never be
updated: they have to be uninstalled first, and Outgo keeps its data on the device only. For CI,
hold the keystore as a base64 secret and write both files during the job rather than committing
them. For Google Play, enrol in Play App Signing and keep this key as the private *upload* key.

Check what a build produced:

```bash
apksigner verify --verbose app\build\outputs\apk\release\app-release.apk
```

## Under the hood

- **Kotlin, Jetpack Compose and Material 3.** A single-activity app with no DI framework and no image-loading library.
- **One SQLite file (Room).** Money is stored as `Long` in hundredths of the currency unit, never as floating point. SQL triggers keep balances, monthly category totals and category usage counts up to date.
- **Fast cold start.** The first frame draws before the database opens. A committed **Baseline Profile** compiles the startup path and every animated transition ahead of time.

See [architecture.md](architecture.md) for the full design (in Vietnamese): data model, triggers, screens, backup format and performance budget.

## Privacy

Outgo does not collect or share your data. See the [privacy policy](https://outgo.ngth1010v.workers.dev/license/).

## License

[MIT](LICENSE) © ngth1010v. Interface icons and part of the category icons come from [Phosphor Icons](https://phosphoricons.com) ([MIT](app/src/main/res/raw/license_phosphor.txt)), some of them modified; the chart icons follow its style. Part of the category icons are redrawn from [Tabler Icons](https://tabler.io/icons) ([MIT](app/src/main/res/raw/license_tabler.txt)). The libraries in the app (AndroidX, Kotlin, kotlinx and Guava ListenableFuture) are under the [Apache License 2.0](app/src/main/res/raw/license_apache.txt).
