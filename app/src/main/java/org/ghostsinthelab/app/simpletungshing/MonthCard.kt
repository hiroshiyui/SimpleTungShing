package org.ghostsinthelab.app.simpletungshing

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.heading
import org.ghostsinthelab.app.simpletungshing.data.WorshipDays
import org.ghostsinthelab.app.simpletungshing.data.WorshipGroup
import org.ghostsinthelab.app.simpletungshing.data.Almanac
import org.ghostsinthelab.app.simpletungshing.data.CalendarData
import org.ghostsinthelab.app.simpletungshing.data.SolarTerms
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

/**
 * One day of the month grid; [label] is null outside the dataset range. [spoken] is the
 * label as a screen reader should say it (農曆 prefixed to a lunar day or month).
 */
private class MonthCell(
    val date: LocalDate,
    val label: String?,
    val spoken: String?,
    val highlighted: Boolean,
    /** The enabled [WorshipGroup]s this day belongs to; a dot marks it when non-empty. */
    val worship: Set<WorshipGroup>,
)

/**
 * The month of [selected] as a Sunday-first grid, each day with its 節氣, or else its
 * lunar day (the month name on 初一). Tapping a day or stepping months calls [onSelect].
 * Offering days in [worshipGroups] (see [WorshipDays]) carry a dot under their label.
 */
@Composable
fun MonthCard(
    selected: LocalDate,
    calendar: CalendarData,
    worshipGroups: Set<WorshipGroup>,
    onSelect: (LocalDate) -> Unit,
) {
    val month = YearMonth.from(selected)
    val today = LocalDate.now()
    val locale = LocalConfiguration.current.locales[0]
    val cells = remember(month, calendar, worshipGroups) {
        (1..month.lengthOfMonth()).map { day ->
            val date = month.atDay(day)
            val lunar = calendar.lookup(date)
            val term = lunar?.let { SolarTerms.termOn(date) }
            val worship = lunar?.let { WorshipDays.enabledGroupsOf(it, worshipGroups) }.orEmpty()
            when {
                lunar == null -> MonthCell(date, null, null, false, emptySet())
                term != null -> MonthCell(date, term, term, true, worship)
                lunar.day == 1 -> Almanac.monthName(lunar.month, lunar.isLeapMonth).let { MonthCell(date, it, "農曆$it", true, worship) }
                else -> Almanac.dayName(lunar.day).let { MonthCell(date, it, "農曆$it", false, worship) }
            }
        }
    }
    // Blank cells before the 1st so that columns run Sunday to Saturday.
    val weeks = (List(month.atDay(1).dayOfWeek.value % 7) { null } + cells).chunked(7)

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonthStep("‹", stringResource(R.string.previous_month), month > YearMonth.from(calendar.firstDate)) {
                    onSelect(clamp(selected.minusMonths(1), calendar))
                }
                Text(
                    month.format(DateTimeFormatter.ofPattern(stringResource(R.string.month_title_pattern), locale)),
                    modifier = Modifier.weight(1f).semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
                MonthStep("›", stringResource(R.string.next_month), month < YearMonth.from(calendar.lastDate)) {
                    onSelect(clamp(selected.plusMonths(1), calendar))
                }
            }
            Row {
                for (i in 0L..6L) {
                    Text(
                        DayOfWeek.SUNDAY.plus(i).getDisplayName(TextStyle.SHORT, locale),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            for (week in weeks) {
                Row {
                    for (i in 0..6) {
                        val cell = week.getOrNull(i)
                        // A minimum rather than a fixed height, so large fonts grow the row instead of clipping.
                        val cellModifier = Modifier.weight(1f).heightIn(min = 52.dp).padding(2.dp)
                        if (cell == null) {
                            Column(cellModifier) {}
                        } else {
                            DayCell(cell, cell.date == selected, cell.date == today, cellModifier) {
                                onSelect(cell.date)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthStep(symbol: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.semantics { contentDescription = description },
    ) { Text(symbol, fontSize = 24.sp) }
}

@Composable
private fun DayCell(
    cell: MonthCell,
    isSelected: Boolean,
    isToday: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(8.dp)
    val inRange = cell.label != null
    val dot = cell.worship.isNotEmpty()
    val locale = LocalConfiguration.current.locales[0]
    val worshipLabels = cell.worship.map { stringResource(it.spokenLabel) }
    // One announcement per cell: the date, its lunar day or 節氣, "worship day (group)" when marked, and "today" when it is.
    val description = listOfNotNull(
        cell.date.format(DateTimeFormatter.ofPattern(stringResource(R.string.day_cell_pattern), locale)),
        cell.spoken,
        if (dot) stringResource(R.string.worship_day, worshipLabels.joinToString("、")) else null,
        stringResource(R.string.today).takeIf { isToday },
    ).joinToString(", ")
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (isSelected) colors.primary else Color.Transparent)
            .border(1.dp, if (isToday && !isSelected) colors.primary else Color.Transparent, shape)
            .selectable(selected = isSelected, enabled = inRange, role = Role.Button, onClick = onClick)
            // On the clickable node itself, so the description, role and selected state are one item.
            .semantics { contentDescription = description }
            .alpha(if (inRange) 1f else 0.38f),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            // The texts are already in the description; without this TalkBack reads them again.
            modifier = Modifier.clearAndSetSemantics {},
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                cell.date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) colors.onPrimary else colors.onSurface,
            )
            cell.label?.let {
                // Wraps rather than clipping: a cut month name (十一月 → 十一) would read as a lunar day.
                Text(
                    it,
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        isSelected -> colors.onPrimary
                        cell.highlighted -> colors.primary
                        else -> colors.onSurfaceVariant
                    },
                    textAlign = TextAlign.Center,
                )
            }
            // The dot sits in its own slot under the label, so it never overlaps a wrapped label;
            // the slot is kept on unmarked days too, so the numbers of a row stay aligned. The
            // tertiary colour stands apart from the primary used for selection and today.
            Box(
                Modifier
                    .padding(top = 2.dp)
                    .size(6.dp)
                    .background(
                        when {
                            !dot -> Color.Transparent
                            isSelected -> colors.onPrimary
                            else -> colors.tertiary
                        },
                        CircleShape,
                    ),
            )
        }
    }
}

/** Keeps month stepping inside the dataset range. */
private fun clamp(date: LocalDate, calendar: CalendarData): LocalDate = when {
    date < calendar.firstDate -> calendar.firstDate
    date > calendar.lastDate -> calendar.lastDate
    else -> date
}
