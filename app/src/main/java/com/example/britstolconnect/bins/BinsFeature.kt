package com.example.britstolconnect.bins

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.britstolconnect.bins.ui.theme.BristolBinsTheme

/**
 * The whole bin collection feature in one composable.
 *
 * This is the only thing the rest of BristolConnect needs to call, for example from the
 * shared home screen's "Bins" tile. The feature brings its own theme and navigation.
 */
@Composable
fun BinsFeature(modifier: Modifier = Modifier) {
    BristolBinsTheme {
        BinsNavHost(modifier = modifier.fillMaxSize())
    }
}
