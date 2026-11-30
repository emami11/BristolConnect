package com.example.britstolconnect.bins.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay
import com.example.britstolconnect.bins.data.BinType
import com.example.britstolconnect.bins.data.DemoData
import com.example.britstolconnect.bins.data.ScheduleGenerator
import com.example.britstolconnect.bins.weather.hotWeatherAdvice
import com.example.britstolconnect.bins.ui.theme.BristolBinsTheme

/** e.g. "Thursday 5 November" */
private val dayFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.UK)

/** Screens at least this wide (tablets, phones in landscape) get a two-column layout. */
private val TwoPaneMinWidth = 600.dp

/** Connects the ViewModel to the screen. Everything below just receives plain data. */
@Composable
fun BinsRoute(
    onEditSetup: () -> Unit,
    onReportMissed: () -> Unit,
    onWhichBin: () -> Unit,
    onFirstLaunch: () -> Unit,
    viewModel: BinsViewModel = viewModel(factory = BinsViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // On the very first launch, show the welcome walkthrough once (not again if they press Back).
    var welcomeShown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(uiState.needsSetup) {
        if (uiState.needsSetup && !welcomeShown) {
            welcomeShown = true
            onFirstLaunch()
        }
    }

    BinsHomeScreen(
        uiState = uiState,
        onEditSetup = onEditSetup,
        onGetStarted = onFirstLaunch,
        onReportMissed = onReportMissed,
        onWhichBin = onWhichBin,
        onBinsPutOutChanged = viewModel::setBinsPutOut
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BinsHomeScreen(
    uiState: BinsUiState,
    onEditSetup: () -> Unit,
    onGetStarted: () -> Unit,
    onReportMissed: () -> Unit,
    onWhichBin: () -> Unit,
    onBinsPutOutChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Bristol Bins", fontWeight = FontWeight.SemiBold) },
                actions = {
                    IconButton(onClick = onEditSetup) {
                        Icon(Icons.Filled.Settings, contentDescription = "Change bin day settings")
                    }
                }
            )
        }
    ) { innerPadding ->
        val contentModifier = Modifier
            .padding(innerPadding)
            .fillMaxSize()

        when {
            uiState.isLoading -> Box(contentModifier, contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            uiState.needsSetup -> Box(contentModifier.padding(16.dp), contentAlignment = Alignment.TopCenter) {
                SetupPromptCard(onGetStarted = onGetStarted, onWhichBin = onWhichBin)
            }
            else -> CollectionsLayout(
                uiState = uiState,
                onReportMissed = onReportMissed,
                onWhichBin = onWhichBin,
                onBinsPutOutChanged = onBinsPutOutChanged,
                modifier = contentModifier
            )
        }
    }
}

/** One column on phones; two side-by-side columns on wide screens. */
@Composable
private fun CollectionsLayout(
    uiState: BinsUiState,
    onReportMissed: () -> Unit,
    onWhichBin: () -> Unit,
    onBinsPutOutChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier) {
        if (maxWidth >= TwoPaneMinWidth) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SummaryContent(uiState, onReportMissed, onWhichBin, onBinsPutOutChanged)
                }
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    comingUp(uiState.upcomingDays)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SummaryContent(uiState, onReportMissed, onWhichBin, onBinsPutOutChanged)
                    }
                }
                comingUp(uiState.upcomingDays)
            }
        }
    }
}

/** The hero card, any hot-weather warning and the two shortcuts. */
@Composable
private fun SummaryContent(
    uiState: BinsUiState,
    onReportMissed: () -> Unit,
    onWhichBin: () -> Unit,
    onBinsPutOutChanged: (Boolean) -> Unit
) {
    uiState.nextDay?.let { nextDay ->
        NextCollectionHero(
            headline = uiState.headline,
            day = nextDay,
            urgent = uiState.isUrgent,
            binsPutOut = uiState.binsPutOut,
            onBinsPutOutChanged = onBinsPutOutChanged
        )
    }
    uiState.hotForecastC?.let { HotWeatherBanner(it) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilledTonalButton(onClick = onWhichBin, modifier = Modifier.weight(1f)) {
            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Which bin?")
        }
        OutlinedButton(onClick = onReportMissed, modifier = Modifier.weight(1f)) {
            Icon(Icons.Filled.Warning, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Missed bin")
        }
    }
}

/**
 * The hero: a countdown ring, drawn bins and – on the night – an "I've put them out" button.
 * When collection is tonight or today the card switches to the strong brand colour,
 * the bin lids lift and bob, and ticking them off snaps the lids shut with a buzz.
 */
@Composable
private fun NextCollectionHero(
    headline: String,
    day: CollectionDay,
    urgent: Boolean,
    binsPutOut: Boolean,
    onBinsPutOutChanged: (Boolean) -> Unit
) {
    // Re-check the time every 30 seconds so the ring keeps counting down while the screen is open.
    val now by produceState(initialValue = LocalDateTime.now()) {
        while (true) {
            delay(30_000)
            value = LocalDateTime.now()
        }
    }
    val countdown = countdownTo(day.date, now)

    // Calm teal gradient normally; deep, strong teal on collection night.
    val scheme = MaterialTheme.colorScheme
    val gradient = if (urgent) {
        listOf(scheme.primary, lerp(scheme.primary, Color.Black, 0.35f))
    } else {
        listOf(scheme.primaryContainer, lerp(scheme.primaryContainer, scheme.secondaryContainer, 0.9f))
    }
    val contentColour = if (urgent) scheme.onPrimary else scheme.onPrimaryContainer

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent, contentColor = contentColour)
    ) {
        Box(modifier = Modifier.background(Brush.linearGradient(gradient))) {
            HarbourWaves(colour = contentColour, modifier = Modifier.matchParentSize())
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CountdownRing(countdown = countdown)
                    Spacer(Modifier.width(16.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = headline,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(text = day.date.format(dayFormatter), style = MaterialTheme.typography.titleMedium)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    day.bins.forEachIndexed { index, bin ->
                        AnimatedBin(binType = bin, waiting = urgent, done = binsPutOut, index = index)
                    }
                }

                if (urgent) {
                    PutOutControl(done = binsPutOut, onChanged = onBinsPutOutChanged)
                }
            }
        }
    }
}

