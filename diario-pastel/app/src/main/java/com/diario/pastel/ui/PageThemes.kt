package com.diario.pastel.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Margem (em dp) entre a borda da página e a área onde o texto é escrito. */
data class PageInsets(val l: Int, val t: Int, val r: Int, val b: Int)

class PageTheme(
    val id: Int,
    val name: String,
    val category: String,
    /** cor representativa: usada nos cartões da tela inicial */
    val base: Color,
    /** cor de texto sugerida para esta página */
    val text: Color,
    val inset: PageInsets,
)

object PageThemes {
    val categories = listOf("Simples", "Cartas", "Memos", "Decorativos", "Paisagens", "Noite", "Fofos", "Estações")

    private val basic = listOf(
        PageTheme(0, "Papel", "Simples", Color(0xFFFFFBF2), Ink, PageInsets(20, 16, 20, 16)),
        PageTheme(1, "Pautado", "Simples", Color(0xFFFDF8FF), Ink, PageInsets(52, 16, 20, 16)),
        PageTheme(2, "Quadriculado", "Simples", Color(0xFFF1FFF9), Ink, PageInsets(20, 16, 20, 16)),
        PageTheme(3, "Pontilhado", "Simples", Color(0xFFFFF6EC), Ink, PageInsets(20, 16, 20, 16)),
        PageTheme(4, "Carta aérea", "Cartas", Color(0xFFFFFDF8), Ink, PageInsets(28, 96, 28, 36)),
        PageTheme(5, "Carta de amor", "Cartas", Color(0xFFFFEAF1), Color(0xFF7A3550), PageInsets(28, 96, 28, 44)),
        PageTheme(6, "Pergaminho", "Cartas", Color(0xFFF3E2BE), Color(0xFF5A4630), PageInsets(32, 32, 32, 56)),
        PageTheme(7, "Memo amarelo", "Memos", Color(0xFFFFF3A8), Color(0xFF5A4F1E), PageInsets(24, 40, 24, 32)),
        PageTheme(8, "Memo espiral", "Memos", Color(0xFFFFE0EA), Ink, PageInsets(56, 20, 20, 20)),
        PageTheme(9, "Memo com fita", "Memos", Color(0xFFE9DEFF), Ink, PageInsets(28, 52, 28, 52)),
        PageTheme(10, "Jardim", "Decorativos", Color(0xFFFFFAEB), Ink, PageInsets(40, 56, 40, 56)),
        PageTheme(11, "Céu de algodão", "Decorativos", Color(0xFFD6ECFF), Color(0xFF3F4F7A), PageInsets(24, 24, 24, 24)),
        PageTheme(12, "Noite estrelada", "Decorativos", Color(0xFF8E8BC8), Color(0xFFF8F4FF), PageInsets(24, 24, 24, 24)),
        PageTheme(13, "Kraft", "Decorativos", Color(0xFFE8D3B5), Color(0xFF5A4630), PageInsets(32, 32, 32, 32)),
        PageTheme(14, "Aquarela", "Decorativos", Color(0xFFFFF4F8), Ink, PageInsets(24, 24, 24, 24)),
    )

    val all: List<PageTheme> = basic + MorePageThemes

    fun byId(id: Int): PageTheme = all.firstOrNull { it.id == id } ?: all[0]
}

private fun DrawScope.stripeBand(y: Float, band: Float, seg: Float, c1: Color, c2: Color) {
    var x = -seg
    var i = 0
    while (x < size.width) {
        val p = Path().apply {
            moveTo(x + band, y); lineTo(x + seg + band, y); lineTo(x + seg, y + band); lineTo(x, y + band); close()
        }
        drawPath(p, if (i % 2 == 0) c1 else c2)
        x += seg
        i++
    }
}

internal fun DrawScope.flowerAt(cx: Float, cy: Float, r: Float, petal: Color) {
    for (i in 0 until 5) {
        val a = i * 2 * PI / 5 - PI / 2
        drawCircle(petal, r * .5f, Offset(cx + (cos(a) * r * .55f).toFloat(), cy + (sin(a) * r * .55f).toFloat()))
    }
    drawCircle(Color(0xFFFFE27A), r * .3f, Offset(cx, cy))
}

