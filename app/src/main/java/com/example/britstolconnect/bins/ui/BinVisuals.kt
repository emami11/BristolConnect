package com.example.britstolconnect.bins.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.britstolconnect.bins.data.BinType
import kotlin.random.Random

/** Colour for each bin, matching the real containers so residents recognise them instantly. */
fun BinType.colour(): Color = when (this) {
    BinType.RUBBISH -> Color(0xFF37474F)   // charcoal – black wheelie bin
    BinType.RECYCLING -> Color(0xFF1565C0) // blue – recycling box and bags
    BinType.FOOD -> Color(0xFF6D4C41)      // brown – food waste bin
    BinType.GARDEN -> Color(0xFF2E7D32)    // green – garden waste bin
}

/**
 * A little white wheelie bin in a circle of that bin's colour, used on every bins screen.
 * Its lid flips open and slams shut every few seconds. Each badge gets a slightly random start,
 * so a list full of bins ripples naturally rather than flapping in perfect unison.
 * Pass animated = false for a still badge (and it's always still if the user turned animations off).
 */
@Composable
fun BinBadge(
    binType: BinType,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    animated: Boolean = true
) {
    val jitter = remember { Random.nextInt(0, 700) }
    val lid = rememberFlippingLid(
        maxAngle = 34f,
        periodMillis = 2800,
        startDelayMillis = binType.ordinal * 300 + jitter,
        enabled = animated && rememberAnimationsEnabled()
    )

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(binType.colour()),
        contentAlignment = Alignment.Center
    ) {
        WheelieBinDrawing(
            color = Color.White,
            lidColor = Color.White,
            lidAngle = { lid.value },
            modifier = Modifier
                .offset(y = size * 0.04f)
                .size(width = size * 0.56f, height = size * 0.68f)
        )
    }
}
