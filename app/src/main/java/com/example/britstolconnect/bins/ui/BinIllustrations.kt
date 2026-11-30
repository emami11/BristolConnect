package com.example.britstolconnect.bins.ui

import android.provider.Settings
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.britstolconnect.bins.data.BinType

/** Short names that fit under a drawing. */
val BinType.shortLabel: String
    get() = when (this) {
        BinType.RUBBISH -> "General"
        BinType.RECYCLING -> "Recycling"
        BinType.FOOD -> "Food"
        BinType.GARDEN -> "Garden"
    }

/**
 * False if the user has switched off animations in Android's accessibility settings
 * ("Remove animations"). Every moving bin respects this and sits still instead.
 */
@Composable
fun rememberAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
    }
}

/**
 * A lid that, on repeat: flips open, holds for a moment, slams shut, bounces once, then rests.
 * [startDelayMillis] staggers bins so they don't all flip at exactly the same time.
 */
@Composable
fun rememberFlippingLid(
    maxAngle: Float = 32f,
    periodMillis: Int = 2600,
    startDelayMillis: Int = 0,
    enabled: Boolean = true
): State<Float> {
    if (!enabled) return remember { mutableFloatStateOf(0f) }

    val transition = rememberInfiniteTransition(label = "flippingLid")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = periodMillis
                0f at 0
                maxAngle at 300 using FastOutSlowInEasing  // flip open
                maxAngle at 520                           // hold
                0f at 700 using FastOutLinearInEasing     // slam shut
                maxAngle * 0.18f at 790                   // little bounce
                0f at 880
                0f at periodMillis                         // rest until the next flip
            },
            initialStartOffset = StartOffset(startDelayMillis)
        ),
        label = "lidAngle"
    )
}

/**
 * A wheelie bin drawn with shapes (no image files), so it can be any colour and its lid can move.
 *
 * [lidAngle] is a function rather than a number on purpose: the angle is only read while *drawing*,
 * so an animating lid just redraws this one small canvas each frame instead of rebuilding the screen.
 */
@Composable
fun WheelieBinDrawing(
    color: Color,
    lidAngle: () -> Float,
    modifier: Modifier = Modifier,
    lidColor: Color = lerp(color, Color.Black, 0.3f)
) {
    val ridge = Color.Black.copy(alpha = 0.18f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val top = h * 0.30f
        val bottom = h * 0.88f

        // Body: a trapezium, wider at the top like a real wheelie bin.
        val body = Path().apply {
            moveTo(w * 0.14f, top)
            lineTo(w * 0.86f, top)
            lineTo(w * 0.78f, bottom)
            lineTo(w * 0.22f, bottom)
            close()
        }
        drawPath(body, color)

        // Two moulded ridges down the front.
        drawLine(ridge, Offset(w * 0.38f, top + h * 0.07f), Offset(w * 0.40f, bottom - h * 0.07f), strokeWidth = w * 0.035f, cap = StrokeCap.Round)
        drawLine(ridge, Offset(w * 0.62f, top + h * 0.07f), Offset(w * 0.60f, bottom - h * 0.07f), strokeWidth = w * 0.035f, cap = StrokeCap.Round)

        // Wheel.
        drawCircle(Color(0xFF1C1C1C), radius = w * 0.09f, center = Offset(w * 0.74f, h * 0.90f))
        drawCircle(Color(0xFF616161), radius = w * 0.035f, center = Offset(w * 0.74f, h * 0.90f))

        // Lid + handle, rotated around the hinge at the back-left corner.
        rotate(degrees = -lidAngle(), pivot = Offset(w * 0.10f, top)) {
            drawRoundRect(
                color = lidColor,
                topLeft = Offset(w * 0.08f, top - h * 0.085f),
                size = Size(w * 0.84f, h * 0.085f),
                cornerRadius = CornerRadius(w * 0.04f)
            )
            drawRoundRect(
                color = lidColor,
                topLeft = Offset(w * 0.38f, top - h * 0.13f),
                size = Size(w * 0.24f, h * 0.05f),
                cornerRadius = CornerRadius(w * 0.02f)
            )
        }
    }
}

/**
 * A big bin with a label underneath, as used on the home screen and welcome walkthrough.
 * - done: lid snaps shut with a bouncy spring and stays shut (job done!)
 * - waiting (collection tonight/today): lid up and eagerly bobbing ("put me out!")
 * - otherwise: the lid flips every few seconds, just to say hello
 */
@Composable
fun AnimatedBin(binType: BinType, waiting: Boolean, done: Boolean, index: Int, size: Dp = 56.dp) {
    val motion = rememberAnimationsEnabled()

    val settle by animateFloatAsState(
        targetValue = if (waiting && !done) 24f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "lid"
    )

    val movement: State<Float>? = when {
        !motion || done -> null
        waiting -> {
            val transition = rememberInfiniteTransition(label = "waiting")
            transition.animateFloat(
                initialValue = 0f,
                targetValue = 10f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 700),
                    repeatMode = RepeatMode.Reverse,
                    initialStartOffset = StartOffset(index * 120)
                ),
                label = "bob"
            )
        }
        else -> rememberFlippingLid(maxAngle = 30f, periodMillis = 3200, startDelayMillis = index * 350)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.semantics { contentDescription = "${binType.displayName} bin" }
    ) {
        WheelieBinDrawing(
            color = binType.colour(),
            lidAngle = { settle + (movement?.value ?: 0f) },
            modifier = Modifier.size(width = size, height = size * 1.25f)
        )
        Text(binType.shortLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    }
}

/** A ring that fills up as bin day gets closer, with the time left in the middle. */
@Composable
fun CountdownRing(countdown: Countdown, modifier: Modifier = Modifier, size: Dp = 96.dp) {
    val progress by animateFloatAsState(targetValue = countdown.fractionElapsed, animationSpec = tween(900), label = "ring")
    val colour = LocalContentColor.current

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "${countdown.label} ${countdown.sublabel}" }
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = this.size.minDimension * 0.09f
            val inset = stroke / 2
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(
                color = colour.copy(alpha = 0.2f), startAngle = 0f, sweepAngle = 360f, useCenter = false,
                topLeft = Offset(inset, inset), size = arcSize, style = Stroke(width = stroke)
            )
            drawArc(
                color = colour, startAngle = -90f, sweepAngle = 360f * progress, useCenter = false,
                topLeft = Offset(inset, inset), size = arcSize, style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(countdown.label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(countdown.sublabel, style = MaterialTheme.typography.labelSmall)
        }
    }
}
