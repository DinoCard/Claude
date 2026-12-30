package com.diario.pastel.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Número do dia com um marca-texto pastel por baixo. */
@Composable
fun DayNumeral(millis: Long, accent: Color, fontSize: Int = 28, modifier: Modifier = Modifier) {
    Box(modifier) {
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = 3.dp)
                .width((fontSize * 1.05f).dp)
                .height((fontSize * .3f).dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = .6f)),
        )
        Text(fmt("dd", millis), fontSize = fontSize.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
    }
}

/**
 * Paisagem pastel do topo da tela inicial: sol que pulsa, nuvens à deriva e colinas que
 * se desfazem no fundo animado.
 */
@Composable
fun HeaderIllustration(modifier: Modifier = Modifier) {
    val inf = rememberInfiniteTransition(label = "header")
    val t by inf.animateFloat(
        0f, 1f, infiniteRepeatable(tween(90000, easing = LinearEasing)), label = "clouds",
    )
    val glow by inf.animateFloat(
        .75f, 1f,
        infiniteRepeatable(tween(3500, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "glow",
    )

    Canvas(modifier.fillMaxWidth().height(250.dp)) {
        val w = size.width
        val h = size.height

        val sun = Offset(w * .8f, h * .3f)
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFFFFE9A8).copy(alpha = .9f * glow), Color.Transparent), sun, h * .5f),
            h * .5f, sun,
        )
        drawCircle(Color(0xFFFFE08A), h * .12f, sun)

        fun cloud(startX: Float, y: Float, s: Float, loops: Int, alpha: Float) {
            val frac = (startX + t * loops) % 1f
            cloudAt(w * (frac * 1.4f - .2f), y, s, Color.White.copy(alpha = alpha))
        }
        cloud(.1f, h * .2f, w * .06f, 2, .85f)
        cloud(.55f, h * .36f, w * .045f, 3, .6f)
        cloud(.85f, h * .12f, w * .035f, 1, .5f)

        fun hill(baseY: Float, amp: Float, color: Color) {
            val p = Path().apply {
                moveTo(0f, h); lineTo(0f, baseY)
                cubicTo(w * .25f, baseY - amp, w * .45f, baseY + amp * .6f, w * .65f, baseY - amp * .2f)
                cubicTo(w * .8f, baseY - amp * .7f, w * .92f, baseY - amp * .3f, w, baseY - amp * .5f)
                lineTo(w, h); close()
            }
            drawPath(p, Brush.verticalGradient(listOf(color, color.copy(alpha = 0f)), startY = baseY - amp, endY = h))
        }
        hill(h * .6f, h * .2f, Color(0xFFC9B6FF).copy(alpha = .7f))
        hill(h * .72f, -h * .14f, Color(0xFFA8E6CF).copy(alpha = .85f))
        hill(h * .86f, h * .09f, Color(0xFFFFC2D6))
    }
}