/** Two soft waves along the bottom of the hero – the same "harbour water" as the app icon. */
@Composable
private fun HarbourWaves(colour: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        fun wave(baseY: Float, height: Float, alpha: Float) {
            val path = Path().apply {
                moveTo(0f, baseY)
                cubicTo(w * 0.22f, baseY - height, w * 0.42f, baseY + height, w * 0.62f, baseY)
                cubicTo(w * 0.78f, baseY - height * 0.8f, w * 0.9f, baseY - height * 0.2f, w, baseY + height * 0.3f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(path, colour.copy(alpha = alpha))
        }
        wave(baseY = h * 0.80f, height = h * 0.06f, alpha = 0.06f)
        wave(baseY = h * 0.90f, height = h * 0.05f, alpha = 0.09f)
    }
}

@Composable
private fun PutOutControl(done: Boolean, onChanged: (Boolean) -> Unit) {
    val haptics = LocalHapticFeedback.current
    val onCard = LocalContentColor.current

    Box(modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        AnimatedContent(targetState = done, label = "putOut") { isDone ->
            if (isDone) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Bins are out – nice one!",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { onChanged(false) },
                        colors = ButtonDefaults.textButtonColors(contentColor = onCard)
                    ) { Text("Undo") }
                }
            } else {
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onChanged(true)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.onPrimary,
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("I've put them out", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** "Coming up" heading plus a timeline entry for each later collection day. */
private fun LazyListScope.comingUp(days: List<CollectionDay>) {
    item {
        Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)) {
            Text(
                text = "Coming up",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "next ${days.size} collections",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    itemsIndexed(days, key = { _, day -> day.date.toEpochDay() }) { index, day ->
        TimelineEntry(day = day, index = index, isLast = index == days.lastIndex)
    }
}

/** Shown if the resident skips the walkthrough without finishing setup. */
@Composable
private fun SetupPromptCard(onGetStarted: () -> Unit, onWhichBin: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BinType.entries.forEachIndexed { i, bin -> AnimatedBin(bin, waiting = true, done = false, index = i, size = 44.dp) }
            }
            Text(
                text = "Welcome to Bristol Bins",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Tell us your collection day and we'll show which bins go out when – including Christmas changes – and remind you the night before.",
                style = MaterialTheme.typography.bodyLarge
            )
            Button(onClick = onGetStarted) {
                Text("Get started")
            }
            OutlinedButton(onClick = onWhichBin) {
                Text("Which bin does it go in?")
            }
        }
    }
}

@Composable
private fun HotWeatherBanner(maxTempC: Double) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
        )
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Warning, contentDescription = null)
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Hot day ahead", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(hotWeatherAdvice(maxTempC), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

private val DateTileWidth = 56.dp
private val DateTileHeight = 72.dp
private val LIST_SPACING = 12.dp
private const val ENTRANCE_ANIMATION_LIMIT = 6 // only the first few cards slide in; the rest just appear
private val weekdayShort = DateTimeFormatter.ofPattern("EEE", Locale.UK)
private val monthShort = DateTimeFormatter.ofPattern("MMM", Locale.UK)

/**
 * One stop on the "Coming up" timeline: a calendar-style date tile, a dotted line down to the
 * next stop, and a card with that day's bins. Slides in one after another the first time.
 */
