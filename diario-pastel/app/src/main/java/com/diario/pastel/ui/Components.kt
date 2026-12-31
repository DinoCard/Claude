package com.diario.pastel.ui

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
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

internal fun DrawScope.peak(cx: Float, topY: Float, halfW: Float, baseY: Float, body: Color, shade: Color, snow: Color) {
    val hgt = baseY - topY
    val lx = cx - halfW * .38f; val ly = topY + hgt * .46f
    val rx = cx + halfW * .32f; val ry = topY + hgt * .4f
    val mountain = Path().apply {
        moveTo(cx - halfW, baseY); lineTo(lx, ly); lineTo(cx, topY); lineTo(rx, ry); lineTo(cx + halfW, baseY); close()
    }
    drawPath(mountain, body)
    // lado na sombra
    drawPath(
        Path().apply {
            moveTo(cx, topY); lineTo(rx, ry); lineTo(cx + halfW, baseY)
            lineTo(cx + halfW * .1f, baseY); lineTo(cx + halfW * .02f, topY + hgt * .55f); close()
        },
        shade,
    )
    // neve
    val sy = topY + hgt * .36f
    drawPath(
        Path().apply {
            moveTo(cx, topY)
            lineTo(cx + (rx - cx) * .85f, topY + (ry - topY) * .85f)
            lineTo(cx + halfW * .26f, sy + hgt * .02f)
            lineTo(cx + halfW * .12f, sy - hgt * .04f)
            lineTo(cx, sy + hgt * .05f)
            lineTo(cx - halfW * .13f, sy - hgt * .03f)
            lineTo(cx - halfW * .26f, sy + hgt * .04f)
            lineTo(cx + (lx - cx) * .8f, topY + (ly - topY) * .8f)
            close()
        },
        snow,
    )
}

internal fun DrawScope.fir(x: Float, baseY: Float, s: Float, color: Color) {
    for (i in 0 until 3) {
        val top = baseY - s * (1.9f - i * .45f)
        val w = s * (.55f + i * .22f)
        drawPath(
            Path().apply { moveTo(x, top); lineTo(x + w, top + s * .95f); lineTo(x - w, top + s * .95f); close() },
            color,
        )
    }
    drawRect(Color(0xFF6B5B4E), Offset(x - s * .09f, baseY - s * .02f), androidx.compose.ui.geometry.Size(s * .18f, s * .25f))
}

/**
 * Paisagem dos Alpes suíços no topo da tela inicial: picos nevados em azul acinzentado,
 * prados e pinheiros em verde, e um chalé. Tudo fixo.
 */
@Composable
fun HeaderIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(270.dp)) {
        val w = size.width
        val h = size.height

        // céu
        drawRect(Brush.verticalGradient(listOf(Color(0xFFC3DCF3), Color(0xFFE3EFF9)), endY = h * .7f))
        drawCircle(Color.White.copy(alpha = .55f), h * .11f, Offset(w * .82f, h * .2f))
        drawCircle(Color(0xFFFFF6DC), h * .07f, Offset(w * .82f, h * .2f))
        cloudAt(w * .22f, h * .16f, w * .05f, Color.White.copy(alpha = .8f))
        cloudAt(w * .6f, h * .09f, w * .035f, Color.White.copy(alpha = .6f))

        // montanhas ao fundo (mais claras)
        peak(w * .12f, h * .30f, w * .34f, h * .72f, Color(0xFFA9C0D8), Color(0xFF93AAC6), Color(0xFFEAF2FA))
        peak(w * .86f, h * .27f, w * .36f, h * .72f, Color(0xFFA9C0D8), Color(0xFF93AAC6), Color(0xFFEAF2FA))
        // picos principais
        peak(w * .5f, h * .12f, w * .42f, h * .78f, Color(0xFF7E9BBA), Color(0xFF677F9F), Color.White)
        peak(w * .27f, h * .3f, w * .3f, h * .78f, Color(0xFF8FA9C6), Color(0xFF7690AF), Color(0xFFF2F7FC))
        peak(w * .74f, h * .24f, w * .32f, h * .78f, Color(0xFF8FA9C6), Color(0xFF7690AF), Color(0xFFF2F7FC))

        // névoa
        drawRect(
            Brush.verticalGradient(listOf(Color.Transparent, Color.White.copy(alpha = .45f)), startY = h * .5f, endY = h * .78f),
            Offset(0f, h * .5f), androidx.compose.ui.geometry.Size(w, h * .3f),
        )

        fun meadow(baseY: Float, amp: Float, top: Color, bottom: Color) {
            val p = Path().apply {
                moveTo(0f, h); lineTo(0f, baseY)
                cubicTo(w * .22f, baseY - amp, w * .42f, baseY + amp * .5f, w * .62f, baseY - amp * .2f)
                cubicTo(w * .8f, baseY - amp * .6f, w * .92f, baseY - amp * .2f, w, baseY - amp * .45f)
                lineTo(w, h); close()
            }
            drawPath(p, Brush.verticalGradient(listOf(top, bottom), startY = baseY - amp, endY = h))
        }
        meadow(h * .74f, h * .07f, Color(0xFF9CCBB0), Color(0xFF8FBFB0).copy(alpha = .0f))
        // pinheiros e chalé sobre o prado do fundo
        val fx = floatArrayOf(.06f, .13f, .2f, .78f, .86f, .94f)
        fx.forEachIndexed { i, f -> fir(w * f, h * (.8f - (i % 2) * .02f), w * .028f, Color(0xFF4E8C77)) }
        // chalé
        val cx = w * .66f; val cy = h * .8f; val cw = w * .07f
        drawRect(Color(0xFFC79C73), Offset(cx - cw, cy - cw * .8f), androidx.compose.ui.geometry.Size(cw * 2f, cw * .8f))
        drawPath(
            Path().apply { moveTo(cx - cw * 1.25f, cy - cw * .78f); lineTo(cx, cy - cw * 1.6f); lineTo(cx + cw * 1.25f, cy - cw * .78f); close() },
            Color(0xFF8B5E4B),
        )
        drawRect(Color(0xFFFFE9B8), Offset(cx - cw * .25f, cy - cw * .55f), androidx.compose.ui.geometry.Size(cw * .5f, cw * .5f))

        meadow(h * .86f, -h * .05f, Color(0xFF7FB89A), Color(0xFF6FA591).copy(alpha = 0f))
        fir(w * .1f, h * .93f, w * .04f, Color(0xFF3F7B67))
        fir(w * .9f, h * .92f, w * .045f, Color(0xFF3F7B67))
    }
}
