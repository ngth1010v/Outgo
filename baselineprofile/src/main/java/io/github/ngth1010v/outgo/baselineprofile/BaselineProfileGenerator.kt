package io.github.ngth1010v.outgo.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.Until
import java.util.regex.Pattern
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Generates the baseline + startup profile: `gradlew :app:generateBaselineProfile` with an
 * API 33+ emulator/device connected. Assumes the device UI language is English.
 *
 * Journeys cover cold start (startup profile) and every screen switch that stutters on
 * un-compiled code: the Trade type tabs, the category sheet, each bottom-bar switch, the Home
 * history tabs and scroll, the Category tabs, an Analysis sub screen and the guide popup.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() = rule.collect(packageName = PACKAGE, includeInStartupProfile = true) {
        pressHome()
        startActivityAndWait()
        closeTour()
        device.wait(Until.hasObject(By.text("Save")), TIMEOUT)

        animationJourney()
    }
}

/** Picks expert mode (it has every screen), then pages through and closes the tour a fresh install opens over the first screen; later launches have none. */
internal fun MacrobenchmarkScope.closeTour() {
    if (device.wait(Until.hasObject(By.text("Expert mode")), TIMEOUT)) tap(By.text("Expert mode"))
    if (!device.wait(Until.hasObject(By.text("Welcome to Outgo")), TIMEOUT)) return
    closeGuide()
}

/** Pages through the open guide and closes it on its last page. */
private fun MacrobenchmarkScope.closeGuide() {
    while (device.hasObject(By.text("Next"))) tap(By.text("Next"))
    tap(By.text("Got it"))
}

/** Walks every animated transition once; shared with [FrameBenchmark]. */
internal fun MacrobenchmarkScope.animationJourney() {
    // Trade: type tabs, the quick picks (their label under the amount slides) and the "All categories" sheet.
    tap(By.text("Income"))
    tap(By.text("Transfer"))
    // The "To" account's cell, the last "Cash" on screen: picked, then taken away.
    tapLast(By.text("Cash"))
    tapLast(By.text("Cash"))
    tap(By.text("Expense"))
    // Another parent, then another subcategory of the same one.
    for (category in listOf("Fuel", "Eating out", "Groceries")) tapLast(By.text(category))
    tap(By.textStartsWith("All"))
    // Back only once the sheet is really up; on the bare Trade screen it would leave the app.
    if (device.wait(Until.hasObject(By.text("Select a category")), TIMEOUT)) {
        device.pressBack()
        device.waitForIdle()
        Thread.sleep(700)
    }

    // Every bottom-bar destination, left to right and back. The Add tab opens the keyboard over
    // the bar, so it is closed before each tap.
    for (tab in listOf("Home", "Accounts", "Categories", "Add", "Analysis", "History", "Settings", "Home")) {
        hideKeyboard()
        tap(By.desc(tab))
    }

    // The tabs swiped, which moves the bottom bar's indicator with the finger.
    val y = device.displayHeight / 2
    device.swipe(device.displayWidth * 4 / 5, y, device.displayWidth / 5, y, 20)
    device.waitForIdle()
    Thread.sleep(700)

    // History: the filter sheet and a scroll through the list.
    tap(By.desc("History"))
    tap(By.desc("Filter"))
    if (device.wait(Until.hasObject(By.text("Clear filter")), TIMEOUT)) {
        device.pressBack()
        device.waitForIdle()
        Thread.sleep(700)
    }
    device.findObject(By.scrollable(true))?.let {
        it.fling(Direction.DOWN)
        device.waitForIdle()
        it.fling(Direction.UP)
        device.waitForIdle()
    }

    // Category tabs.
    tap(By.desc("Categories"))
    tap(By.text("Income"))
    tap(By.text("Expense"))

    // Editors: a category's (Budget section and its month picker), then an account's Savings
    // target section. Names are the first-launch seed's, which follows the device language: the
    // English UI this runs on gets the English names.
    tap(By.text("Food & drink"))
    openMonthPicker()
    device.pressBack()
    tap(By.desc("Accounts"))
    tap(By.text("Cash"))
    tap(By.text("Savings"))
    openMonthPicker()
    tap(By.text("Normal"))
    device.pressBack()
    device.waitForIdle()
    Thread.sleep(700)

    // Analysis: the month list scrolled through, plus a step back a month (the neighbour page
    // follows the scroll position) — that is what compiles the hand-drawn charts. The year page has
    // its own list, scrolled through the same way.
    tap(By.desc("Analysis"))
    flingDownAndUp()
    tap(By.desc("Previous month"))
    flingDownAndUp()
    tap(By.text("Year"))
    flingDownAndUp()
    // Day mode: its own pager and chart list (hourly charts).
    tap(By.text("Day"))
    flingDownAndUp()
    tap(By.desc("Previous day"))
    flingDownAndUp()

    // Settings' how-to list and one of its guides.
    tap(By.desc("Settings"))
    fling(Direction.DOWN)
    tap(By.text("How to use the app"))
    tap(By.text("How do I add an expense or income?"))
    closeGuide()
    device.pressBack()
    device.waitForIdle()
}

/** Opens an editor section's month picker (its "MM/yyyy" label), then closes it with Back. */
private fun MacrobenchmarkScope.openMonthPicker() {
    tap(By.text(Pattern.compile("\\d{2}/\\d{4}")))
    if (device.wait(Until.hasObject(By.text("This month")), TIMEOUT)) {
        device.pressBack()
        device.waitForIdle()
        Thread.sleep(700)
    }
}

/** Closes the soft keyboard if it is up (Back would leave the app when it isn't). */
private fun MacrobenchmarkScope.hideKeyboard() {
    if ("mInputShown=true" in device.executeShellCommand("dumpsys input_method")) {
        device.pressBack()
        device.waitForIdle()
    }
}

private fun MacrobenchmarkScope.flingDownAndUp() {
    fling(Direction.DOWN)
    fling(Direction.UP)
}

private fun MacrobenchmarkScope.fling(direction: Direction) {
    // The list can be recomposed (a page settling in) between finding and flinging it; find it again.
    for (attempt in 1..3) {
        try {
            device.findObject(By.scrollable(true))?.fling(direction)
            break
        } catch (_: StaleObjectException) {
            device.waitForIdle()
        }
    }
    device.waitForIdle()
}

/** Taps the last match: a quick pick, not its name in the label above. Skipped when it is not on screen. */
private fun MacrobenchmarkScope.tapLast(selector: BySelector) {
    try {
        device.findObjects(selector.pkg(PACKAGE)).lastOrNull()?.click()
    } catch (_: StaleObjectException) {
    }
    device.waitForIdle()
    Thread.sleep(700)
}

private fun MacrobenchmarkScope.tap(selector: BySelector) {
    // Only Outgo's own views: the Add tab opens the keyboard, whose gear is also "Settings".
    val own = selector.pkg(PACKAGE)
    // A node found mid-animation can be recycled before the click lands; look it up again.
    for (attempt in 1..3) {
        try {
            device.wait(Until.findObject(own), TIMEOUT)?.click()
            break
        } catch (_: StaleObjectException) {
            device.waitForIdle()
        }
    }
    device.waitForIdle()
    // Let the screen settle (data loads, sheet animations) so its frames are recorded.
    Thread.sleep(700)
}

// The connected tests run against an APK build, which is the beta app (see app/build.gradle.kts).
internal const val PACKAGE = "io.github.ngth1010v.outgo.beta"
internal const val TIMEOUT = 5_000L