@Composable
private fun TimelineEntry(day: CollectionDay, index: Int, isLast: Boolean) {
    val lineColour = MaterialTheme.colorScheme.outlineVariant
    val appear = remember {
        MutableTransitionState(index >= ENTRANCE_ANIMATION_LIMIT).apply { targetState = true }
    }

    AnimatedVisibility(
        visibleState = appear,
        enter = fadeIn(tween(durationMillis = 350, delayMillis = index * 70)) +
            slideInVertically(tween(durationMillis = 350, delayMillis = index * 70)) { fullHeight -> fullHeight / 3 }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {} // TalkBack reads the whole entry in one go
                .drawBehind {
                    if (!isLast) {
                        val x = DateTileWidth.toPx() / 2
                        drawLine(
                            color = lineColour,
                            start = Offset(x, DateTileHeight.toPx() + 6.dp.toPx()),
                            end = Offset(x, size.height + LIST_SPACING.toPx()),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 6.dp.toPx()))
                        )
                    }
                }
        ) {
            DateTile(day)
            Spacer(Modifier.width(12.dp))
            CollectionCard(day, modifier = Modifier.weight(1f))
        }
    }
}

/** FRI / 4 / DEC, like a page torn off a desk calendar. Amber when the day has been moved. */
@Composable
private fun DateTile(day: CollectionDay) {
    val scheme = MaterialTheme.colorScheme
    val container = if (day.isMoved) scheme.tertiaryContainer else scheme.secondaryContainer
    val content = if (day.isMoved) scheme.onTertiaryContainer else scheme.onSecondaryContainer

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .size(width = DateTileWidth, height = DateTileHeight)
            .clip(RoundedCornerShape(16.dp))
            .background(container)
    ) {
        Text(day.date.format(weekdayShort).uppercase(), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = content)
        Text(day.date.dayOfMonth.toString(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = content)
        Text(day.date.format(monthShort).uppercase(), style = MaterialTheme.typography.labelSmall, color = content)
    }
}

/** The day's card: a strip of bin colours on top, "In 8 days", and a pill for each bin. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CollectionCard(day: CollectionDay, modifier: Modifier = Modifier) {
    val today = remember { LocalDate.now() }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        // Strip of this day's bin colours – black-bin and garden weeks stand out at a glance.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        ) {
            day.bins.forEach { bin ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(bin.colour())
                )
            }
        }
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = relativeDayLabel(day.date, today),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (day.isMoved) MovedTag()
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                day.bins.forEach { bin -> BinPill(bin) }
            }
        }
    }
}

/** A flipping bin badge and a short name, on a soft tint of the bin's own colour. */
@Composable
private fun BinPill(bin: BinType) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(CircleShape)
            .background(bin.colour().copy(alpha = 0.14f))
            .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp)
    ) {
        BinBadge(bin, size = 26.dp)
        Spacer(Modifier.width(6.dp))
        Text(bin.shortLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun MovedTag() {
    Text(
        text = "Moved – bank holiday",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.tertiaryContainer)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

// ---------- Previews ----------

private fun previewState(today: LocalDate, maxTemp: Double? = null, putOut: Boolean = false): BinsUiState {
    val collections = ScheduleGenerator.upcomingCollections(
        DemoData.household, today, weeksAhead = 4, pausedDays = DemoData.festivePause
    )
    val state = buildUiState(collections, today, nextDayMaxTempC = maxTemp, usualDay = DemoData.household.collectionDay)
    return if (putOut) state.copy(binsPutOut = true) else state
}

@Composable
private fun PreviewHome(uiState: BinsUiState) {
    BristolBinsTheme {
        BinsHomeScreen(uiState, onEditSetup = {}, onGetStarted = {}, onReportMissed = {}, onWhichBin = {}, onBinsPutOutChanged = {})
    }
}

@Preview(showBackground = true, name = "Wednesday – bins out tonight (urgent)")
@Composable
private fun TonightPreview() = PreviewHome(previewState(LocalDate.of(2026, 11, 4)))

@Preview(showBackground = true, name = "Tonight – bins put out")
@Composable
private fun PutOutPreview() = PreviewHome(previewState(LocalDate.of(2026, 11, 4), putOut = true))

@Preview(showBackground = true, name = "Hot day ahead")
@Composable
private fun HotDayPreview() = PreviewHome(previewState(LocalDate.of(2026, 11, 2), maxTemp = 27.0))

@Preview(showBackground = true, name = "Dark mode", uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DarkPreview() = PreviewHome(previewState(LocalDate.of(2026, 11, 4)))

@Preview(showBackground = true, name = "Tablet / landscape", widthDp = 900, heightDp = 600)
@Composable
private fun WidePreview() = PreviewHome(previewState(LocalDate.of(2026, 11, 2)))

@Preview(showBackground = true, name = "Christmas – moved collections", heightDp = 1200)
@Composable
private fun ChristmasPreview() = PreviewHome(previewState(LocalDate.of(2026, 12, 14)))

@Preview(showBackground = true, name = "Not set up yet")
@Composable
private fun NeedsSetupPreview() = PreviewHome(BinsUiState(isLoading = false, needsSetup = true))
