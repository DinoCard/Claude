package com.diario.pastel.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val LightText = Color(0xFFEAF1FF)

internal val MorePageThemes: List<PageTheme> = listOf(
    // Paisagens
    PageTheme(15, "Alpes", "Paisagens", Color(0xFFEAF3FB), Ink, PageInsets(24, 28, 24, 130)),
    PageTheme(16, "Praia", "Paisagens", Color(0xFFE6F5FB), Ink, PageInsets(24, 28, 24, 110)),
    PageTheme(17, "Entardecer", "Paisagens", Color(0xFFF2B8C6), Color(0xFF4A3A5E), PageInsets(24, 28, 24, 150)),
    PageTheme(18, "Campo de flores", "Paisagens", Color(0xFFF6FBEF), Ink, PageInsets(24, 28, 24, 110)),
    PageTheme(19, "Moinho", "Paisagens", Color(0xFF1A2A55), LightText, PageInsets(24, 28, 24, 130)),
    PageTheme(20, "Pinheiral", "Paisagens", Color(0xFFD2E1E4), Ink, PageInsets(24, 28, 24, 150)),
    // Noite
    PageTheme(21, "Planeta", "Noite", Color(0xFF241A12), Color(0xFFFFEFD2), PageInsets(24, 28, 24, 24)),
    PageTheme(22, "Aurora", "Noite", Color(0xFF10303A), Color(0xFFE6F7F3), PageInsets(24, 28, 24, 90)),
    PageTheme(23, "Constelações", "Noite", Color(0xFF302B66), Color(0xFFF1ECFF), PageInsets(24, 28, 24, 90)),
    PageTheme(24, "Lua e nuvens", "Noite", Color(0xFF1F356C), LightText, PageInsets(24, 120, 24, 60)),
    PageTheme(25, "Vinil", "Noite", Color(0xFF45256B), Color(0xFFF6E9FF), PageInsets(24, 28, 24, 150)),
    // Fofos
    PageTheme(26, "Corações no céu", "Fofos", Color(0xFFF3DDF5), Color(0xFF5A3A5E), PageInsets(24, 28, 24, 90)),
    PageTheme(27, "Brilhos", "Fofos", Color(0xFFE8DDFB), Ink, PageInsets(24, 24, 24, 24)),
    PageTheme(28, "Arco-íris", "Fofos", Color(0xFFEAF5FF), Ink, PageInsets(24, 130, 24, 24)),
    PageTheme(29, "Bolinhas", "Fofos", Color(0xFFFFF8EC), Ink, PageInsets(24, 24, 24, 24)),
    PageTheme(30, "Vichy azul", "Fofos", Color(0xFFF4F8FD), Ink, PageInsets(28, 28, 28, 28)),
    PageTheme(31, "Gato espiando", "Fofos", Color(0xFFF3F7FB), Ink, PageInsets(24, 28, 24, 100)),
    // Estações
    PageTheme(32, "Outono", "Estações", Color(0xFFFFF4E0), Color(0xFF5A3A24), PageInsets(40, 44, 40, 44)),
    PageTheme(33, "Inverno", "Estações", Color(0xFFE8F1F9), Color(0xFF2E4A6B), PageInsets(24, 28, 24, 100)),
    PageTheme(34, "Primavera", "Estações", Color(0xFFF4FBF2), Ink, PageInsets(24, 90, 24, 40)),
    PageTheme(35, "Verão", "Estações", Color(0xFFFFEFC2), Color(0xFF5A4630), PageInsets(24, 110, 24, 110)),
    PageTheme(36, "Natal", "Estações", Color(0xFF1B4536), Color(0xFFFFF6E5), PageInsets(28, 80, 28, 40)),
    // extras para as outras categorias
    PageTheme(37, "Pergaminho ornado", "Cartas", Color(0xFFEFDDB6), Color(0xFF4F3B24), PageInsets(44, 52, 44, 52)),
    PageTheme(38, "Postal", "Cartas", Color(0xFFF8F2E4), Color(0xFF4F4636), PageInsets(28, 110, 28, 36)),
    PageTheme(39, "Bloco de notas", "Memos", Color(0xFFFDFDFB), Ink, PageInsets(56, 16, 20, 16)),
    PageTheme(40, "Eucalipto", "Decorativos", Color(0xFFF2F9F4), Ink, PageInsets(40, 70, 40, 70)),
)

private fun DrawScope.vgrad(a: Color, b: Color, c: Color? = null) =
    drawRect(Brush.verticalGradient(listOfNotNull(a, b, c)))

private fun DrawScope.dots(n: Int, seed: Int, maxY: Float, color: Color, px: Float) {
    val r = Random(seed)
    repeat(n) {
        drawCircle(color.copy(alpha = .35f + r.nextFloat() * .6f), px * (.8f + r.nextFloat() * 1.8f), Offset(r.nextFloat() * size.width, r.nextFloat() * maxY))
    }
}

