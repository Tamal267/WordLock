package app.wordlock.ui.quiz

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import app.wordlock.ui.theme.Palette
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Slow drifting colour blobs. Animation state is read in the draw phase only -> no recomposition. */
@Composable
fun AuroraBackground(modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "aurora")
    val a = t.animateFloat(0f, 1f, infiniteRepeatable(tween(16_000, easing = LinearEasing), RepeatMode.Reverse), label = "a")
    val b = t.animateFloat(0f, 1f, infiniteRepeatable(tween(22_000, easing = LinearEasing), RepeatMode.Reverse), label = "b")

    Canvas(modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(Palette.BgTop, Palette.BgMid, Palette.BgBottom)))
        val w = size.width
        val h = size.height
        val av = a.value
        val bv = b.value
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Palette.Violet.copy(alpha = 0.38f), Color.Transparent),
                center = Offset(w * (0.15f + 0.55f * av), h * (0.12f + 0.10f * bv)),
                radius = w * 0.85f,
            ),
            radius = w * 0.85f,
            center = Offset(w * (0.15f + 0.55f * av), h * (0.12f + 0.10f * bv)),
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Palette.Cyan.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(w * (0.9f - 0.5f * bv), h * (0.55f + 0.12f * av)),
                radius = w * 0.8f,
            ),
            radius = w * 0.8f,
            center = Offset(w * (0.9f - 0.5f * bv), h * (0.55f + 0.12f * av)),
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Palette.Pink.copy(alpha = 0.18f), Color.Transparent),
                center = Offset(w * (0.2f + 0.3f * bv), h * (0.95f - 0.10f * av)),
                radius = w * 0.75f,
            ),
            radius = w * 0.75f,
            center = Offset(w * (0.2f + 0.3f * bv), h * (0.95f - 0.10f * av)),
        )
    }
}

private class Particle(
    val angle: Float,
    val speed: Float,
    val size: Float,
    val color: Color,
    val spin: Float,
)

private val confettiColors = listOf(Palette.Green, Palette.Cyan, Palette.Violet, Palette.Amber, Palette.Pink)

/** One-shot confetti burst; replays whenever [trigger] increases. Draw-phase only. */
@Composable
fun ConfettiBurst(trigger: Int, modifier: Modifier = Modifier) {
    val progress = remember { Animatable(1f) }
    val particles = remember(trigger) {
        val r = Random(trigger * 7919)
        List(34) {
            Particle(
                angle = (-Math.PI.toFloat()) * (0.1f + 0.8f * r.nextFloat()),
                speed = 0.35f + 0.65f * r.nextFloat(),
                size = 6f + 8f * r.nextFloat(),
                color = confettiColors[r.nextInt(confettiColors.size)],
                spin = 360f * (r.nextFloat() - 0.5f),
            )
        }
    }
    LaunchedEffect(trigger) {
        if (trigger > 0) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(1_150, easing = LinearOutSlowInEasing))
        }
    }
    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val p = progress.value
            if (p >= 1f) return@Canvas
            val origin = Offset(size.width / 2f, size.height * 0.62f)
            val reach = size.height * 0.55f
            val alpha = (1f - p).coerceIn(0f, 1f)
            for (pt in particles) {
                val x = origin.x + cos(pt.angle) * pt.speed * reach * p
                val y = origin.y + sin(pt.angle) * pt.speed * reach * p + 520f * p * p
                rotate(pt.spin * p, Offset(x, y)) {
                    drawRect(
                        color = pt.color.copy(alpha = alpha),
                        topLeft = Offset(x - pt.size / 2, y - pt.size / 2),
                        size = Size(pt.size, pt.size * 0.55f),
                    )
                }
            }
        }
    }
}
