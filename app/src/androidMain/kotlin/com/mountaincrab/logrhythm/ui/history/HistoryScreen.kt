package com.mountaincrab.logrhythm.ui.history

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mountaincrab.logrhythm.ui.components.BottomTabBar
import com.mountaincrab.logrhythm.ui.components.EntryIconSizes
import com.mountaincrab.logrhythm.ui.components.MedicationFormIcon
import com.mountaincrab.logrhythm.ui.navigation.Screen
import com.mountaincrab.logrhythm.ui.theme.LocalAppPalette
import com.mountaincrab.logrhythm.ui.theme.RatingColors
import com.mountaincrab.logrhythm.ui.theme.medicationSeriesColor
import com.mountaincrab.logrhythm.data.local.entity.formatFoodNumber
import org.koin.compose.viewmodel.koinViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role

private val monthFmt = DateTimeFormatter.ofPattern("MMMM yyyy")
private val axisDateFmt = DateTimeFormatter.ofPattern("d MMM")

private class RatingOptions {
    var individual by mutableStateOf(false)
    var showAverage by mutableStateOf(true)
    var days by mutableStateOf(7)
}

@Composable
fun HistoryScreen(
    onTabSelect: (route: String) -> Unit,
    onOpenEntry: (kind: String, id: String) -> Unit,
    viewModel: HistoryViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val options = remember { RatingOptions() }
    val individual = options.individual
    val window = options.days.takeIf { individual && options.showAverage }
    val ratings = remember(state.ratings, state.rangeStart, state.rangeEnd, individual, window) {
        ratingSeries(state.ratings, state.rangeStart ?: state.rangeEnd, state.rangeEnd, individual, window)
    }
    val palette = LocalAppPalette.current

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Top bar
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp),
        ) {
            Text(text = "History", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.4).sp, color = MaterialTheme.colorScheme.onBackground)
            val sub = when (state.tab) {
                HistoryTab.CALENDAR -> "${state.daysLoggedThisMonth} days logged this month"
                HistoryTab.TRENDS -> {
                    val avg = ratings.average
                    val rangeLabel = state.range.label
                    if (avg != null) "Last $rangeLabel · avg rating ${"%.1f".format(avg)}"
                    else "Last $rangeLabel · no poops logged"
                }
            }
            Text(sub, fontSize = 13.sp, color = palette.fgMuted)
        }

        // Sub-tabs
        SubTabs(tab = state.tab, onSelect = viewModel::selectTab)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp),
        ) {
            when (state.tab) {
                HistoryTab.CALENDAR -> CalendarView(state, viewModel)
                HistoryTab.TRENDS -> TrendsView(state, viewModel, ratings, options)
            }
        }

        BottomTabBar(active = Screen.History.route, onSelect = onTabSelect)
    }
}

@Composable
private fun SubTabs(tab: HistoryTab, onSelect: (HistoryTab) -> Unit) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 14.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        SubTab(active = tab == HistoryTab.CALENDAR, icon = Icons.Outlined.CalendarMonth,
            label = "Calendar", modifier = Modifier.weight(1f)) { onSelect(HistoryTab.CALENDAR) }
        SubTab(active = tab == HistoryTab.TRENDS, icon = Icons.Outlined.TrendingUp,
            label = "Trends", modifier = Modifier.weight(1f)) { onSelect(HistoryTab.TRENDS) }
    }
}