private fun DrawScope.ridge(baseY: Float, amp: Float, color: Color, seed: Int, steps: Int = 9) {
    val r = Random(seed)
    val p = Path().apply {
        moveTo(0f, size.height); lineTo(0f, baseY)
        for (i in 1..steps) lineTo(size.width * i / steps, baseY - amp * (.25f + r.nextFloat() * .75f))
        lineTo(size.width, size.height); close()
    }
    drawPath(p, color)
}

private fun DrawScope.hill(baseY: Float, amp: Float, color: Color) {
    val w = size.width
    val p = Path().apply {
        moveTo(0f, size.height); lineTo(0f, baseY)
        cubicTo(w * .25f, baseY - amp, w * .5f, baseY + amp * .6f, w * .75f, baseY - amp * .3f)
        quadraticBezierTo(w * .9f, baseY - amp * .7f, w, baseY - amp * .2f)
        lineTo(w, size.height); close()
    }
    drawPath(p, color)
}

private fun DrawScope.blossom(cx: Float, cy: Float, r: Float, petal: Color) {
    for (i in 0 until 5) {
        val a = i * 2 * PI / 5 - PI / 2
        drawCircle(petal, r * .52f, Offset(cx + (cos(a) * r * .55f).toFloat(), cy + (sin(a) * r * .55f).toFloat()))
    }
    drawCircle(Color(0xFFFFE27A), r * .22f, Offset(cx, cy))
}

private fun DrawScope.sprig(x0: Float, y0: Float, x1: Float, y1: Float, n: Int, leaf: Float, colors: List<Color>) {
    drawLine(Color(0xFF7FA595), Offset(x0, y0), Offset(x1, y1), leaf * .12f, StrokeCap.Round)
    val ang = (kotlin.math.atan2((y1 - y0).toDouble(), (x1 - x0).toDouble()) * 180 / PI).toFloat()
    for (i in 1..n) {
        val t = i.toFloat() / (n + 1)
        val px = x0 + (x1 - x0) * t; val py = y0 + (y1 - y0) * t
        val sz = leaf * (1.1f - t * .5f)
        for (side in listOf(-1f, 1f)) {
            val a = ang + side * 55f
            rotate(a, Offset(px, py)) {
                drawOval(colors[(i + (if (side > 0) 1 else 0)) % colors.size], Offset(px, py - sz * .45f), Size(sz * 1.8f, sz * .9f))
            }
        }
    }
}

