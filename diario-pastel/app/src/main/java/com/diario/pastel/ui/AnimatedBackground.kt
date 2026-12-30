package com.diario.pastel.ui

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private class Particle(
    val x: Float,
    val size: Float,
    /** voltas completas durante um ciclo (inteiro, para o loop ser contínuo) */
    val rise: Int,
    val sway: Int,
    val phase: Float,
    val shape: Int,
    val color: Color,
)

private val ParticleColors = listOf(
    Color(0xFFFFB5D0), Color(0xFFC9B6FF), Color(0xFFA8E6CF),
    Color(0xFFFFD6A5), Color(0xFFB5DEFF), Color(0xFFFFF1A8),
)

/**
 * Fundo animado: o degradê pastel respira devagar e bolhas, estrelas e corações
 * flutuam para cima. Fica atrás de todas as telas.
 */
@Composable
fun AnimatedPastelBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val inf = rememberInfiniteTransition(label = "bg")
    val top by inf.animateColor(
        Color(0xFFFFE9F1), Color(0xFFE9E3FF),
        infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse), label = "top",
    )
    val mid by inf.animateColor(
        Color(0xFFF1E8FF), Color(0xFFDDF3FF),
        infiniteRepeatable(tween(11000, easing = LinearEasing), RepeatMode.Reverse), label = "mid",
    )
    val bottom by inf.animateColor(
        Color(0xFFDDF6EA), Color(0xFFFFEBD9),
        infiniteRepeatable(tween(13000, easing = LinearEasing), RepeatMode.Reverse), label = "bottom",
    )
    val t by inf.animateFloat(
        0f, 1f, infiniteRepeatable(tween(60000, easing = LinearEasing)), label = "t",
    )

    val particles = remember {
        val r = Random(11)
        List(16) {
            Particle(
                x = r.nextFloat(),
                size = 10f + r.nextFloat() * 26f,
                rise = 1 + r.nextInt(3),
                sway = 1 + r.nextInt(4),
                phase = r.nextFloat(),
                shape = r.nextInt(3),
                color = ParticleColors[r.nextInt(ParticleColors.size)],
            )
        }
    }

    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.verticalGradient(listOf(top, mid, bottom)))
            val density = this.density
            particles.forEach { p ->
                val prog = (t * p.rise + p.phase) % 1f
                val y = size.height * (1.1f - 1.2f * prog)
                val x = size.width * p.x +
                    sin((t * p.sway + p.phase) * 2 * PI).toFloat() * size.width * 0.04f
                val alpha = (sin(prog * PI).toFloat() * 0.6f).coerceIn(0f, 1f)
                val s = p.size * density
                val c = p.color.copy(alpha = alpha)
                when (p.shape) {
                    0 -> {
                        drawCircle(c.copy(alpha = alpha * 0.45f), s * 0.5f, Offset(x, y))
                        drawCircle(c, s * 0.5f, Offset(x, y), style = Stroke(width = 2f * density))
                    }
                    1 -> drawPath(starPath(x, y, s * 0.5f), c)
                    else -> drawPath(heartPath(x - s / 2, y - s / 2, s, s), c)
                }
            }
        }
        content()
    }
}