@Composable
private fun SubTab(
    active: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val palette = LocalAppPalette.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (active) MaterialTheme.colorScheme.primary else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null,
            tint = if (active) MaterialTheme.colorScheme.onPrimary else palette.fgMuted,
            modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label,
            color = if (active) MaterialTheme.colorScheme.onPrimary else palette.fgMuted,
            fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun CalendarView(state: HistoryUiState, viewModel: HistoryViewModel) {
    val palette = LocalAppPalette.current

    // Month head
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(state.month.format(monthFmt),
            modifier = Modifier.weight(1f),
            fontSize = 18.sp, fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.3).sp,
            color = MaterialTheme.colorScheme.onBackground)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IconBtn(Icons.Outlined.ChevronLeft, viewModel::previousMonth)
            IconBtn(Icons.Outlined.ChevronRight, viewModel::nextMonth)
        }
    }

    // Calendar card
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surfaceRaised)
            .border(1.dp, palette.border, RoundedCornerShape(16.dp))
            .padding(14.dp),
    ) {
        // weekday header
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach { wd ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(wd, color = palette.fgFaint, fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp)
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))

        val firstDow = state.month.atDay(1).dayOfWeek
        // 0 = Mon, 6 = Sun
        val leading = (firstDow.value - DayOfWeek.MONDAY.value + 7) % 7
        val cells: List<CalendarDay?> = buildList {
            repeat(leading) { add(null) }
            addAll(state.calendarDays)
            while (size % 7 != 0) add(null)
        }
        cells.chunked(7).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                row.forEach { cell ->
                    Box(modifier = Modifier.weight(1f).aspectRatio(1f)) {
                        if (cell != null) CalendarCell(cell)
                    }
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    // Legend
    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surfaceRaised)
            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Worst rating per day", modifier = Modifier.weight(1f),
            color = palette.fgMuted, fontSize = 11.sp)
        (1..5).forEach { n ->
            val c = RatingColors.getValue(n)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(modifier = Modifier.size(14.dp).clip(RoundedCornerShape(4.dp)).background(c.bg))
                Text("$n", color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CalendarCell(cell: CalendarDay) {
    val palette = LocalAppPalette.current
    val rc = cell.worstRating?.let { RatingColors[it] }
    val bg: Color = when {
        cell.isFuture -> Color.Transparent
        rc != null -> rc.bg
        else -> MaterialTheme.colorScheme.surface
    }
    val fg: Color = when {
        cell.isFuture -> palette.fgDisabled
        rc != null -> rc.fg
        else -> palette.fgMuted
    }
    val borderColor =
        if (cell.isToday) MaterialTheme.colorScheme.primary else Color.Transparent

    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(11.dp))
            .background(bg)
            .border(2.dp, borderColor, RoundedCornerShape(11.dp)),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("${cell.date.dayOfMonth}", color = fg, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        if (cell.poopCount > 0) {
            Text("${cell.poopCount}×", color = fg.copy(alpha = 0.7f),
                fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun IconBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    val palette = LocalAppPalette.current
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(palette.surfaceRaised)
            .border(1.dp, palette.border, RoundedCornerShape(11.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = palette.fgMuted, modifier = Modifier.size(18.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrendsView(
    state: HistoryUiState,
    viewModel: HistoryViewModel,
    ratings: RatingSeries,
    options: RatingOptions,
) {
    val palette = LocalAppPalette.current

    // Range picker
    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        TrendsRange.entries.forEach { r ->
            val isOn = r == state.range
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (isOn) palette.surfaceHigh else Color.Transparent)
                    .clickable { viewModel.setRange(r) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(r.label,
                    color = if (isOn) MaterialTheme.colorScheme.onSurface else palette.fgMuted,
                    fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
    Spacer(modifier = Modifier.height(8.dp))

    // Blood rating chart
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surfaceRaised)
            .border(1.dp, palette.border, RoundedCornerShape(16.dp))
            .padding(16.dp),
    ) {
        Text("BLOOD RATING", color = palette.fgMuted,
            fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.1.sp)
        val avg = ratings.average
        FlowRow(
            Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(modifier = Modifier.padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = avg?.let { "%.1f".format(it) } ?: "—",
                    fontSize = 26.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp,
                    color = MaterialTheme.colorScheme.onSurface)
                Text(if (options.individual) "avg per poop" else "avg daily max", color = palette.fgMuted, fontSize = 12.sp)
            }
            RatingChoices(listOf("Daily max", "Each poop"), if (options.individual) 1 else 0) {
                options.individual = it == 1
            }
        }
        RatingLineChart(ratings, options.individual, state.rangeStart, state.rangeEnd)
        if (options.individual) {
            FlowRow(
                Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    Modifier.heightIn(min = 32.dp).padding(end = 8.dp)
                        .toggleable(options.showAverage, role = Role.Checkbox) { options.showAverage = it },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Checkbox(checked = options.showAverage, onCheckedChange = null)
                    Text("Rolling average", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                }
                if (options.showAverage) {
                    val windows = listOf(3, 7, 14, 30)
                    RatingChoices(windows.map { "${it}d" }, windows.indexOf(options.days)) {
                        options.days = windows[it]
                    }
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Frequency bars
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surfaceRaised)
            .border(1.dp, palette.border, RoundedCornerShape(16.dp))
            .padding(16.dp),
    ) {
        Text("POOPS PER DAY", color = palette.fgMuted,
            fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.1.sp)
        Row(modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("%.1f".format(state.frequencyAvg),
                fontSize = 32.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp,
                color = MaterialTheme.colorScheme.onSurface)
            Text("avg / day", color = palette.fgMuted, fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 4.dp))
        }
        FrequencyBarChart(state.frequencyBars, state.rangeStart, state.rangeEnd)
    }

    Spacer(modifier = Modifier.height(12.dp))

    ComponentTotalsCard(state)

    Spacer(modifier = Modifier.height(12.dp))

    // Medication totals — one row per medication, each in its own unit
    MedicationTotalsCard(state)

    Spacer(modifier = Modifier.height(12.dp))

    // Food suspects placeholder
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surfaceRaised)
            .border(1.dp, palette.border, RoundedCornerShape(16.dp))
            .padding(16.dp),
    ) {
        Text("FOOD SUSPECTS", color = palette.fgMuted,
            fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.1.sp)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Foods eaten in the 24h before a rating ≥ 3, ranked by how much they nudged the rating up or down. Needs more data — keep logging.",
            color = palette.fgMuted, fontSize = 12.sp, lineHeight = 17.sp,
        )
    }
}

/** One independently-scaled row per tracked component; unlike units never share an axis. */
@Composable
private fun ComponentTotalsCard(state: HistoryUiState) {
    val palette = LocalAppPalette.current
    Column(
        modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()
            .clip(RoundedCornerShape(16.dp)).background(palette.surfaceRaised)
            .border(1.dp, palette.border, RoundedCornerShape(16.dp)).padding(16.dp),
    ) {
        Text("FOOD COMPONENTS", color = palette.fgMuted, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.1.sp)
        if (state.componentSeries.isEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(
                if (state.hasComponents) "No component amounts logged in this range."
                else "Components will appear here after you add them in the Food library.",
                color = palette.fgMuted, fontSize = 12.sp, lineHeight = 17.sp,
            )
            return@Column
        }
        state.componentSeries.forEachIndexed { index, series ->
            if (index > 0) Box(Modifier.padding(top = 12.dp).fillMaxWidth().height(1.dp).background(palette.border))
            val color = medicationSeriesColor(series.colorIndex)
            Column(Modifier.padding(top = if (index == 0) 10.dp else 12.dp)) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(series.name, modifier = Modifier.weight(1f), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("${formatFoodNumber(series.total)} ${series.unit}", color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                MedicationSparkline(series.dailyTotals, series.peak, color)
                Row(Modifier.fillMaxWidth().padding(top = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${formatFoodNumber(series.avgPerDay)} ${series.unit} / day avg", color = palette.fgFaint, fontSize = 9.5.sp)
                    Text("peak ${formatFoodNumber(series.peak)} ${series.unit}", color = palette.fgFaint, fontSize = 9.5.sp)
                }
            }
        }
        XAxisLabels(state.rangeStart, state.rangeEnd)
    }
}

/**
 * Total taken per medication over the range.
 *
 * Deliberately one row per medication rather than one stacked chart: grams of one drug and
 * milligrams of another can't share an axis, and a total across them would be a number that
 * means nothing. Each row is scaled to its own peak and labelled with its own unit, so the
 * comparison is a medication against its own history — which is the one that matters.
 */
@Composable
private fun MedicationTotalsCard(state: HistoryUiState) {
    val palette = LocalAppPalette.current
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surfaceRaised)
            .border(1.dp, palette.border, RoundedCornerShape(16.dp))
            .padding(16.dp),
    ) {
        Text("MEDICATION · TOTAL TAKEN", color = palette.fgMuted,
            fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.1.sp)
        if (state.medicationSeries.isEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (state.hasMedications) "No doses logged in this range."
                else "No medications yet — add them on the Meds tab and doses will total up here.",
                color = palette.fgMuted, fontSize = 12.sp, lineHeight = 17.sp,
            )
            return@Column
        }
        state.medicationSeries.forEachIndexed { index, series ->
            MedicationSeriesRow(series, isFirst = index == 0)
        }
        // Every row shares the range's time axis, so it's labelled once at the foot.
        XAxisLabels(state.rangeStart, state.rangeEnd)
    }
}

@Composable
private fun MedicationSeriesRow(series: MedicationSeries, isFirst: Boolean) {
    val palette = LocalAppPalette.current
    val color = medicationSeriesColor(series.colorIndex)

    if (!isFirst) {
        Box(modifier = Modifier
            .padding(top = 12.dp)
            .fillMaxWidth()
            .height(1.dp)
            .background(palette.border))
    }
    Column(modifier = Modifier.padding(top = if (isFirst) 10.dp else 12.dp)) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MedicationFormIcon(form = series.form, size = EntryIconSizes.TrendsIcon)
            Text(series.name, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface)
            if (series.strength.isNotEmpty()) {
                Text(series.strength, fontSize = 10.5.sp, color = palette.fgFaint,
                    modifier = Modifier.weight(1f))
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
            Text(series.format(series.total), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = color)
        }
        Spacer(modifier = Modifier.height(8.dp))
        MedicationSparkline(series.dailyTotals, series.peak, color)
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("${series.format(series.avgPerDay, decimals = 1)} / day avg",
                color = palette.fgFaint, fontSize = 9.5.sp)
            Text("peak ${series.format(series.peak)}", color = palette.fgFaint, fontSize = 9.5.sp)
        }
    }
}

/** Daily totals for one medication, scaled to that medication's own peak. */
@Composable
private fun MedicationSparkline(dailyTotals: List<Double>, peak: Double, color: Color) {
    val palette = LocalAppPalette.current
    val emptyDayColor = palette.border
    Canvas(modifier = Modifier.fillMaxWidth().height(34.dp)) {
        if (dailyTotals.isEmpty()) return@Canvas
        val n = dailyTotals.size
        val w = size.width
        val h = size.height
        // Gaps shrink as the range grows so a year of bars still fits the width.
        val gap = 2.dp.toPx().coerceAtMost(w / n * 0.35f)
        val barW = ((w - gap * (n - 1)) / n).coerceAtLeast(1f)
        val stub = 2.dp.toPx()
        val radius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx(), 2.dp.toPx())
        val max = peak.takeIf { it > 0.0 } ?: 1.0
        dailyTotals.forEachIndexed { i, v ->
            val barH = if (v <= 0.0) stub else ((v / max).toFloat() * h).coerceAtLeast(stub)
            drawRoundRect(
                color = if (v <= 0.0) emptyDayColor else color,
                topLeft = Offset(i * (barW + gap), h - barH),
                size = androidx.compose.ui.geometry.Size(barW, barH),
                cornerRadius = radius,
            )
        }
    }
}

@Composable
private fun RatingChoices(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.clip(RoundedCornerShape(8.dp)).background(colors.surface).padding(2.dp)) {
        labels.forEachIndexed { index, label ->
            val active = selected == index
            Box(
                Modifier.sizeIn(minWidth = 40.dp, minHeight = 28.dp).clip(RoundedCornerShape(6.dp))
                    .background(if (active) colors.primary.copy(alpha = 0.16f) else Color.Transparent)
                    .selectable(active, role = Role.RadioButton) { onSelect(index) }
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = if (active) colors.primary else LocalAppPalette.current.fgMuted,
                    fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun RatingLineChart(
    ratings: RatingSeries,
    individual: Boolean,
    rangeStart: LocalDate?,
    rangeEnd: LocalDate,
) {
    val palette = LocalAppPalette.current
    val primary = MaterialTheme.colorScheme.primary
    val gridColor = palette.borderSubtle
    val chartHeight = 128.dp

    Row(modifier = Modifier.fillMaxWidth()) {
        // Y axis: rating scale 5 (top) → 1 (bottom), aligned with the grid lines.
        YAxisLabels(
            labels = listOf("5", "4", "3", "2", "1"),
            height = chartHeight,
            topPad = 4.dp,
            bottomPad = 12.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
            var selected by remember(ratings, individual) { mutableStateOf<RatingDot?>(null) }
            Canvas(modifier = Modifier.fillMaxWidth().height(chartHeight).pointerInput(ratings, individual) {
                if (!individual) return@pointerInput
                val pad = 6.dp.toPx()
                val width = size.width - 2 * pad
                val height = size.height - 8.dp.toPx() - 2 * pad
                detectTapGestures { tap ->
                    fun distance(dot: RatingDot) = (tap - Offset(
                        pad + dot.x * width, pad + (5 - dot.entry.rating) * height / 4,
                    )).getDistance()
                    selected = ratings.dots.minByOrNull { distance(it) }
                        ?.takeIf { distance(it) <= 24.dp.toPx() && it != selected }
                }
            }) {
                val pad = 6.dp.toPx()
                val w = size.width
                val h = size.height - 8.dp.toPx()
                val plotW = w - pad * 2
                // grid lines for 1..5
                for (n in 1..5) {
                    val y = pad + (1f - (n - 1) / 4f) * (h - pad * 2)
                    drawLine(gridColor, Offset(pad, y), Offset(w - pad, y), strokeWidth = 1.dp.toPx())
                }
                if (ratings.dots.isEmpty()) return@Canvas
                fun position(x: Float, rating: Float) =
                    Offset(pad + x * plotW, pad + (5f - rating) / 4f * (h - pad * 2))
                val path = Path()
                var connected = false
                fun add(point: Offset) {
                    if (connected) path.lineTo(point.x, point.y) else path.moveTo(point.x, point.y)
                    connected = true
                }
                if (individual) {
                    ratings.rolling.forEachIndexed { i, value ->
                        if (value == null) connected = false
                        else add(position((i + 0.5f) / ratings.rolling.size, value))
                    }
                } else {
                    ratings.dots.forEach { add(position(it.x, it.entry.rating.toFloat())) }
                }
                drawPath(path, color = primary, style = Stroke(width = 2.2.dp.toPx()))
                ratings.dots.forEach { dot ->
                    val center = position(dot.x, dot.entry.rating.toFloat())
                    if (dot == selected) drawCircle(primary, radius = 5.dp.toPx(), center = center)
                    RatingColors[dot.entry.rating]?.let {
                        drawCircle(it.bg, radius = 3.dp.toPx(), center = center)
                    }
                }
            }
            XAxisLabels(rangeStart, rangeEnd)
            selected?.entry?.let {
                Text("${it.time.format(DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm"))} · Rating ${it.rating}",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun FrequencyBarChart(
    bars: List<Pair<LocalDate, Int>>,
    rangeStart: LocalDate?,
    rangeEnd: LocalDate,
) {
    val palette = LocalAppPalette.current
    val primary = MaterialTheme.colorScheme.primary
    val danger = Color(0xFFF97316)
    val chartHeight = 70.dp
    val maxV = (bars.maxOfOrNull { it.second } ?: 0).coerceAtLeast(5)

    Row(modifier = Modifier.fillMaxWidth()) {
        // Y axis: poops-per-day count, max (top) → 0 (bottom).
        YAxisLabels(
            labels = listOf("$maxV", "0"),
            height = chartHeight,
            topPad = 0.dp,
            bottomPad = 0.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
            Canvas(modifier = Modifier.fillMaxWidth().height(chartHeight)) {
                if (bars.isEmpty()) return@Canvas
                val gap = 2.dp.toPx()
                val w = size.width
                val h = size.height
                val barW = (w - gap * (bars.size - 1)) / bars.size
                val maxVf = maxV.toFloat()
                bars.forEachIndexed { i, (_, v) ->
                    val x = i * (barW + gap)
                    val barH = if (v == 0) 2.dp.toPx() else (v / maxVf) * h
                    val color = if (v >= 3) danger else primary
                    drawRect(color = color, topLeft = Offset(x, h - barH),
                        size = androidx.compose.ui.geometry.Size(barW, barH))
                }
            }
            XAxisLabels(rangeStart, rangeEnd)
        }
    }
}

/** Vertical tick labels for a chart's Y axis, evenly spaced top → bottom. */
@Composable
private fun YAxisLabels(
    labels: List<String>,
    height: Dp,
    topPad: Dp,
    bottomPad: Dp,
) {
    val palette = LocalAppPalette.current
    Column(
        modifier = Modifier
            .width(18.dp)
            .height(height)
            .padding(top = topPad, bottom = bottomPad, end = 4.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.End,
    ) {
        labels.forEach { label ->
            Text(label, color = palette.fgFaint, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Start-of-range and "today" tick labels for a chart's X (time) axis. */
@Composable
private fun XAxisLabels(rangeStart: LocalDate?, rangeEnd: LocalDate) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, start = 6.dp, end = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(rangeStart?.format(axisDateFmt) ?: "—",
            color = palette.fgFaint, fontSize = 9.sp)
        Text("Today · ${rangeEnd.format(axisDateFmt)}",
            color = palette.fgFaint, fontSize = 9.sp)
    }
}
