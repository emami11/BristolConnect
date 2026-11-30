package com.example.britstolconnect.bins.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.britstolconnect.bins.calendar.CalendarDay
import com.example.britstolconnect.bins.calendar.monthGrid
import com.example.britstolconnect.bins.data.BinType
import com.example.britstolconnect.bins.data.DemoData
import com.example.britstolconnect.bins.data.ScheduleGenerator
import com.example.britstolconnect.bins.reminders.joinNaturally
import com.example.britstolconnect.bins.ui.BinBadge
import com.example.britstolconnect.bins.ui.colour
import com.example.britstolconnect.bins.ui.theme.BristolBinsTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.UK)
private val fullDateFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.UK)

@Composable
fun CalendarRoute(viewModel: CalendarViewModel = viewModel(factory = CalendarViewModel.Factory)) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CalendarScreen(
        uiState = uiState,
        onPrevious = viewModel::previousMonth,
        onNext = viewModel::nextMonth,
        onSelect = viewModel::select
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    uiState: CalendarUiState,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text("Calendar", fontWeight = FontWeight.SemiBold) }) }
    ) { innerPadding ->
        when {
            uiState.isLoading -> Box(Modifier.padding(innerPadding).fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            uiState.needsSetup -> Box(Modifier.padding(innerPadding).fillMaxSize().padding(24.dp)) {
                Text("Set up your bin days on the Home tab to see your calendar.", style = MaterialTheme.typography.bodyLarge)
            }
            else -> Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .wrapContentWidth(Alignment.CenterHorizontally)
                    .widthIn(max = 560.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MonthHeader(uiState.month, uiState.canGoBack, uiState.canGoForward, onPrevious, onNext)
                WeekdayLabels()
                MonthGrid(uiState.cells, uiState.selected?.date, onSelect)
                Legend()
                uiState.selected?.let { DayDetails(it, uiState.usualDay) }
            }
        }
    }
}

@Composable
private fun MonthHeader(month: YearMonth, canGoBack: Boolean, canGoForward: Boolean, onPrevious: () -> Unit, onNext: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        IconButton(onClick = onPrevious, enabled = canGoBack) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
        }
        Text(
            text = month.format(monthFormatter),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onNext, enabled = canGoForward) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
        }
    }
}

@Composable
private fun WeekdayLabels() {
    Row(modifier = Modifier.fillMaxWidth()) {
        DayOfWeek.entries.forEach { day ->
            Text(
                text = day.getDisplayName(TextStyle.NARROW, Locale.UK),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MonthGrid(cells: List<CalendarDay?>, selected: LocalDate?, onSelect: (LocalDate) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        cells.chunked(7).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                week.forEach { cell ->
                    Box(modifier = Modifier.weight(1f).aspectRatio(0.85f)) {
                        if (cell != null) DayCell(cell, isSelected = cell.date == selected, onSelect = onSelect)
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(day: CalendarDay, isSelected: Boolean, onSelect: (LocalDate) -> Unit) {
    val hasBins = day.bins.isNotEmpty()
    val background = when {
        isSelected -> MaterialTheme.colorScheme.primary
        hasBins -> MaterialTheme.colorScheme.primaryContainer
        else -> Color.Transparent
    }
    val textColour = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        day.isMoved -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val description = buildString {
        append(day.date.format(fullDateFormatter))
        if (hasBins) append(", ").append(joinNaturally(day.bins.map { it.displayName.lowercase() }))
        if (day.isMoved) append(", moved because of a bank holiday")
        if (day.isToday) append(", today")
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .then(
                if (day.isToday && !isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                else Modifier
            )
            .clickable(role = Role.Button) { onSelect(day.date) }
            .semantics { contentDescription = description }
    ) {
        Text(
            text = day.date.dayOfMonth.toString() + if (day.isMoved) "★" else "",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (hasBins || day.isToday) FontWeight.Bold else FontWeight.Normal,
            color = textColour
        )
        if (hasBins) {
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                day.bins.forEach { bin ->
                    Box(Modifier.size(6.dp).clip(CircleShape).background(bin.colour()))
                }
            }
        }
    }
}

@Composable
private fun Legend() {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BinType.entries.forEach { bin ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(bin.colour()))
                    Spacer(Modifier.width(4.dp))
                    Text(bin.displayName.substringBefore(' '), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Text(
            "★ Moved from your usual day because of a bank holiday",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.tertiary
        )
    }
}

@Composable
private fun DayDetails(day: CalendarDay, usualDay: DayOfWeek?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(day.date.format(fullDateFormatter), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (day.bins.isEmpty()) {
                Text("No collection on this day.", style = MaterialTheme.typography.bodyMedium)
            } else {
                day.bins.forEach { bin ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BinBadge(bin, size = 28.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(bin.displayName, style = MaterialTheme.typography.titleSmall)
                            Text(bin.containers, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                if (day.isMoved && usualDay != null) {
                    Text(
                        "Moved from your usual ${usualDay.getDisplayName(TextStyle.FULL, Locale.UK)} because crews aren't working over the bank holiday.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }
    }
}

// ---------- Previews ----------

@Preview(showBackground = true, name = "December – Christmas moves", heightDp = 900)
@Composable
private fun DecemberPreview() {
    val month = YearMonth.of(2026, 12)
    val collections = ScheduleGenerator.upcomingCollections(
        DemoData.household, month.atDay(1).minusDays(7), weeksAhead = 7, pausedDays = DemoData.festivePause
    )
    val cells = monthGrid(month, collections, DemoData.household.collectionDay, LocalDate.of(2026, 12, 1))
    BristolBinsTheme {
        CalendarScreen(
            uiState = CalendarUiState(
                isLoading = false,
                month = month,
                cells = cells,
                selected = cells.filterNotNull().firstOrNull { it.isMoved },
                usualDay = DemoData.household.collectionDay
            ),
            onPrevious = {}, onNext = {}, onSelect = {}
        )
    }
}
