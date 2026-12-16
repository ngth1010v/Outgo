package io.github.ngth1010v.outgo.ui.component

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.ngth1010v.outgo.R
import io.github.ngth1010v.outgo.util.MonthKey
import java.util.Locale

/**
 * A borderless "10/2026 ▾" that opens a month grid with a year stepper, for a section header's
 * row: which month an editor's monthly settings are shown and saved for. Any year can be reached.
 */
@Composable
fun MonthPicker(monthKey: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    val description = stringResource(R.string.month_picker_label)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClickLabel = description) { open = true }
            .heightIn(min = 28.dp)
            .padding(horizontal = 6.dp),
    ) {
        Text(
            String.format(Locale.US, "%02d/%d", monthKey % 100, monthKey / 100),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Icon(
            painter = painterResource(R.drawable.ph_caret_down),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp).size(12.dp),
        )
    }
    if (open) {
        MonthGridDialog(monthKey, onDismiss = { open = false }) {
            open = false
            onSelect(it)
        }
    }
}

/** A month grid with a year stepper; months that fail [enabled] are greyed out. */
@Composable
fun MonthGridDialog(selected: Int, onDismiss: () -> Unit, enabled: (Int) -> Boolean = { true }, onSelect: (Int) -> Unit) {
    var year by remember { mutableIntStateOf(selected / 100) }
    val current = MonthKey.current()
    // App strings, not java.time: the device locale can differ from the language chosen in Settings.
    val monthNames = stringArrayResource(R.array.month_abbrev)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            StepperTitle(
                year.toString(),
                stringResource(R.string.month_picker_prev_year),
                stringResource(R.string.month_picker_next_year),
                canPrev = enabled(year * 100 - 100 + 12),
                canNext = enabled(year * 100 + 101),
            ) { year += it }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                (1..12).chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { m ->
                            val key = year * 100 + m
                            PickCell(monthNames[m - 1], key == selected, key == current, enabled(key), Modifier.weight(1f).heightIn(min = 40.dp)) { onSelect(key) }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSelect(current) }) { Text(stringResource(R.string.month_picker_this_month)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } },
    )
}

/** One choice of a picker grid: filled when [selected], ringed when it is the current period (easy to find again). */
@Composable
private fun PickCell(label: String, selected: Boolean, current: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        contentColor = when {
            selected -> MaterialTheme.colorScheme.onPrimary
            enabled -> MaterialTheme.colorScheme.onSurface
            else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
        },
        modifier = if (current && !selected) modifier.border(1.dp, MaterialTheme.colorScheme.primary, CircleShape) else modifier,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

/** A "Prev  [title]  Next" row for a picker dialog's title. */
@Composable
private fun StepperTitle(title: String, prevLabel: String, nextLabel: String, canPrev: Boolean, canNext: Boolean, onStep: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        IconButton(onClick = { onStep(-1) }, enabled = canPrev) {
            Icon(painterResource(R.drawable.ph_caret_right), prevLabel, Modifier.size(18.dp).rotate(180f))
        }
        Text(title, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
        IconButton(onClick = { onStep(1) }, enabled = canNext) {
            Icon(painterResource(R.drawable.ph_caret_right), nextLabel, Modifier.size(18.dp))
        }
    }
}

/**
 * A month calendar (weeks start on Monday) with a month stepper. Days are `yyyyMMdd`; only
 * [first]..[last] can be picked, and the stepper stays within their months.
 */
@Composable
fun DayCalendarDialog(selected: Int, first: Int, last: Int, today: Int, todayLabel: String, onDismiss: () -> Unit, onSelect: (Int) -> Unit) {
    var month by remember { mutableIntStateOf(selected / 100) }
    val weekdays = stringArrayResource(R.array.weekday_narrow)
    val ym = java.time.YearMonth.of(month / 100, month % 100)
    // Blank cells before the 1st: Monday is column 0.
    val lead = ym.atDay(1).dayOfWeek.value - 1
    val cells = List(lead) { 0 } + (1..ym.lengthOfMonth()).toList()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            StepperTitle(
                String.format(Locale.US, "%02d/%d", month % 100, month / 100),
                stringResource(R.string.analysis_previous_month),
                stringResource(R.string.analysis_next_month),
                canPrev = month > first / 100,
                canNext = month < last / 100,
            ) { delta -> ym.plusMonths(delta.toLong()).let { month = it.year * 100 + it.monthValue } }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row {
                    weekdays.forEach {
                        Text(it, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    }
                }
                // Always six rows, so the dialog does not change height between months.
                (cells + List(42 - cells.size) { 0 }).chunked(7).forEach { week ->
                    Row {
                        week.forEach { d ->
                            val cell = Modifier.weight(1f).aspectRatio(1f).padding(2.dp)
                            if (d == 0) {
                                Box(cell)
                            } else {
                                val key = month * 100 + d
                                PickCell(d.toString(), key == selected, key == today, key in first..last, cell) { onSelect(key) }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSelect(today) }, enabled = today in first..last) { Text(todayLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } },
    )
}

/** A grid of [years] (oldest first), three to a row. */
@Composable
fun YearGridDialog(selected: Int, years: List<Int>, current: Int, currentLabel: String, onDismiss: () -> Unit, onSelect: (Int) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.analysis_pick_year), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                years.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { y ->
                            PickCell(y.toString(), y == selected, y == current, true, Modifier.weight(1f).heightIn(min = 40.dp)) { onSelect(y) }
                        }
                        repeat(3 - row.size) { Box(Modifier.weight(1f)) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSelect(current) }, enabled = current in years) { Text(currentLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } },
    )
}