/** @return true se o id pertence a uma página deste arquivo */
internal fun DrawScope.drawMorePage(id: Int, preview: Boolean): Boolean {
    val w = size.width
    val h = size.height
    val u = if (preview) h / 9f else 28.dp.toPx()
    val px = if (preview) 1f else 1.dp.toPx()
    val r = Random(id)

    when (id) {
        15 -> { // Alpes
            vgrad(Color(0xFFCBE2F5), Color(0xFFF2F8FD))
            drawCircle(Color(0xFFFFF6DC), w * .07f, Offset(w * .82f, h * .08f))
            val by = h * .93f
            peak(w * .14f, h * .74f, w * .32f, by, Color(0xFFA9C0D8), Color(0xFF93AAC6), Color(0xFFEAF2FA))
            peak(w * .86f, h * .72f, w * .34f, by, Color(0xFFA9C0D8), Color(0xFF93AAC6), Color(0xFFEAF2FA))
            peak(w * .5f, h * .66f, w * .4f, by, Color(0xFF7E9BBA), Color(0xFF677F9F), Color.White)
            peak(w * .28f, h * .78f, w * .26f, by, Color(0xFF8FA9C6), Color(0xFF7690AF), Color(0xFFF2F7FC))
            hill(h * .91f, h * .03f, Color(0xFF8EC4A6))
            for (f in listOf(.08f, .15f, .88f, .94f)) fir(w * f, h * .965f, w * .03f, Color(0xFF4E8C77))
        }
        16 -> { // Praia
            vgrad(Color(0xFFBFE4F7), Color(0xFFEAF7FC))
            drawCircle(Color(0xFFFFF0B8).copy(alpha = .6f), w * .14f, Offset(w * .8f, h * .09f))
            drawCircle(Color(0xFFFFD866), w * .075f, Offset(w * .8f, h * .09f))
            drawRect(Color(0xFF86C9E8), Offset(0f, h * .83f), Size(w, h * .08f))
            for (i in 0 until 3) {
                val y = h * (.845f + i * .022f)
                val wave = Path().apply {
                    moveTo(0f, y)
                    var x = 0f
                    while (x < w) { quadraticBezierTo(x + w * .04f, y - h * .008f, x + w * .08f, y); x += w * .08f }
                }
                drawPath(wave, Color.White.copy(alpha = .7f), style = Stroke(px * 1.6f))
            }
            drawRect(Brush.verticalGradient(listOf(Color(0xFFF6E6BD), Color(0xFFEBD3A0)), startY = h * .91f, endY = h), Offset(0f, h * .91f), Size(w, h * .09f))
            for ((x, y) in listOf(.25f to .06f, .4f to .1f)) {
                val p = Path().apply { moveTo(w * x, h * y); quadraticBezierTo(w * (x + .02f), h * (y - .015f), w * (x + .04f), h * y); quadraticBezierTo(w * (x + .06f), h * (y - .015f), w * (x + .08f), h * y) }
                drawPath(p, Color(0xFF6B7A8C), style = Stroke(px * 1.6f, cap = StrokeCap.Round))
            }
            drawPath(starPath(w * .2f, h * .965f, w * .035f), Color(0xFFF59E8B))
        }
        17 -> { // Entardecer
            vgrad(Color(0xFFF7CDB5), Color(0xFFF2B3C4), Color(0xFFB9B5E3))
            drawCircle(Color(0xFFFFE6C0), w * .1f, Offset(w * .5f, h * .8f))
            ridge(h * .82f, h * .1f, Color(0xFF8C86BD), 2)
            ridge(h * .87f, h * .09f, Color(0xFF6A669F), 5)
            drawRect(Brush.verticalGradient(listOf(Color(0xFF9A96CE), Color(0xFF6E6AA3)), startY = h * .88f, endY = h), Offset(0f, h * .88f), Size(w, h * .12f))
            drawRect(Color(0xFFFFE6C0).copy(alpha = .35f), Offset(w * .42f, h * .88f), Size(w * .16f, h * .12f))
            for (i in 0 until 4) drawLine(Color.White.copy(alpha = .35f), Offset(w * (.15f + i * .2f), h * (.93f + (i % 2) * .03f)), Offset(w * (.27f + i * .2f), h * (.93f + (i % 2) * .03f)), px * 1.5f)
        }
        18 -> { // Campo de flores
            drawRect(Color(0xFFF6FBEF))
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xFFD9F0D0)), startY = h * .8f, endY = h))
            val petals = listOf(Color(0xFFFFB5D0), Color(0xFFC9B6FF), Color(0xFFFFD6A5), Color(0xFFFFF29A), Color(0xFFFF9E9E))
            var x = w * .04f
            var i = 0
            while (x < w) {
                val top = h * (.9f - (i % 3) * .035f)
                drawLine(Color(0xFF7CC49A), Offset(x, h), Offset(x, top), px * 2.4f, StrokeCap.Round)
                flowerAt(x, top, w * .045f, petals[i % petals.size])
                x += w * .095f; i++
            }
        }
        19 -> { // Moinho noturno
            vgrad(Color(0xFF101B3D), Color(0xFF2A4378))
            dots(if (preview) 14 else 50, 8, h * .7f, Color.White, px)
            drawCircle(Color(0xFFFFF3D1), w * .07f, Offset(w * .2f, h * .1f))
            drawCircle(Color(0xFF16254F), w * .06f, Offset(w * .225f, h * .09f))
            hill(h * .88f, h * .05f, Color(0xFF0E1836))
            hill(h * .94f, -h * .03f, Color(0xFF0A1229))
            val cx = w * .72f; val by = h * .9f; val s = w * .08f
            drawPath(Path().apply { moveTo(cx - s * .6f, by); lineTo(cx + s * .6f, by); lineTo(cx + s * .35f, by - s * 2.2f); lineTo(cx - s * .35f, by - s * 2.2f); close() }, Color(0xFF070D1E))
            drawRect(Color(0xFFFFD866), Offset(cx - s * .1f, by - s * 1.2f), Size(s * .2f, s * .3f))
            val hub = Offset(cx, by - s * 2.2f)
            for (a in listOf(20f, 110f, 200f, 290f)) rotate(a, hub) { drawRect(Color(0xFF070D1E), Offset(hub.x - s * .07f, hub.y - s * 1.9f), Size(s * .14f, s * 1.9f)) }
            drawCircle(Color(0xFF070D1E), s * .14f, hub)
        }
        20 -> { // Pinheiral
            vgrad(Color(0xFFDCE8EE), Color(0xFFBFD5D8))
            val layers = listOf(Triple(.86f, Color(0xFFA9C5C3), .028f), Triple(.91f, Color(0xFF7FA8A3), .036f), Triple(.97f, Color(0xFF4F8478), .046f))
            layers.forEachIndexed { li, (by, c, s) ->
                var x = -w * .02f + (li * w * .03f)
                while (x < w * 1.02f) { fir(x, h * by, w * s, c); x += w * (s * 2.1f) }
                if (li < 2) drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.White.copy(alpha = .45f)), startY = h * (by - .08f), endY = h * (by + .02f)), Offset(0f, h * (by - .08f)), Size(w, h * .1f))
            }
        }
        21 -> { // Planeta
            vgrad(Color(0xFF1A1410), Color(0xFF2E1F12))
            dots(if (preview) 16 else 60, 21, h, Color(0xFFFFE9B8), px)
            val c = Offset(w * .72f, h * .84f); val pr = w * .2f
            rotate(-22f, c) {
                drawOval(Color(0xFFE9B96A).copy(alpha = .55f), Offset(c.x - pr * 1.7f, c.y - pr * .35f), Size(pr * 3.4f, pr * .7f), style = Stroke(pr * .1f))
                drawCircle(Brush.radialGradient(listOf(Color(0xFFF6D48A), Color(0xFFC98A3A)), Offset(c.x - pr * .3f, c.y - pr * .3f), pr * 1.3f), pr, c)
                val front = Path().apply { addArc(Rect(c.x - pr * 1.7f, c.y - pr * .35f, c.x + pr * 1.7f, c.y + pr * .35f), 0f, 180f) }
                drawPath(front, Color(0xFFFFE3A6), style = Stroke(pr * .1f))
            }
        }
        22 -> { // Aurora
            vgrad(Color(0xFF0B1E2D), Color(0xFF12353F))
            dots(if (preview) 12 else 44, 22, h * .6f, Color.White, px)
            val colors = listOf(Color(0xFF6FE3B0), Color(0xFF8E9BFF), Color(0xFF5ED3E0))
            colors.forEachIndexed { i, c ->
                val y = h * (.22f + i * .06f)
                val p = Path().apply {
                    moveTo(-w * .1f, y + h * .08f)
                    cubicTo(w * .25f, y - h * .12f, w * .5f, y + h * .16f, w * 1.1f, y - h * .05f)
                }
                drawPath(p, c.copy(alpha = .18f), style = Stroke(h * .06f, cap = StrokeCap.Round))
                drawPath(p, c.copy(alpha = .35f), style = Stroke(h * .02f, cap = StrokeCap.Round))
            }
            ridge(h * .93f, h * .05f, Color(0xFF08141C), 4)
            for (f in listOf(.1f, .2f, .78f, .9f)) fir(w * f, h * .99f, w * .035f, Color(0xFF08141C))
        }
        23 -> { // Constelações
            vgrad(Color(0xFF1B1D4B), Color(0xFF4A3F7E))
            dots(if (preview) 12 else 40, 23, h * .8f, Color.White, px)
            val pts = listOf(.2f to .12f, .38f to .2f, .5f to .12f, .66f to .26f, .8f to .18f, .3f to .4f, .55f to .44f, .75f to .5f)
            val links = listOf(0 to 1, 1 to 2, 2 to 3, 3 to 4, 1 to 5, 5 to 6, 6 to 7, 3 to 6)
            for ((a, b) in links) drawLine(Color.White.copy(alpha = .45f), Offset(w * pts[a].first, h * pts[a].second), Offset(w * pts[b].first, h * pts[b].second), px * 1.2f)
            for ((x, y) in pts) { drawCircle(Color(0xFFFFF1A8).copy(alpha = .35f), px * 7f, Offset(w * x, h * y)); drawCircle(Color(0xFFFFF1A8), px * 3f, Offset(w * x, h * y)) }
            ridge(h * .95f, h * .04f, Color(0xFF12122E), 6)
            for (f in listOf(.06f, .14f, .86f, .94f)) fir(w * f, h * .99f, w * .03f, Color(0xFF12122E))
        }
        24 -> { // Lua e nuvens
            vgrad(Color(0xFF0F1B3F), Color(0xFF2D4A86))
            dots(if (preview) 10 else 36, 24, h * .6f, Color.White, px)
            drawCircle(Color(0xFFFFF3D1).copy(alpha = .25f), w * .3f, Offset(w * .72f, h * .12f))
            drawCircle(Color(0xFFFFF3D1), w * .2f, Offset(w * .72f, h * .12f))
            drawCircle(Color(0xFFE8D9AC), w * .035f, Offset(w * .66f, h * .1f)); drawCircle(Color(0xFFE8D9AC), w * .025f, Offset(w * .78f, h * .15f))
            cloudAt(w * .25f, h * .93f, w * .14f, Color(0xFF5C7DB8).copy(alpha = .7f))
            cloudAt(w * .75f, h * .97f, w * .16f, Color(0xFF86A2D3).copy(alpha = .7f))
            cloudAt(w * .15f, h * .3f, w * .07f, Color(0xFF86A2D3).copy(alpha = .35f))
        }
        25 -> { // Vinil
            vgrad(Color(0xFF2B1747), Color(0xFF6A3A8C))
            dots(if (preview) 10 else 30, 25, h * .6f, Color(0xFFFFD6F2), px)
            val c = Offset(w * .5f, h * .9f); val dr = w * .26f
            drawCircle(Color(0xFF14091F), dr, c)
            for (k in 1..4) drawCircle(Color.White.copy(alpha = .08f), dr * (.5f + k * .1f), c, style = Stroke(px))
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFF9ECF), Color(0xFF8E7BFF)), c, dr * .4f), dr * .4f, c)
            drawCircle(Color(0xFF14091F), dr * .06f, c)
            cloudAt(w * .22f, h * .96f, w * .15f, Color(0xFFFF9ECF).copy(alpha = .85f))
            cloudAt(w * .8f, h * .97f, w * .17f, Color(0xFFFFB8DD).copy(alpha = .85f))
            for ((x, y) in listOf(.14f to .78f, .86f to .74f, .3f to .66f)) {
                drawCircle(Color(0xFFFFD6F2), w * .016f, Offset(w * x, h * y))
                drawLine(Color(0xFFFFD6F2), Offset(w * x + w * .015f, h * y), Offset(w * x + w * .015f, h * y - w * .06f), px * 1.8f)
            }
        }
        26 -> { // Corações no céu
            vgrad(Color(0xFFE5D8FF), Color(0xFFFFD9EA))
            cloudAt(w * .2f, h * .9f, w * .12f, Color.White.copy(alpha = .8f)); cloudAt(w * .8f, h * .95f, w * .14f, Color.White.copy(alpha = .8f))
            for ((x, y, s) in listOf(Triple(.82f, .08f, .1f), Triple(.14f, .14f, .07f), Triple(.9f, .3f, .05f), Triple(.08f, .5f, .06f), Triple(.88f, .62f, .08f), Triple(.2f, .8f, .06f), Triple(.7f, .84f, .05f)))
                drawPath(heartPath(w * x, h * y, w * s, w * s), Color(0xFFFF9EC3).copy(alpha = .75f))
            drawRect(Color.White, Offset(w * .58f, h * .88f), Size(w * .3f, h * .08f))
            drawPath(Path().apply { moveTo(w * .58f, h * .88f); lineTo(w * .88f, h * .88f); lineTo(w * .73f, h * .93f); close() }, Color(0xFFFFD0DF))
            drawPath(heartPath(w * .7f, h * .895f, w * .06f, w * .06f), Color(0xFFE5688F))
        }
        27 -> { // Brilhos
            drawRect(Brush.linearGradient(listOf(Color(0xFFFFD9F0), Color(0xFFE6DBFF), Color(0xFFD4EBFF)), Offset.Zero, Offset(w, h)))
            repeat(if (preview) 5 else 12) {
                drawPath(starPath(r.nextFloat() * w, r.nextFloat() * h, w * (.03f + r.nextFloat() * .05f)), Color.White.copy(alpha = .8f), style = Stroke(px * 1.6f))
            }
            repeat(if (preview) 8 else 24) {
                val x = r.nextFloat() * w; val y = r.nextFloat() * h; val s = w * (.01f + r.nextFloat() * .018f)
                drawPath(Path().apply { moveTo(x, y - s * 2); lineTo(x + s * .5f, y - s * .5f); lineTo(x + s * 2, y); lineTo(x + s * .5f, y + s * .5f); lineTo(x, y + s * 2); lineTo(x - s * .5f, y + s * .5f); lineTo(x - s * 2, y); lineTo(x - s * .5f, y - s * .5f); close() }, Color.White.copy(alpha = .9f))
            }
        }
        28 -> { // Arco-íris
            drawRect(Color(0xFFEAF5FF))
            val cols = listOf(Color(0xFFFF9E9E), Color(0xFFFFC98F), Color(0xFFFFF09A), Color(0xFFA8E6B5), Color(0xFF9CCBF5), Color(0xFFC3AEF5))
            val c = Offset(w * .5f, h * .17f)
            cols.forEachIndexed { i, col ->
                val rad = w * (.42f - i * .045f)
                drawArc(col, 180f, 180f, false, Offset(c.x - rad, c.y - rad), Size(rad * 2, rad * 2), style = Stroke(w * .045f))
            }
            cloudAt(w * .12f, h * .18f, w * .07f, Color.White); cloudAt(w * .88f, h * .18f, w * .07f, Color.White)
            cloudAt(w * .85f, h * .92f, w * .08f, Color.White.copy(alpha = .9f))
        }
        29 -> { // Bolinhas
            drawRect(Color(0xFFFFF8EC))
            val cols = listOf(Color(0xFFFFC4D6), Color(0xFFBFD9FF), Color(0xFFFFE2A6), Color(0xFFC7EBD3), Color(0xFFD9C8FF))
            var y = u * .6f; var row = 0
            while (y < h + u) {
                var x = (if (row % 2 == 0) u * .6f else u * 1.4f); var i = row
                while (x < w + u) { drawCircle(cols[i % cols.size].copy(alpha = .75f), u * .17f, Offset(x, y)); x += u * 1.6f; i++ }
                y += u * .8f; row++
            }
        }
        30 -> { // Vichy azul
            drawRect(Color(0xFFF4F8FD))
            val band = u * .8f
            var x = 0f
            while (x < w) { drawRect(Color(0xFF8DB4DD).copy(alpha = .22f), Offset(x, 0f), Size(band, h)); x += band * 2 }
            var y = 0f
            while (y < h) { drawRect(Color(0xFF8DB4DD).copy(alpha = .22f), Offset(0f, y), Size(w, band)); y += band * 2 }
            drawRect(Color.White.copy(alpha = .8f), Offset(w * .06f, h * .035f), Size(w * .88f, h * .93f))
            drawRect(Color(0xFF8DB4DD), Offset(w * .06f, h * .035f), Size(w * .88f, h * .93f), style = Stroke(px * 1.4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(px * 6, px * 4))))
        }
        31 -> { // Gato espiando
            drawRect(Color(0xFFF3F7FB))
            val c = Offset(w * .5f, h * 1.0f); val cr = w * .2f
            val fur = Color(0xFFB8C4D4)
            drawPath(Path().apply { moveTo(c.x - cr * .95f, c.y - cr * .4f); lineTo(c.x - cr * .7f, c.y - cr * 1.5f); lineTo(c.x - cr * .15f, c.y - cr * .95f); close() }, fur)
            drawPath(Path().apply { moveTo(c.x + cr * .95f, c.y - cr * .4f); lineTo(c.x + cr * .7f, c.y - cr * 1.5f); lineTo(c.x + cr * .15f, c.y - cr * .95f); close() }, fur)
            drawCircle(fur, cr, Offset(c.x, c.y - cr * .2f))
            drawCircle(Color.White, cr * .15f, Offset(c.x - cr * .4f, c.y - cr * .4f)); drawCircle(Color.White, cr * .15f, Offset(c.x + cr * .4f, c.y - cr * .4f))
            drawCircle(Color(0xFF3E4A5E), cr * .08f, Offset(c.x - cr * .4f, c.y - cr * .4f)); drawCircle(Color(0xFF3E4A5E), cr * .08f, Offset(c.x + cr * .4f, c.y - cr * .4f))
            drawCircle(Color(0xFFF59EB4), cr * .07f, Offset(c.x, c.y - cr * .2f))
            for (s in listOf(-1f, 1f)) { drawLine(Color(0xFF8C9AB0), Offset(c.x + s * cr * .2f, c.y - cr * .16f), Offset(c.x + s * cr * .85f, c.y - cr * .26f), px * 1.2f); drawLine(Color(0xFF8C9AB0), Offset(c.x + s * cr * .2f, c.y - cr * .1f), Offset(c.x + s * cr * .85f, c.y - cr * .05f), px * 1.2f) }
            drawOval(fur, Offset(c.x - cr * .95f, h - cr * .28f), Size(cr * .5f, cr * .3f)); drawOval(fur, Offset(c.x + cr * .45f, h - cr * .28f), Size(cr * .5f, cr * .3f))
        }
        32 -> { // Outono
            drawRect(Color(0xFFFFF4E0))
            val cols = listOf(Color(0xFFE8833A), Color(0xFFC9572B), Color(0xFFF2B134), Color(0xFFA8452A))
            fun leaf(x: Float, y: Float, s: Float, deg: Float, c: Color) {
                rotate(deg, Offset(x, y)) {
                    drawPath(starPath(x, y, s, s * .62f, 5), c)
                    drawLine(Color(0xFF7A4A2A), Offset(x, y), Offset(x, y + s * 1.25f), px * 1.6f, StrokeCap.Round)
                }
            }
            for (i in 0 until 7) { leaf(w * (.04f + (i % 2) * .05f), h * (.04f + i * .15f), w * .06f, 15f + i * 40f, cols[i % 4]); leaf(w * (.96f - (i % 2) * .05f), h * (.1f + i * .14f), w * .055f, 200f - i * 35f, cols[(i + 2) % 4]) }
            for (i in 0 until 6) { leaf(w * (.1f + i * .16f), h * .985f, w * .05f, 100f + i * 50f, cols[(i + 1) % 4]); leaf(w * (.16f + i * .16f), h * .012f, w * .05f, i * 60f, cols[i % 4]) }
        }
        33 -> { // Inverno
            vgrad(Color(0xFFDDEBF7), Color(0xFFF4F9FD))
            repeat(if (preview) 14 else 46) {
                val x = r.nextFloat() * w; val y = r.nextFloat() * h * .9f; val s = px * (1.6f + r.nextFloat() * 2.4f)
                drawCircle(Color.White, s, Offset(x, y))
            }
            repeat(if (preview) 3 else 7) {
                val x = r.nextFloat() * w; val y = r.nextFloat() * h * .8f; val s = w * (.015f + r.nextFloat() * .02f)
                for (k in 0 until 3) rotate(k * 60f, Offset(x, y)) { drawLine(Color(0xFF9DBEDF), Offset(x, y - s), Offset(x, y + s), px * 1.4f, StrokeCap.Round) }
            }
            hill(h * .92f, h * .025f, Color(0xFFFFFFFF))
            hill(h * .95f, -h * .02f, Color(0xFFD5E5F3))
            fir(w * .1f, h * .96f, w * .035f, Color(0xFF6F9A8E)); fir(w * .9f, h * .965f, w * .04f, Color(0xFF6F9A8E))
        }
        34 -> { // Primavera
            drawRect(Color(0xFFF4FBF2))
            val branch = Path().apply { moveTo(w * 1.05f, h * .02f); cubicTo(w * .8f, h * .05f, w * .6f, h * .1f, w * .45f, h * .07f) }
            drawPath(branch, Color(0xFF8A6A57), style = Stroke(px * 4f, cap = StrokeCap.Round))
            for ((x, y, s) in listOf(Triple(.9f, .035f, .045f), Triple(.78f, .06f, .05f), Triple(.66f, .085f, .04f), Triple(.55f, .1f, .05f), Triple(.47f, .07f, .04f), Triple(.84f, .11f, .035f)))
                blossom(w * x, h * y, w * s, Color(0xFFFFC2D6))
            for (i in 0 until 10) drawCircle(Color(0xFFFFC2D6).copy(alpha = .7f), px * 3f, Offset(r.nextFloat() * w, h * (.18f + r.nextFloat() * .78f)))
            hill(h * .97f, h * .02f, Color(0xFFCFEBC9))
        }
        35 -> { // Verão
            vgrad(Color(0xFFFFF1B8), Color(0xFFFFE0A3))
            val c = Offset(w * .82f, h * .07f)
            for (i in 0 until 12) {
                val a = i * PI / 6
                drawLine(Color(0xFFFFC857), Offset(c.x + (cos(a) * w * .09f).toFloat(), c.y + (sin(a) * w * .09f).toFloat()), Offset(c.x + (cos(a) * w * .14f).toFloat(), c.y + (sin(a) * w * .14f).toFloat()), px * 3f, StrokeCap.Round)
            }
            drawCircle(Color(0xFFFFD866), w * .075f, c)
            for (i in 0 until 3) {
                val y = h * (.93f + i * .022f)
                val wave = Path().apply { moveTo(0f, y); var x = 0f; while (x < w) { quadraticBezierTo(x + w * .05f, y - h * .012f, x + w * .1f, y); x += w * .1f } }
                drawPath(wave, listOf(Color(0xFF7FC4E6), Color(0xFF5BAAD6), Color(0xFF3F93C4))[i], style = Stroke(px * 3f))
            }
        }
        36 -> { // Natal
            vgrad(Color(0xFF1F4D3D), Color(0xFF14352A))
            val garland = Path().apply { moveTo(-w * .02f, h * .02f); quadraticBezierTo(w * .25f, h * .09f, w * .5f, h * .035f); quadraticBezierTo(w * .75f, h * -.02f, w * 1.02f, h * .05f) }
            drawPath(garland, Color(0xFF0C241B), style = Stroke(px * 2f))
            val cols = listOf(Color(0xFFFF6B6B), Color(0xFFFFD866), Color(0xFF7FB2E5), Color(0xFFFFFFFF))
            for (i in 0 until 9) {
                val t = (i + .5f) / 9f
                val x = w * t
                val y = h * (.035f + .045f * sin(t * PI * 2).toFloat().let { kotlin.math.abs(it) } * .6f)
                drawCircle(cols[i % 4].copy(alpha = .35f), px * 9f, Offset(x, y + px * 7f))
                drawCircle(cols[i % 4], px * 4.5f, Offset(x, y + px * 7f))
            }
            repeat(if (preview) 14 else 44) { drawCircle(Color.White.copy(alpha = .35f + r.nextFloat() * .5f), px * (1f + r.nextFloat() * 1.8f), Offset(r.nextFloat() * w, h * (.12f + r.nextFloat() * .88f))) }
            fir(w * .9f, h * .985f, w * .045f, Color(0xFF0F3A2C)); fir(w * .08f, h * .985f, w * .035f, Color(0xFF0F3A2C))
        }
        37 -> { // Pergaminho ornado
            drawRect(Color(0xFFEFDDB6))
            drawRect(Brush.radialGradient(listOf(Color.Transparent, Color(0x66B8893F)), Offset(w / 2, h / 2), maxOf(w, h) * .75f))
            val gold = Color(0xFFA57F43)
            drawRoundRect(gold, Offset(w * .05f, h * .03f), Size(w * .9f, h * .94f), androidx.compose.ui.geometry.CornerRadius(w * .03f), style = Stroke(px * 2f))
            drawRoundRect(gold, Offset(w * .075f, h * .045f), Size(w * .85f, h * .91f), androidx.compose.ui.geometry.CornerRadius(w * .02f), style = Stroke(px * 1f))
            for ((cx, cy, a) in listOf(Triple(.075f, .045f, 0f), Triple(.925f, .045f, 90f), Triple(.925f, .955f, 180f), Triple(.075f, .955f, 270f))) {
                rotate(a, Offset(w * cx, h * cy)) {
                    for (k in 1..3) drawArc(gold, 0f, 90f, false, Offset(w * cx, h * cy), Size(w * .06f * k, w * .06f * k), style = Stroke(px * 1.4f))
                    drawCircle(gold, px * 3f, Offset(w * cx + w * .02f, h * cy + w * .02f))
                }
            }
        }
        38 -> { // Postal
            drawRect(Color(0xFFF8F2E4))
            val band = w * .018f
            var x = 0f; var i = 0
            while (x < w) { drawRect(if (i % 2 == 0) Color(0xFFC77D6B) else Color(0xFF6F93B8), Offset(x, 0f), Size(w * .05f, band)); drawRect(if (i % 2 == 0) Color(0xFFC77D6B) else Color(0xFF6F93B8), Offset(x, h - band), Size(w * .05f, band)); x += w * .05f; i++ }
            val sw = w * .2f; val sh = sw * 1.2f; val sx = w - sw - w * .07f; val sy = h * .04f
            drawRect(Color(0xFFDCE8F4), Offset(sx, sy), Size(sw, sh))
            drawRect(Color(0xFF6F93B8), Offset(sx, sy), Size(sw, sh), style = Stroke(px * 1.6f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(px * 4, px * 3))))
            drawPath(Path().apply { moveTo(sx + sw * .1f, sy + sh * .8f); lineTo(sx + sw * .45f, sy + sh * .3f); lineTo(sx + sw * .9f, sy + sh * .8f); close() }, Color(0xFF8FA9C6))
            drawPath(Path().apply { moveTo(sx + sw * .38f, sy + sh * .42f); lineTo(sx + sw * .45f, sy + sh * .3f); lineTo(sx + sw * .52f, sy + sh * .42f); close() }, Color.White)
            drawCircle(Color(0xFF8C8CA0).copy(alpha = .6f), sw * .4f, Offset(sx - sw * .45f, sy + sh * .55f), style = Stroke(px * 1.4f))
            for (k in 0 until 3) drawLine(Color(0xFF8C8CA0).copy(alpha = .6f), Offset(sx - sw * 1.2f, sy + sh * (.3f + k * .17f)), Offset(sx - sw * .22f, sy + sh * (.3f + k * .17f)), px * 1.4f)
        }
        39 -> { // Bloco de notas
            drawRect(Color(0xFFFDFDFB))
            var y = u * 1.5f
            while (y < h) { drawLine(Color(0xFFCFE0F0), Offset(0f, y), Offset(w, y), px * 1.2f); y += u }
            drawLine(Color(0xFFF2A9A9), Offset(w * .15f, 0f), Offset(w * .15f, h), px * 1.5f)
            for (k in 0 until 3) { val cy = h * (.2f + k * .3f); drawCircle(Color(0xFFE3E9F0), w * .022f, Offset(w * .055f, cy)); drawCircle(Color(0xFFC3CEDB), w * .022f, Offset(w * .055f, cy), style = Stroke(px)) }
            drawCircle(Color(0xFF9B6B4A).copy(alpha = .25f), w * .1f, Offset(w * .82f, h * .88f), style = Stroke(px * 3f))
            drawArc(Color(0xFF9B6B4A).copy(alpha = .35f), 20f, 250f, false, Offset(w * .72f, h * .88f - w * .1f), Size(w * .2f, w * .2f), style = Stroke(px * 1.4f))
        }
        40 -> { // Eucalipto
            drawRect(Color(0xFFF2F9F4))
            val cols = listOf(Color(0xFFA8CDBA), Color(0xFFBFDCCB), Color(0xFF8FB5A3))
            sprig(w * .98f, h * .02f, w * .5f, h * .17f, 6, w * .055f, cols)
            sprig(w * .98f, h * .02f, w * .8f, h * .22f, 5, w * .05f, cols)
            sprig(w * .02f, h * .98f, w * .5f, h * .84f, 6, w * .055f, cols)
            sprig(w * .02f, h * .98f, w * .22f, h * .78f, 5, w * .05f, cols)
        }
        else -> return false
    }
    return true
}
