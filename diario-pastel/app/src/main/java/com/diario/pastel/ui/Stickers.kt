package com.diario.pastel.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun starPath(cx: Float, cy: Float, outer: Float, inner: Float = outer * 0.5f, points: Int = 5): Path {
    val p = Path()
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) outer else inner
        val a = -PI / 2 + i * PI / points
        val x = cx + (r * cos(a)).toFloat()
        val y = cy + (r * sin(a)).toFloat()
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    return p
}

fun heartPath(x: Float, y: Float, w: Float, h: Float): Path = Path().apply {
    moveTo(x + w * .5f, y + h * .92f)
    cubicTo(x - w * .12f, y + h * .52f, x + w * .08f, y - h * .05f, x + w * .5f, y + h * .28f)
    cubicTo(x + w * .92f, y - h * .05f, x + w * 1.12f, y + h * .52f, x + w * .5f, y + h * .92f)
    close()
}

/** Um adesivo desenhado em código (vetorial), numa área quadrada qualquer. */
class Sticker(val id: String, val name: String, val category: String = "Básicos", val draw: DrawScope.() -> Unit)

object Stickers {
    private val line = Color(0xFF6E5A7E)

    private val basics: List<Sticker> = listOf(
        Sticker("heart", "Coração") {
            val w = size.width; val h = size.height
            val p = heartPath(w * .08f, h * .08f, w * .84f, h * .84f)
            drawPath(p, Color(0xFFFF9EBB))
            drawPath(p, Color(0xFFE5688F), style = Stroke(w * .04f, join = StrokeJoin.Round))
            drawOval(Color.White.copy(alpha = .6f), Offset(w * .2f, h * .22f), Size(w * .14f, h * .1f))
        },
        Sticker("star", "Estrela") {
            val w = size.width; val h = size.height
            val p = starPath(w / 2, h * .54f, w * .46f)
            drawPath(p, Color(0xFFFFE08A))
            drawPath(p, Color(0xFFF2B84B), style = Stroke(w * .04f, join = StrokeJoin.Round))
            drawCircle(line, w * .03f, Offset(w * .42f, h * .54f))
            drawCircle(line, w * .03f, Offset(w * .58f, h * .54f))
            drawCircle(Color(0xFFFFB5C8), w * .035f, Offset(w * .36f, h * .62f))
            drawCircle(Color(0xFFFFB5C8), w * .035f, Offset(w * .64f, h * .62f))
        },
        Sticker("flower", "Flor") {
            val w = size.width; val h = size.height
            for (i in 0 until 6) {
                val a = i * PI / 3
                val c = Offset(w / 2 + (cos(a) * w * .22f).toFloat(), h / 2 + (sin(a) * h * .22f).toFloat())
                drawCircle(Color(0xFFFFB5D0), w * .17f, c)
                drawCircle(Color(0xFFF08DB0), w * .17f, c, style = Stroke(w * .018f))
            }
            drawCircle(Color(0xFFFFE27A), w * .13f, Offset(w / 2, h / 2))
            drawCircle(Color(0xFFF2B84B), w * .13f, Offset(w / 2, h / 2), style = Stroke(w * .02f))
        },
        Sticker("cloud", "Nuvem") {
            val w = size.width; val h = size.height
            val fill = Color(0xFFCDE7FF)
            val edge = Color(0xFF8CC3F0)
            fun shape(color: Color, grow: Float) {
                drawCircle(color, w * .2f + grow, Offset(w * .3f, h * .58f))
                drawCircle(color, w * .25f + grow, Offset(w * .5f, h * .45f))
                drawCircle(color, w * .2f + grow, Offset(w * .72f, h * .58f))
                drawRoundRect(
                    color, Offset(w * .15f - grow, h * .56f - grow),
                    Size(w * .7f + grow * 2, h * .22f + grow * 2), CornerRadius(w * .11f + grow),
                )
            }
            shape(edge, w * .02f)
            shape(fill, 0f)
            drawCircle(Color.White.copy(alpha = .7f), w * .05f, Offset(w * .4f, h * .36f))
            drawCircle(line, w * .025f, Offset(w * .42f, h * .6f))
            drawCircle(line, w * .025f, Offset(w * .58f, h * .6f))
        },
        Sticker("sun", "Sol") {
            val w = size.width; val h = size.height
            val c = Offset(w / 2, h / 2)
            for (i in 0 until 12) {
                val a = i * PI / 6
                drawLine(
                    Color(0xFFF7C948),
                    c + Offset((cos(a) * w * .32f).toFloat(), (sin(a) * w * .32f).toFloat()),
                    c + Offset((cos(a) * w * .46f).toFloat(), (sin(a) * w * .46f).toFloat()),
                    strokeWidth = w * .05f, cap = StrokeCap.Round,
                )
            }
            drawCircle(Color(0xFFFFE27A), w * .24f, c)
            drawCircle(Color(0xFFF7C948), w * .24f, c, style = Stroke(w * .025f))
            drawCircle(line, w * .025f, Offset(w * .43f, h * .47f))
            drawCircle(line, w * .025f, Offset(w * .57f, h * .47f))
            drawArc(
                line, 20f, 140f, false, Offset(w * .43f, h * .45f), Size(w * .14f, h * .1f),
                style = Stroke(w * .02f, cap = StrokeCap.Round),
            )
        },
        Sticker("moon", "Lua") {
            val w = size.width; val h = size.height
            val a = Path().apply { addOval(Rect(Offset(w * .15f, h * .1f), Size(w * .7f, h * .8f))) }
            val b = Path().apply { addOval(Rect(Offset(w * .4f, h * .02f), Size(w * .66f, h * .78f))) }
            val moon = Path.combine(PathOperation.Difference, a, b)
            drawPath(moon, Color(0xFFFFE9A0))
            drawPath(moon, Color(0xFFF2C94C), style = Stroke(w * .035f, join = StrokeJoin.Round))
            drawPath(starPath(w * .72f, h * .62f, w * .09f), Color(0xFFFFE08A))
            drawPath(starPath(w * .78f, h * .3f, w * .05f), Color(0xFFFFE08A))
        },
        Sticker("butterfly", "Borboleta") {
            val w = size.width; val h = size.height
            val pink = Color(0xFFFFB5D0); val lilac = Color(0xFFC9B6FF)
            drawOval(pink, Offset(w * .06f, h * .12f), Size(w * .42f, h * .42f))
            drawOval(pink, Offset(w * .52f, h * .12f), Size(w * .42f, h * .42f))
            drawOval(lilac, Offset(w * .14f, h * .48f), Size(w * .34f, h * .34f))
            drawOval(lilac, Offset(w * .52f, h * .48f), Size(w * .34f, h * .34f))
            drawCircle(Color.White.copy(alpha = .6f), w * .06f, Offset(w * .25f, h * .3f))
            drawCircle(Color.White.copy(alpha = .6f), w * .06f, Offset(w * .75f, h * .3f))
            drawRoundRect(line, Offset(w * .46f, h * .22f), Size(w * .08f, h * .56f), CornerRadius(w * .04f))
            drawLine(line, Offset(w * .48f, h * .24f), Offset(w * .38f, h * .1f), w * .02f, StrokeCap.Round)
            drawLine(line, Offset(w * .52f, h * .24f), Offset(w * .62f, h * .1f), w * .02f, StrokeCap.Round)
        },
        Sticker("cat", "Gatinho") {
            val w = size.width; val h = size.height
            val fur = Color(0xFFFFE3C9); val edge = Color(0xFFE3B58D)
            val earL = Path().apply { moveTo(w * .16f, h * .45f); lineTo(w * .2f, h * .1f); lineTo(w * .46f, h * .3f); close() }
            val earR = Path().apply { moveTo(w * .84f, h * .45f); lineTo(w * .8f, h * .1f); lineTo(w * .54f, h * .3f); close() }
            drawPath(earL, fur); drawPath(earR, fur)
            drawPath(earL, edge, style = Stroke(w * .03f, join = StrokeJoin.Round))
            drawPath(earR, edge, style = Stroke(w * .03f, join = StrokeJoin.Round))
            drawCircle(fur, w * .36f, Offset(w * .5f, h * .58f))
            drawCircle(edge, w * .36f, Offset(w * .5f, h * .58f), style = Stroke(w * .03f))
            drawOval(line, Offset(w * .33f, h * .5f), Size(w * .07f, h * .1f))
            drawOval(line, Offset(w * .6f, h * .5f), Size(w * .07f, h * .1f))
            drawCircle(Color(0xFFFFB5C8), w * .05f, Offset(w * .28f, h * .68f))
            drawCircle(Color(0xFFFFB5C8), w * .05f, Offset(w * .72f, h * .68f))
            drawCircle(Color(0xFFF08DB0), w * .035f, Offset(w * .5f, h * .63f))
            for (s in listOf(-1f, 1f)) {
                drawLine(line, Offset(w * (.5f + s * .18f), h * .66f), Offset(w * (.5f + s * .36f), h * .62f), w * .015f, StrokeCap.Round)
                drawLine(line, Offset(w * (.5f + s * .18f), h * .7f), Offset(w * (.5f + s * .36f), h * .72f), w * .015f, StrokeCap.Round)
            }
        },
        Sticker("mushroom", "Cogumelo") {
            val w = size.width; val h = size.height
            drawRoundRect(Color(0xFFFFF3E0), Offset(w * .36f, h * .5f), Size(w * .28f, h * .38f), CornerRadius(w * .09f))
            drawRoundRect(Color(0xFFE3B58D), Offset(w * .36f, h * .5f), Size(w * .28f, h * .38f), CornerRadius(w * .09f), style = Stroke(w * .025f))
            drawArc(Color(0xFFFF9EBB), 180f, 180f, true, Offset(w * .08f, h * .12f), Size(w * .84f, h * .8f))
            drawArc(Color(0xFFE5688F), 180f, 180f, true, Offset(w * .08f, h * .12f), Size(w * .84f, h * .8f), style = Stroke(w * .03f))
            drawCircle(Color.White, w * .07f, Offset(w * .3f, h * .38f))
            drawCircle(Color.White, w * .09f, Offset(w * .52f, h * .27f))
            drawCircle(Color.White, w * .06f, Offset(w * .72f, h * .4f))
            drawCircle(line, w * .02f, Offset(w * .45f, h * .66f))
            drawCircle(line, w * .02f, Offset(w * .55f, h * .66f))
        },
        Sticker("rainbow", "Arco-íris") {
            val w = size.width; val h = size.height
            val cols = listOf(0xFFF7A8B8, 0xFFFFD6A5, 0xFFFDFFB6, 0xFFCAFFBF, 0xFF9BF6FF, 0xFFBDB2FF)
            cols.forEachIndexed { i, c ->
                val r = w * (.44f - i * .05f)
                drawArc(
                    Color(c), 180f, 180f, false,
                    Offset(w / 2 - r, h * .72f - r), Size(r * 2, r * 2),
                    style = Stroke(w * .055f),
                )
            }
            for (cx in listOf(w * .08f, w * .92f)) {
                drawCircle(Color.White, w * .09f, Offset(cx, h * .74f))
                drawCircle(Color.White, w * .07f, Offset(cx + (if (cx < w / 2) w * .08f else -w * .08f), h * .77f))
            }
        },
        Sticker("cupcake", "Cupcake") {
            val w = size.width; val h = size.height
            val wrap = Path().apply {
                moveTo(w * .22f, h * .55f); lineTo(w * .78f, h * .55f)
                lineTo(w * .68f, h * .9f); lineTo(w * .32f, h * .9f); close()
            }
            drawPath(wrap, Color(0xFFF5A9C0))
            for (i in 1..3) {
                val x = w * (.22f + i * .14f)
                drawLine(Color(0xFFE5688F), Offset(x, h * .57f), Offset(w * (.32f + (i - 1) * .12f), h * .88f), w * .015f)
            }
            drawCircle(Color(0xFFFFE0EC), w * .26f, Offset(w * .5f, h * .48f))
            drawCircle(Color(0xFFFFE0EC), w * .2f, Offset(w * .5f, h * .32f))
            drawCircle(Color(0xFFF5A9C0), w * .26f, Offset(w * .5f, h * .48f), style = Stroke(w * .02f))
            drawCircle(Color(0xFFE5484D), w * .07f, Offset(w * .5f, h * .17f))
            drawCircle(Color.White.copy(alpha = .7f), w * .02f, Offset(w * .48f, h * .15f))
        },
        Sticker("tape", "Fita washi") {
            val w = size.width; val h = size.height
            rotate(-8f) {
                drawRect(Color(0xCCA8E6CF), Offset(w * .02f, h * .32f), Size(w * .96f, h * .36f))
                var x = -h * .4f
                while (x < w) {
                    drawLine(Color.White.copy(alpha = .55f), Offset(x + h * .36f, h * .32f), Offset(x, h * .68f), w * .035f)
                    x += w * .13f
                }
            }
        },
    )

    val categories = listOf("Básicos", "Amor", "Bichinhos", "Escola", "Natureza", "Clima", "Comida", "Festa")

    val all: List<Sticker> = basics + MoreStickers

    private val byId = all.associateBy { it.id }
    fun get(id: String): Sticker? = byId[id]

    val emojis: List<String> = listOf(
        "🌸", "🌈", "⭐", "💖", "🍀", "🦋", "🐶", "🐱", "🍓", "🍰", "☕", "📚",
        "🎵", "✨", "🌙", "☀️", "🌻", "🎀", "💌", "🧸", "🍃", "🔥", "🎈", "📷",
    )
}
