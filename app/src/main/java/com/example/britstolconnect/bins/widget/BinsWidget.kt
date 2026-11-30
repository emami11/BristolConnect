package com.example.britstolconnect.bins.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import kotlinx.coroutines.flow.first
import com.example.britstolconnect.MainActivity
import com.example.britstolconnect.bins.data.BinType
import com.example.britstolconnect.bins.ui.buildUiState
import com.example.britstolconnect.bins.ui.colour
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.example.britstolconnect.bins.BinsContainer

/** What the widget shows. null means "not set up yet". */
data class WidgetSummary(
    val headline: String,
    val dateText: String,
    val bins: List<BinType>
)

private val widgetDateFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.UK)

/**
 * The home-screen widget: "Put your bins out tonight" plus which bins, without opening the app.
 * Built with Jetpack Glance, which turns Compose-style code into a home-screen widget.
 */
class BinsWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val summary = loadSummary(context)
        provideContent {
            GlanceTheme {
                WidgetContent(summary)
            }
        }
    }

    /** Same data as the home screen – reuses the container, repository and buildUiState. */
    private suspend fun loadSummary(context: Context): WidgetSummary? {
        val container = BinsContainer.from(context)
        val household = container.householdStore.household.first() ?: return null
        val today = LocalDate.now()
        val collections = container.binRepository.upcomingCollections(household, from = today, weeksAhead = 3)
        val state = buildUiState(collections, today)
        val next = state.nextDay ?: return null
        return WidgetSummary(state.headline, next.date.format(widgetDateFormatter), next.bins)
    }
}

@Composable
private fun WidgetContent(summary: WidgetSummary?) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(20.dp)
            .padding(14.dp)
            .clickable(actionStartActivity<MainActivity>())
    ) {
        if (summary == null) {
            Text(
                text = "Bristol Bins",
                style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 16.sp, color = GlanceTheme.colors.onSurface)
            )
            Text(
                text = "Tap to set up your bin days",
                style = TextStyle(fontSize = 13.sp, color = GlanceTheme.colors.onSurfaceVariant)
            )
        } else {
            Text(
                text = summary.headline,
                style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 16.sp, color = GlanceTheme.colors.onSurface),
                maxLines = 2
            )
            Text(
                text = summary.dateText,
                style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant)
            )
            Spacer(modifier = GlanceModifier.height(8.dp))
            summary.bins.forEach { bin ->
                Row(
                    modifier = GlanceModifier.padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = GlanceModifier
                            .size(12.dp)
                            .cornerRadius(6.dp)
                            .background(ColorProvider(bin.colour()))
                    ) {}
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Text(
                        text = bin.displayName,
                        style = TextStyle(fontSize = 13.sp, color = GlanceTheme.colors.onSurface)
                    )
                }
            }
        }
    }
}

/** Android talks to the widget through this receiver (registered in AndroidManifest.xml). */
class BinsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BinsWidget()
}

/** Redraws every Bristol Bins widget – call after settings change or a reminder fires. */
class WidgetRefresher(private val context: Context) {
    suspend fun refresh() {
        BinsWidget().updateAll(context)
    }
}