private fun DrawScope.leafAt(cx: Float, cy: Float, r: Float, deg: Float) {
    rotate(deg, Offset(cx, cy)) {
        drawOval(Color(0xFFBFE8C9), Offset(cx - r, cy - r * .4f), Size(r * 2, r * .8f))
    }
}

internal fun DrawScope.cloudAt(cx: Float, cy: Float, s: Float, color: Color) {
    drawCircle(color, s * .5f, Offset(cx - s * .6f, cy + s * .1f))
    drawCircle(color, s * .7f, Offset(cx, cy - s * .15f))
    drawCircle(color, s * .5f, Offset(cx + s * .65f, cy + s * .1f))
    drawRoundRect(
        color, Offset(cx - s * 1.1f, cy + s * .05f), Size(s * 2.2f, s * .55f),
        androidx.compose.ui.geometry.CornerRadius(s * .27f),
    )
}

/**
 * Desenha o fundo de uma página. Em [preview] (miniatura) as medidas são proporcionais ao
 * tamanho; na página real usam dp, para que linhas e quadrados tenham tamanho de caderno.
 */
fun DrawScope.drawPage(id: Int, preview: Boolean) {
    val w = size.width
    val h = size.height
    val u = if (preview) h / 9f else 28.dp.toPx()
    val px = if (preview) 1f else 1.dp.toPx()
    val theme = PageThemes.byId(id)

    when (id) {
        0 -> drawRect(theme.base)
        1 -> {
            drawRect(theme.base)
            var y = u * 1.5f
            while (y < h) { drawLine(Color(0xFFD9CCF0), Offset(0f, y), Offset(w, y), px * 1.2f); y += u }
            drawLine(Color(0xFFF5B5C8), Offset(w * .15f, 0f), Offset(w * .15f, h), px * 1.5f)
        }
        2 -> {
            drawRect(theme.base)
            var y = u
            while (y < h) { drawLine(Color(0xFFC9EBDD), Offset(0f, y), Offset(w, y), px); y += u }
            var x = u
            while (x < w) { drawLine(Color(0xFFC9EBDD), Offset(x, 0f), Offset(x, h), px); x += u }
        }
        3 -> {
            drawRect(theme.base)
            var y = u
            while (y < h) {
                var x = u
                while (x < w) { drawCircle(Color(0xFFF2C9A8), px * 1.8f, Offset(x, y)); x += u }
                y += u
            }
        }
        4 -> { // carta aérea
            drawRect(theme.base)
            val band = w * .022f
            stripeBand(0f, band, w * .07f, Color(0xFFF5A3B7), Color(0xFFA7CDF5))
            stripeBand(h - band, band, w * .07f, Color(0xFFF5A3B7), Color(0xFFA7CDF5))
            val sw = w * .17f; val sh = sw * 1.2f
            val sx = w - sw - w * .08f; val sy = h * .05f
            drawRect(Color(0xFFFFE3EC), Offset(sx, sy), Size(sw, sh))
            drawRect(
                Color(0xFFF08DB0), Offset(sx, sy), Size(sw, sh),
                style = Stroke(px * 1.6f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(px * 5, px * 3))),
            )
            drawPath(heartPath(sx + sw * .22f, sy + sh * .28f, sw * .56f, sw * .56f), Color(0xFFF08DB0))
            drawCircle(Color(0xFFA7A0C0).copy(alpha = .6f), sw * .42f, Offset(sx - sw * .45f, sy + sh * .55f), style = Stroke(px * 1.5f))
            for (i in 0 until 3) {
                val yy = sy + sh * (.3f + i * .18f)
                drawLine(Color(0xFFA7A0C0).copy(alpha = .6f), Offset(sx - sw * 1.15f, yy), Offset(sx - sw * .2f, yy), px * 1.5f)
            }
        }
        5 -> { // carta de amor
            drawRect(theme.base)
            val flap = Path().apply { moveTo(0f, 0f); lineTo(w, 0f); lineTo(w / 2, h * .13f); close() }
            drawPath(flap, Color(0xFFFFD0DF))
            drawPath(flap, Color(0xFFF08DB0), style = Stroke(px * 2f))
            drawCircle(Color(0xFFE5688F), w * .06f, Offset(w / 2, h * .13f))
            drawPath(heartPath(w / 2 - w * .03f, h * .13f - w * .03f, w * .06f, w * .06f), Color.White)
            var x = w * .08f
            while (x < w) {
                drawPath(heartPath(x, h - w * .06f, w * .035f, w * .035f), Color(0xFFFFB5CC))
                x += w * .09f
            }
        }
        6 -> { // pergaminho
            drawRect(theme.base)
            drawRect(
                Brush.radialGradient(
                    listOf(Color.Transparent, Color(0x66B8893F)),
                    center = Offset(w / 2, h / 2), radius = maxOf(w, h) * .75f,
                ),
            )
            val c = Offset(w * .84f, h * .91f)
            drawCircle(Color(0xFFC9566E), w * .075f, c)
            drawCircle(Color(0xFFA53F57), w * .075f, c, style = Stroke(px * 2f))
            drawCircle(Color(0xFFA53F57), w * .045f, c, style = Stroke(px * 1.5f))
            drawPath(starPath(c.x, c.y, w * .03f), Color(0xFFE88BA0))
        }
        7 -> { // memo amarelo
            drawRect(theme.base)
            drawRect(
                Brush.verticalGradient(listOf(Color.Transparent, Color(0x33C9A700)), startY = h * .7f, endY = h),
            )
            val f = w * .13f
            val fold = Path().apply { moveTo(w - f, h); lineTo(w, h - f); lineTo(w - f, h - f); close() }
            drawPath(fold, Color(0xFFE8CF4A))
            rotate(-3f, Offset(w / 2, h * .02f)) {
                drawRect(Color(0xCCF7B6CB), Offset(w * .34f, -h * .01f), Size(w * .32f, h * .05f))
                var x = w * .34f
                while (x < w * .66f) {
                    drawLine(Color.White.copy(alpha = .5f), Offset(x, -h * .01f), Offset(x + h * .03f, h * .04f), px * 2f)
                    x += w * .05f
                }
            }
        }
        8 -> { // memo com espiral
            drawRect(theme.base)
            var y = u * 1.5f
            while (y < h) { drawLine(Color(0xFFF5B5C8), Offset(w * .13f, y), Offset(w, y), px); y += u }
            val step = u * .9f
            var yy = step * .6f
            while (yy < h) {
                drawCircle(Color.White, w * .018f, Offset(w * .065f, yy))
                drawCircle(Color(0xFFB9B3C9), w * .018f, Offset(w * .065f, yy), style = Stroke(px))
                drawLine(Color(0xFF9D96B5), Offset(w * .012f, yy), Offset(w * .09f, yy), px * 3f, StrokeCap.Round)
                yy += step
            }
        }
        9 -> { // memo com fita washi
            drawRect(theme.base)
            var gy = u
            while (gy < h) {
                var gx = u
                while (gx < w) { drawCircle(Color.White.copy(alpha = .55f), px * 3f, Offset(gx, gy)); gx += u * 1.5f }
                gy += u * 1.5f
            }
            fun tape(color: Color, pivot: Offset, topLeft: Offset) {
                rotate(-35f, pivot) {
                    drawRect(color, topLeft, Size(w * .38f, h * .045f))
                    var x = topLeft.x
                    while (x < topLeft.x + w * .38f) {
                        drawLine(Color.White.copy(alpha = .45f), Offset(x, topLeft.y), Offset(x + h * .02f, topLeft.y + h * .045f), px * 2f)
                        x += w * .045f
                    }
                }
            }
            tape(Color(0xCCA8E6CF), Offset(w * .06f, h * .03f), Offset(-w * .12f, h * .01f))
            tape(Color(0xCCFFC8DD), Offset(w * .94f, h * .97f), Offset(w * .74f, h * .94f))
        }
        10 -> { // jardim
            drawRect(theme.base)
            val r = w * .09f
            val petals = listOf(Color(0xFFFFB5D0), Color(0xFFC9B6FF), Color(0xFFFFD6A5))
            val corners = listOf(
                Offset(w * .1f, h * .06f) to 1f, Offset(w * .9f, h * .06f) to -1f,
                Offset(w * .1f, h * .94f) to 1f, Offset(w * .9f, h * .94f) to -1f,
            )
            corners.forEachIndexed { i, (o, dir) ->
                leafAt(o.x + dir * r * 1.7f, o.y, r, if (dir > 0) 20f else -20f)
                leafAt(o.x, o.y + (if (o.y < h / 2) r * 1.7f else -r * 1.7f), r, 80f)
                flowerAt(o.x, o.y, r, petals[i % 3])
                flowerAt(o.x + dir * r * 2.2f, o.y + (if (o.y < h / 2) r * .6f else -r * .6f), r * .6f, petals[(i + 1) % 3])
            }
        }
        11 -> { // céu de algodão
            drawRect(Brush.verticalGradient(listOf(Color(0xFFBEE3FF), Color(0xFFFFE9F3))))
            val c = Color.White.copy(alpha = .9f)
            cloudAt(w * .22f, h * .12f, w * .09f, c)
            cloudAt(w * .78f, h * .45f, w * .11f, c)
            cloudAt(w * .3f, h * .86f, w * .1f, c)
        }
        12 -> { // noite estrelada
            drawRect(Brush.verticalGradient(listOf(Color(0xFF5E5C9C), Color(0xFFB7A6E8))))
            val r = Random(3)
            repeat(if (preview) 14 else 46) {
                drawCircle(Color.White.copy(alpha = .4f + r.nextFloat() * .5f), px * (1f + r.nextFloat() * 1.8f), Offset(r.nextFloat() * w, r.nextFloat() * h))
            }
            repeat(4) { drawPath(starPath(r.nextFloat() * w, r.nextFloat() * h * .8f, w * .025f), Color(0xFFFFF1A8)) }
            val a = Path().apply { addOval(Rect(Offset(w * .72f, h * .04f), Size(w * .2f, w * .2f))) }
            val b = Path().apply { addOval(Rect(Offset(w * .78f, h * .02f), Size(w * .2f, w * .2f))) }
            drawPath(Path.combine(PathOperation.Difference, a, b), Color(0xFFFFF1A8))
        }
        13 -> { // kraft
            drawRect(theme.base)
            val r = Random(5)
            repeat(if (preview) 40 else 160) {
                drawCircle(Color(0xFFA98B63).copy(alpha = .25f), px * (.8f + r.nextFloat() * 1.4f), Offset(r.nextFloat() * w, r.nextFloat() * h))
            }
            drawRect(
                Color(0xFFFFF4E0), Offset(w * .04f, h * .025f), Size(w * .92f, h * .95f),
                style = Stroke(px * 1.8f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(px * 8, px * 5))),
            )
        }
        14 -> { // aquarela
            drawRect(theme.base)
            fun blob(cx: Float, cy: Float, rad: Float, c: Color) =
                drawCircle(Brush.radialGradient(listOf(c, Color.Transparent), Offset(cx, cy), rad), rad, Offset(cx, cy))
            blob(w * .2f, h * .15f, w * .6f, Color(0x88FFB5D0))
            blob(w * .85f, h * .4f, w * .55f, Color(0x88B5DEFF))
            blob(w * .3f, h * .75f, w * .6f, Color(0x88C9B6FF))
            blob(w * .8f, h * .95f, w * .5f, Color(0x88A8E6CF))
        }
        else -> if (!drawMorePage(id, preview)) drawRect(theme.base)
    }
}
