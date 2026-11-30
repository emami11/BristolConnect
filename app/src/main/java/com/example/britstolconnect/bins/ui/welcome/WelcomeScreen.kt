package com.example.britstolconnect.bins.ui.welcome

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.example.britstolconnect.bins.data.BinType
import com.example.britstolconnect.bins.ui.AnimatedBin
import com.example.britstolconnect.bins.ui.theme.BristolBinsTheme

/** One page of the walkthrough. Either the bins illustration or an icon goes at the top. */
private data class WelcomePage(
    val title: String,
    val body: String,
    val icon: ImageVector? = null
)

private val pages = listOf(
    WelcomePage(
        title = "Never miss bin day",
        body = "See which bins go out and when – fortnightly black bins, weekly recycling and food, and Christmas changes worked out for you."
    ),
    WelcomePage(
        title = "Not sure which bin?",
        body = "Scan a product's barcode or search the A–Z, and we'll tell you where each part goes under Bristol's rules.",
        icon = Icons.Filled.Search
    ),
    WelcomePage(
        title = "A nudge the night before",
        body = "Get a reminder the evening before – with a heads-up when it's going to be hot and crews start early.",
        icon = Icons.Filled.Notifications
    )
)

/** First-launch walkthrough: three swipeable pages, then into setup. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WelcomeScreen(onGetStarted: () -> Unit, modifier: Modifier = Modifier) {
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == pages.lastIndex

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.primaryContainer) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (!isLastPage) TextButton(onClick = onGetStarted) { Text("Skip") }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { index ->
                PageContent(pages[index], isFirst = index == 0)
            }

            PageDots(count = pages.size, current = pagerState.currentPage)
            Spacer(Modifier.height(24.dp))

            Button(
                onClick = {
                    if (isLastPage) onGetStarted()
                    else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
                    .height(52.dp)
            ) {
                Text(if (isLastPage) "Set up my bin days" else "Next", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PageContent(page: WelcomePage, isFirst: Boolean) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (isFirst) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BinType.entries.forEachIndexed { i, bin ->
                    AnimatedBin(binType = bin, waiting = true, done = false, index = i, size = 60.dp)
                }
            }
        } else if (page.icon != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            ) {
                Icon(page.icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(56.dp))
            }
        }
        Spacer(Modifier.height(40.dp))
        Text(
            page.title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
        Text(
            page.body,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 420.dp)
        )
    }
}

/** The little "page 2 of 3" dots; the current one stretches into a pill. */
@Composable
private fun PageDots(count: Int, current: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.semantics { contentDescription = "Page ${current + 1} of $count" }
    ) {
        repeat(count) { index ->
            val width by animateDpAsState(if (index == current) 24.dp else 8.dp, label = "dot")
            Box(
                modifier = Modifier
                    .height(8.dp)
                    .width(width)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        if (index == current) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                    )
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun WelcomePreview() {
    BristolBinsTheme { WelcomeScreen(onGetStarted = {}) }
}
