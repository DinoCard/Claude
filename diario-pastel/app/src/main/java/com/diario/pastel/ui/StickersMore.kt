package com.diario.pastel.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Todos os adesivos abaixo são desenhados num quadrado de 0..1 (o scale() ajusta ao tamanho real).

private val OL = Color(0xFF5E6E85)
private val W = Color.White
private val PinkC = Color(0xFFF58FAE)
private val RedC = Color(0xFFE5575E)
private val OrangeC = Color(0xFFF5A04B)
private val YellowC = Color(0xFFFFD866)
private val GreenC = Color(0xFF7CC49A)
private val DGreenC = Color(0xFF4E9A77)
private val BlueC = Color(0xFF7FB2E5)
private val LBlueC = Color(0xFFCFE3F6)
private val BrownC = Color(0xFFB98563)
private val CreamC = Color(0xFFFFEBD0)

private fun st(cat: String, id: String, name: String, block: DrawScope.() -> Unit) =
    Sticker(id, name, cat) { scale(size.width, size.height, Offset.Zero) { block() } }

private val LN = Stroke(.018f, cap = StrokeCap.Round, join = StrokeJoin.Round)

private fun DrawScope.circ(c: Color, x: Float, y: Float, r: Float, ol: Boolean = false) {
    drawCircle(c, r, Offset(x, y)); if (ol) drawCircle(OL, r, Offset(x, y), style = LN)
}

private fun DrawScope.oval(c: Color, x: Float, y: Float, rx: Float, ry: Float, ol: Boolean = false) {
    drawOval(c, Offset(x - rx, y - ry), Size(rx * 2, ry * 2)); if (ol) drawOval(OL, Offset(x - rx, y - ry), Size(rx * 2, ry * 2), style = LN)
}

private fun DrawScope.rr(c: Color, x: Float, y: Float, w: Float, h: Float, r: Float, ol: Boolean = false) {
    drawRoundRect(c, Offset(x, y), Size(w, h), CornerRadius(r)); if (ol) drawRoundRect(OL, Offset(x, y), Size(w, h), CornerRadius(r), style = LN)
}

private fun DrawScope.ln(c: Color, x1: Float, y1: Float, x2: Float, y2: Float, w: Float = .02f) =
    drawLine(c, Offset(x1, y1), Offset(x2, y2), w, StrokeCap.Round)

private fun DrawScope.poly(c: Color, vararg p: Float, ol: Boolean = true) {
    val path = Path()
    path.moveTo(p[0], p[1])
    var i = 2
    while (i < p.size) { path.lineTo(p[i], p[i + 1]); i += 2 }
    path.close()
    drawPath(path, c)
    if (ol) drawPath(path, OL, style = LN)
}

private fun DrawScope.heart(c: Color, x: Float, y: Float, w: Float) {
    val p = heartPath(x, y, w, w)
    drawPath(p, c); drawPath(p, OL, style = LN)
}

private fun DrawScope.arc(c: Color, x: Float, y: Float, w: Float, h: Float, start: Float, sweep: Float, sw: Float = .018f) =
    drawArc(c, start, sweep, false, Offset(x, y), Size(w, h), style = Stroke(sw, cap = StrokeCap.Round))

private fun DrawScope.cloud(c: Color, x: Float, y: Float, s: Float) {
    cloudAt(x, y, s * 1.07f, OL); cloudAt(x, y, s, c)
}

/** olhinhos + sorriso + bochechas, centrados em (x, y) com largura s */
private fun DrawScope.face(x: Float, y: Float, s: Float, cheeks: Boolean = true) {
    circ(OL, x - s * .3f, y, s * .06f); circ(OL, x + s * .3f, y, s * .06f)
    arc(OL, x - s * .12f, y - s * .05f, s * .24f, s * .2f, 20f, 140f, s * .045f)
    if (cheeks) {
        circ(PinkC.copy(alpha = .55f), x - s * .45f, y + s * .12f, s * .08f)
        circ(PinkC.copy(alpha = .55f), x + s * .45f, y + s * .12f, s * .08f)
    }
}

val MoreStickers: List<Sticker> = listOf(
    // ───────── AMOR ─────────
    st("Amor", "wingheart", "Coração alado") {
        rotate(-22f, Offset(.27f, .5f)) { oval(W, .2f, .5f, .17f, .08f, true) }
        rotate(22f, Offset(.73f, .5f)) { oval(W, .8f, .5f, .17f, .08f, true) }
        heart(PinkC, .27f, .32f, .46f)
        drawOval(YellowC, Offset(.4f, .14f), Size(.2f, .07f), style = Stroke(.022f))
    },
    st("Amor", "bearheart", "Urso apaixonado") {
        circ(BrownC, .27f, .22f, .1f, true); circ(BrownC, .73f, .22f, .1f, true)
        circ(BrownC, .5f, .38f, .27f, true)
        oval(CreamC, .5f, .46f, .11f, .08f); circ(OL, .5f, .43f, .03f)
        circ(OL, .4f, .33f, .025f); circ(OL, .6f, .33f, .025f)
        rr(BrownC, .26f, .6f, .48f, .34f, .16f, true)
        heart(PinkC, .36f, .62f, .28f)
    },
    st("Amor", "loveletter", "Carta de amor") {
        rr(Color(0xFFFFF3F6), .1f, .28f, .8f, .54f, .04f, true)
        poly(Color(0xFFFFD3DF), .1f, .3f, .9f, .3f, .5f, .6f)
        heart(RedC, .4f, .45f, .2f)
        heart(PinkC, .72f, .12f, .12f); heart(PinkC, .14f, .14f, .1f)
    },
    st("Amor", "heartballoons", "Balões de coração") {
        ln(OL, .38f, .52f, .5f, .92f, .012f); ln(OL, .64f, .5f, .5f, .92f, .012f)
        heart(RedC, .16f, .12f, .4f); heart(PinkC, .44f, .1f, .4f)
        poly(PinkC, .5f, .91f, .46f, .96f, .54f, .96f)
    },
    st("Amor", "rose", "Rosa") {
        ln(DGreenC, .5f, .5f, .5f, .95f, .035f)
        rotate(-35f, Offset(.4f, .78f)) { oval(GreenC, .4f, .78f, .13f, .06f, true) }
        rotate(35f, Offset(.6f, .72f)) { oval(GreenC, .6f, .72f, .13f, .06f, true) }
        circ(RedC, .5f, .32f, .22f, true)
        circ(Color(0xFFC63D4C), .5f, .32f, .13f); circ(RedC, .52f, .31f, .07f, true)
        arc(OL, .4f, .22f, .2f, .18f, 200f, 200f)
    },
    st("Amor", "brokenheart", "Coração partido") {
        heart(PinkC, .12f, .14f, .76f)
        val zig = Path().apply {
            moveTo(.5f, .22f); lineTo(.43f, .4f); lineTo(.57f, .5f); lineTo(.46f, .66f); lineTo(.52f, .86f)
        }
        drawPath(zig, W, style = Stroke(.04f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(zig, OL, style = Stroke(.014f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        rotate(-30f, Offset(.62f, .64f)) { rr(Color(0xFFFFE2C2), .5f, .6f, .24f, .1f, .03f, true) }
    },
    st("Amor", "lockheart", "Cadeado") {
        arc(OL, .3f, .06f, .4f, .5f, 180f, 180f, .06f)
        arc(Color(0xFFF5C84B), .3f, .06f, .4f, .5f, 180f, 180f, .035f)
        heart(PinkC, .16f, .3f, .68f)
        circ(OL, .5f, .58f, .05f); rr(OL, .485f, .58f, .03f, .12f, .01f)
    },

    // ───────── BICHINHOS ─────────
    st("Bichinhos", "dog", "Cachorrinho") {
        oval(BrownC, .17f, .5f, .1f, .2f, true); oval(BrownC, .83f, .5f, .1f, .2f, true)
        circ(CreamC, .5f, .5f, .3f, true)
        oval(Color(0xFFF2D4B0), .5f, .62f, .15f, .11f)
        oval(OL, .5f, .56f, .05f, .035f)
        circ(OL, .39f, .44f, .028f); circ(OL, .61f, .44f, .028f)
        arc(OL, .44f, .6f, .12f, .09f, 10f, 160f)
        oval(PinkC, .5f, .73f, .04f, .05f)
    },
    st("Bichinhos", "bunny", "Coelhinho") {
        rotate(-8f, Offset(.38f, .3f)) { oval(W, .38f, .27f, .08f, .22f, true); oval(Color(0xFFFFC8D6), .38f, .3f, .04f, .15f) }
        rotate(8f, Offset(.62f, .3f)) { oval(W, .62f, .27f, .08f, .22f, true); oval(Color(0xFFFFC8D6), .62f, .3f, .04f, .15f) }
        circ(W, .5f, .62f, .3f, true)
        face(.5f, .62f, .5f)
        circ(PinkC, .5f, .66f, .03f)
    },
    st("Bichinhos", "panda", "Panda") {
        circ(OL, .24f, .24f, .11f); circ(OL, .76f, .24f, .11f)
        circ(W, .5f, .52f, .34f, true)
        rotate(-20f, Offset(.37f, .5f)) { oval(OL, .37f, .5f, .07f, .1f) }
        rotate(20f, Offset(.63f, .5f)) { oval(OL, .63f, .5f, .07f, .1f) }
        circ(W, .37f, .5f, .02f); circ(W, .63f, .5f, .02f)
        oval(OL, .5f, .6f, .045f, .03f)
        arc(OL, .43f, .62f, .14f, .1f, 20f, 140f)
    },
    st("Bichinhos", "penguin", "Pinguim") {
        oval(OrangeC, .38f, .92f, .09f, .04f, true); oval(OrangeC, .62f, .92f, .09f, .04f, true)
        oval(Color(0xFF52627A), .5f, .5f, .3f, .4f, true)
        oval(W, .5f, .58f, .2f, .3f)
        circ(W, .4f, .3f, .07f); circ(W, .6f, .3f, .07f)
        circ(OL, .41f, .3f, .03f); circ(OL, .59f, .3f, .03f)
        poly(OrangeC, .44f, .38f, .56f, .38f, .5f, .46f)
    },
    st("Bichinhos", "fox", "Raposa") {
        poly(OrangeC, .18f, .1f, .4f, .3f, .2f, .45f)
        poly(OrangeC, .82f, .1f, .6f, .3f, .8f, .45f)
        poly(OrangeC, .14f, .38f, .86f, .38f, .5f, .92f)
        poly(W, .14f, .38f, .5f, .62f, .5f, .92f, ol = false)
        poly(W, .86f, .38f, .5f, .62f, .5f, .92f, ol = false)
        poly(OL, .14f, .38f, .86f, .38f, .5f, .92f, ol = false)
        poly(OrangeC, .14f, .38f, .86f, .38f, .5f, .92f)
        poly(W, .2f, .5f, .5f, .66f, .5f, .9f, ol = false); poly(W, .8f, .5f, .5f, .66f, .5f, .9f, ol = false)
        circ(OL, .5f, .86f, .035f)
        circ(OL, .38f, .52f, .025f); circ(OL, .62f, .52f, .025f)
    },
    st("Bichinhos", "sheep", "Ovelhinha") {
        for ((x, y) in listOf(.28f to .4f, .5f to .3f, .72f to .4f, .3f to .62f, .7f to .62f, .5f to .66f))
            circ(W, x, y, .17f, true)
        circ(W, .5f, .5f, .2f)
        oval(Color(0xFF6E6A80), .5f, .55f, .17f, .18f, true)
        circ(W, .43f, .52f, .025f); circ(W, .57f, .52f, .025f)
        oval(Color(0xFF6E6A80), .3f, .5f, .06f, .035f); oval(Color(0xFF6E6A80), .7f, .5f, .06f, .035f)
        ln(OL, .38f, .88f, .38f, .96f, .03f); ln(OL, .62f, .88f, .62f, .96f, .03f)
    },
    st("Bichinhos", "fish", "Peixinho") {
        poly(OrangeC, .68f, .5f, .93f, .28f, .93f, .72f)
        oval(Color(0xFFFFB86B), .42f, .5f, .3f, .22f, true)
        circ(W, .3f, .45f, .045f, true); circ(OL, .29f, .45f, .02f)
        arc(OL, .55f, .38f, .1f, .24f, 270f, 180f)
        poly(OrangeC, .4f, .3f, .5f, .2f, .56f, .32f)
        circ(LBlueC, .16f, .25f, .03f, true); circ(LBlueC, .1f, .16f, .02f, true)
    },
    st("Bichinhos", "bird", "Passarinho") {
        ln(BrownC, .1f, .85f, .9f, .78f, .035f)
        oval(BlueC, .5f, .55f, .27f, .24f, true)
        poly(BlueC, .26f, .55f, .1f, .68f, .12f, .5f)
        oval(Color(0xFFA9CDF0), .52f, .62f, .15f, .1f)
        poly(OrangeC, .72f, .46f, .86f, .52f, .72f, .56f)
        circ(OL, .64f, .46f, .025f)
        ln(OrangeC, .45f, .78f, .45f, .86f, .02f); ln(OrangeC, .56f, .78f, .56f, .85f, .02f)
    },

    // ───────── ESCOLA ─────────
    st("Escola", "openbook", "Livro aberto") {
        poly(Color(0xFF6C93C4), .06f, .32f, .5f, .4f, .5f, .88f, .06f, .8f)
        poly(Color(0xFF6C93C4), .94f, .32f, .5f, .4f, .5f, .88f, .94f, .8f)
        poly(Color(0xFFFFFBF0), .1f, .26f, .5f, .34f, .5f, .8f, .1f, .72f)
        poly(Color(0xFFFFFBF0), .9f, .26f, .5f, .34f, .5f, .8f, .9f, .72f)
        for (i in 0 until 3) {
            val y = .42f + i * .1f
            ln(LBlueC, .17f, y - .03f, .43f, y + .01f, .016f); ln(LBlueC, .83f, y - .03f, .57f, y + .01f, .016f)
        }
    },
    st("Escola", "pencil", "Lápis") {
        rotate(-40f, Offset(.5f, .5f)) {
            rr(Color(0xFFF5B945), .42f, .08f, .16f, .6f, .02f, true)
            rr(PinkC, .42f, .04f, .16f, .1f, .04f, true)
            poly(CreamC, .42f, .68f, .58f, .68f, .5f, .86f)
            poly(OL, .47f, .8f, .53f, .8f, .5f, .86f, ol = false)
            ln(Color(0xFFE79A22), .5f, .14f, .5f, .66f, .012f)
        }
    },
    st("Escola", "books", "Livros") {
        rr(Color(0xFFE88A8A), .12f, .62f, .76f, .18f, .03f, true)
        rr(Color(0xFFF3C969), .18f, .42f, .66f, .18f, .03f, true)
        rr(Color(0xFF7FB2E5), .1f, .22f, .72f, .18f, .03f, true)
        for ((y, c) in listOf(.7f to W, .5f to W, .3f to W)) ln(c.copy(alpha = .7f), .2f, y, .7f, y, .02f)
    },
    st("Escola", "alarm", "Despertador") {
        circ(RedC, .26f, .2f, .12f, true); circ(RedC, .74f, .2f, .12f, true)
        ln(OL, .3f, .82f, .22f, .92f, .035f); ln(OL, .7f, .82f, .78f, .92f, .035f)
        circ(RedC, .5f, .54f, .38f, true)
        circ(W, .5f, .54f, .29f, true)
        ln(OL, .5f, .54f, .5f, .35f, .03f); ln(OL, .5f, .54f, .63f, .6f, .03f)
        circ(OL, .5f, .54f, .025f)
    },
    st("Escola", "globe", "Globo") {
        arc(OL, .14f, .1f, .72f, .72f, 130f, 280f, .04f)
        circ(Color(0xFF8CC4EE), .5f, .46f, .3f, true)
        oval(GreenC, .4f, .4f, .1f, .12f); oval(GreenC, .6f, .56f, .09f, .1f); oval(GreenC, .56f, .3f, .06f, .05f)
        ln(OL, .5f, .78f, .5f, .88f, .03f); rr(OL, .32f, .88f, .36f, .06f, .03f)
    },
    st("Escola", "notebook", "Caderno") {
        rr(Color(0xFF8DB4DD), .2f, .08f, .66f, .86f, .05f, true)
        rr(Color(0xFFFFFBF0), .26f, .14f, .56f, .74f, .03f)
        for (i in 0 until 5) ln(LBlueC, .32f, .28f + i * .13f, .76f, .28f + i * .13f, .016f)
        for (i in 0 until 6) { circ(W, .2f, .16f + i * .13f, .035f, true); ln(OL, .16f, .16f + i * .13f, .26f, .16f + i * .13f, .016f) }
    },
    st("Escola", "bulb", "Ideia") {
        for (i in 0 until 5) {
            val a = (200 + i * 35) * PI / 180
            ln(YellowC, .5f + (cos(a) * .36f).toFloat(), .38f + (sin(a) * .36f).toFloat(), .5f + (cos(a) * .46f).toFloat(), .38f + (sin(a) * .46f).toFloat(), .03f)
        }
        circ(Color(0xFFFFE590), .5f, .4f, .24f, true)
        rr(Color(0xFFB9C4D2), .4f, .62f, .2f, .16f, .03f, true)
        ln(OL, .4f, .68f, .6f, .68f, .014f)
        arc(OL, .43f, .3f, .1f, .12f, 180f, 120f)
    },
    st("Escola", "gradcap", "Formatura") {
        poly(Color(0xFF3E4A5E), .5f, .2f, .94f, .42f, .5f, .64f, .06f, .42f)
        poly(Color(0xFF55637A), .24f, .52f, .5f, .66f, .76f, .52f, .76f, .72f, .5f, .84f, .24f, .72f)
        ln(YellowC, .86f, .45f, .86f, .72f, .02f); circ(YellowC, .86f, .74f, .035f)
    },

    // ───────── NATUREZA ─────────
    st("Natureza", "leaf", "Folha") {
        rotate(-35f, Offset(.5f, .5f)) {
            oval(GreenC, .5f, .48f, .22f, .38f, true)
            ln(DGreenC, .5f, .16f, .5f, .96f, .02f)
            for (i in 0 until 3) {
                ln(DGreenC, .5f, .4f + i * .15f, .38f, .32f + i * .15f, .012f)
                ln(DGreenC, .5f, .4f + i * .15f, .62f, .32f + i * .15f, .012f)
            }
        }
    },
    st("Natureza", "cactus", "Cacto") {
        rr(Color(0xFFC77A5C), .28f, .72f, .44f, .24f, .05f, true)
        rr(GreenC, .38f, .14f, .24f, .62f, .12f, true)
        rr(GreenC, .16f, .38f, .12f, .26f, .06f, true); rr(GreenC, .16f, .54f, .24f, .1f, .05f, true)
        rr(GreenC, .72f, .3f, .12f, .26f, .06f, true); rr(GreenC, .6f, .46f, .24f, .1f, .05f, true)
        for ((x, y) in listOf(.46f to .3f, .54f to .42f, .46f to .54f)) ln(W, x, y, x, y + .03f, .015f)
    },
    st("Natureza", "clover", "Trevo") {
        ln(DGreenC, .5f, .55f, .62f, .95f, .04f)
        for ((dx, dy) in listOf(-1f to -1f, 1f to -1f, -1f to 1f, 1f to 1f)) {
            val cx = .5f + dx * .13f; val cy = .42f + dy * .13f
            circ(GreenC, cx - dx * 0f, cy, .13f, true)
        }
        circ(GreenC, .5f, .42f, .1f)
    },
    st("Natureza", "sunflower", "Girassol") {
        ln(DGreenC, .5f, .6f, .5f, .96f, .04f)
        rotate(-30f, Offset(.3f, .82f)) { oval(GreenC, .3f, .82f, .13f, .05f, true) }
        for (i in 0 until 12) {
            val a = i * PI / 6
            oval(YellowC, .5f + (cos(a) * .27f).toFloat(), .36f + (sin(a) * .27f).toFloat(), .09f, .09f, true)
        }
        circ(Color(0xFF8A5A3C), .5f, .36f, .17f, true)
        for ((x, y) in listOf(.46f to .32f, .55f to .34f, .5f to .42f)) circ(Color(0xFFB98563), x, y, .02f)
    },
    st("Natureza", "tulip", "Tulipa") {
        ln(DGreenC, .5f, .5f, .5f, .96f, .04f)
        rotate(-25f, Offset(.4f, .8f)) { oval(GreenC, .4f, .8f, .1f, .16f, true) }
        rotate(25f, Offset(.62f, .76f)) { oval(GreenC, .62f, .76f, .1f, .16f, true) }
        poly(PinkC, .3f, .16f, .38f, .32f, .5f, .22f, .62f, .32f, .7f, .16f, .72f, .42f, .5f, .56f, .28f, .42f)
        ln(OL, .5f, .22f, .5f, .5f, .012f)
    },
    st("Natureza", "fir", "Pinheiro") {
        rr(BrownC, .44f, .8f, .12f, .16f, .02f, true)
        poly(DGreenC, .5f, .06f, .72f, .36f, .28f, .36f)
        poly(GreenC, .5f, .24f, .8f, .62f, .2f, .62f)
        poly(DGreenC, .5f, .44f, .88f, .86f, .12f, .86f)
        circ(YellowC, .5f, .08f, .04f, true)
        circ(RedC, .4f, .7f, .025f); circ(YellowC, .62f, .74f, .025f); circ(RedC, .52f, .5f, .025f)
    },
    st("Natureza", "mountain", "Montanha") {
        circ(Color(0xFFFFE590), .78f, .2f, .09f, true)
        poly(Color(0xFF8FA9C6), .02f, .88f, .34f, .3f, .66f, .88f)
        poly(Color(0xFF7690AF), .3f, .88f, .64f, .18f, .98f, .88f)
        poly(W, .64f, .18f, .72f, .34f, .66f, .32f, .64f, .4f, .56f, .3f, .5f, .34f, ol = false)
        poly(W, .34f, .3f, .4f, .42f, .34f, .4f, .3f, .44f, .26f, .4f, .28f, .38f, ol = false)
        rr(GreenC, .02f, .84f, .96f, .1f, .04f, true)
    },
    st("Natureza", "plant", "Plantinha") {
        poly(Color(0xFFD98A6B), .26f, .6f, .74f, .6f, .66f, .94f, .34f, .94f)
        rr(Color(0xFFE8A184), .22f, .54f, .56f, .12f, .03f, true)
        rotate(-35f, Offset(.4f, .5f)) { oval(GreenC, .4f, .36f, .1f, .24f, true) }
        rotate(35f, Offset(.6f, .5f)) { oval(GreenC, .6f, .36f, .1f, .24f, true) }
        oval(DGreenC, .5f, .3f, .1f, .26f, true)
    },

    // ───────── CLIMA ─────────
    st("Clima", "umbrella", "Guarda-chuva") {
        val dome = Path().apply {
            moveTo(.06f, .5f); cubicTo(.06f, .1f, .94f, .1f, .94f, .5f)
            quadraticBezierTo(.84f, .42f, .75f, .5f); quadraticBezierTo(.62f, .42f, .5f, .5f)
            quadraticBezierTo(.38f, .42f, .25f, .5f); quadraticBezierTo(.16f, .42f, .06f, .5f); close()
        }
        drawPath(dome, BlueC); drawPath(dome, OL, style = LN)
        arc(W.copy(alpha = .6f), .26f, .18f, .5f, .5f, 200f, 60f, .03f)
        val h = Path().apply { moveTo(.5f, .5f); lineTo(.5f, .84f); quadraticBezierTo(.5f, .94f, .4f, .92f) }
        drawPath(h, OL, style = Stroke(.04f, cap = StrokeCap.Round))
    },
    st("Clima", "raincloud", "Nuvem de chuva") {
        cloud(LBlueC, .5f, .4f, .26f)
        for ((x, y) in listOf(.3f to .7f, .5f to .78f, .7f to .7f, .4f to .9f, .6f to .92f))
            oval(BlueC, x, y, .022f, .045f, true)
    },
    st("Clima", "snowflake", "Floco de neve") {
        for (i in 0 until 6) {
            rotate(i * 60f, Offset(.5f, .5f)) {
                ln(Color(0xFF8DB9E3), .5f, .5f, .5f, .08f, .035f)
                ln(Color(0xFF8DB9E3), .5f, .22f, .4f, .13f, .025f); ln(Color(0xFF8DB9E3), .5f, .22f, .6f, .13f, .025f)
            }
        }
        circ(W, .5f, .5f, .05f, true)
    },
    st("Clima", "suncloud", "Sol entre nuvens") {
        for (i in 0 until 8) {
            val a = i * PI / 4
            ln(YellowC, .38f + (cos(a) * .22f).toFloat(), .36f + (sin(a) * .22f).toFloat(), .38f + (cos(a) * .32f).toFloat(), .36f + (sin(a) * .32f).toFloat(), .035f)
        }
        circ(Color(0xFFFFE078), .38f, .36f, .18f, true)
        cloud(W, .56f, .66f, .24f)
    },
    st("Clima", "lightning", "Raio") {
        cloud(Color(0xFFB4C2D3), .5f, .3f, .26f)
        poly(YellowC, .54f, .46f, .36f, .72f, .48f, .72f, .42f, .96f, .68f, .62f, .55f, .62f, .64f, .46f)
    },
    st("Clima", "drops", "Gotinhas") {
        for ((x, y, s) in listOf(Triple(.3f, .3f, 1f), Triple(.66f, .24f, .8f), Triple(.5f, .6f, 1.2f), Triple(.78f, .68f, .7f), Triple(.2f, .72f, .8f))) {
            val p = Path().apply {
                moveTo(x, y - .12f * s); cubicTo(x + .1f * s, y, x + .08f * s, y + .1f * s, x, y + .1f * s)
                cubicTo(x - .08f * s, y + .1f * s, x - .1f * s, y, x, y - .12f * s); close()
            }
            drawPath(p, BlueC); drawPath(p, OL, style = LN)
            circ(W.copy(alpha = .7f), x - .03f * s, y + .02f * s, .012f * s)
        }
    },
    st("Clima", "wind", "Vento") {
        for ((y, l) in listOf(.34f to .7f, .5f to .86f, .66f to .6f)) {
            val p = Path().apply { moveTo(.08f, y); lineTo(l, y); }
            drawPath(p, Color(0xFF9DBEDF), style = Stroke(.04f, cap = StrokeCap.Round))
            arc(Color(0xFF9DBEDF), l - .08f, y - .16f, .2f, .16f, 90f, 270f, .04f)
        }
    },

    // ───────── COMIDA ─────────
    st("Comida", "coffee", "Café") {
        oval(Color(0xFFDCE6F1), .5f, .82f, .4f, .08f, true)
        arc(OL, .6f, .36f, .3f, .3f, 270f, 180f, .05f)
        rr(W, .18f, .3f, .5f, .5f, .12f, true)
        oval(Color(0xFF9B6B4A), .43f, .32f, .25f, .03f)
        heart(PinkC, .35f, .45f, .16f)
        for (x in listOf(.32f, .46f, .6f)) arc(Color(0xFFB9C4D2), x - .04f, .06f, .08f, .18f, 90f, 180f, .02f)
    },
    st("Comida", "cakeslice", "Fatia de bolo") {
        poly(Color(0xFFFFE9C8), .1f, .5f, .9f, .38f, .9f, .82f, .1f, .84f)
        poly(Color(0xFFFFCFDC), .1f, .5f, .9f, .38f, .9f, .52f, .1f, .64f)
        poly(W, .1f, .44f, .9f, .32f, .9f, .4f, .1f, .52f, ol = false)
        poly(Color(0xFFFFFBF2), .1f, .5f, .5f, .22f, .9f, .38f)
        circ(RedC, .48f, .22f, .08f, true); ln(DGreenC, .48f, .15f, .52f, .08f, .02f)
    },
    st("Comida", "pizza", "Pizza") {
        poly(Color(0xFFFFCB6B), .5f, .94f, .1f, .22f, .9f, .22f)
        arc(Color(0xFFD9954A), .06f, .02f, .88f, .44f, 195f, 150f, .07f)
        circ(RedC, .42f, .38f, .07f, true); circ(RedC, .6f, .34f, .06f, true); circ(RedC, .5f, .56f, .06f, true)
        circ(GreenC, .52f, .44f, .02f); circ(GreenC, .38f, .5f, .02f)
    },
    st("Comida", "icecream", "Sorvete") {
        poly(Color(0xFFF2C27F), .3f, .5f, .7f, .5f, .5f, .96f)
        ln(Color(0xFFD9954A), .36f, .56f, .58f, .8f, .012f); ln(Color(0xFFD9954A), .64f, .56f, .42f, .8f, .012f)
        circ(Color(0xFFFFCFDC), .5f, .38f, .22f, true)
        circ(Color(0xFFCFE8DF), .5f, .22f, .17f, true)
        circ(RedC, .5f, .06f, .045f, true)
    },
    st("Comida", "watermelon", "Melancia") {
        val half = Path().apply { moveTo(.06f, .4f); lineTo(.94f, .4f); arcTo(androidx.compose.ui.geometry.Rect(.06f, -.14f, .94f, .94f), 0f, 180f, false); close() }
        drawPath(half, DGreenC); drawPath(half, OL, style = LN)
        val inner = Path().apply { moveTo(.12f, .4f); lineTo(.88f, .4f); arcTo(androidc(.12f, -.06f, .88f, .86f), 0f, 180f, false); close() }
        drawPath(inner, Color(0xFFFF7F8E))
        for ((x, y) in listOf(.32f to .52f, .5f to .6f, .68f to .52f, .42f to .7f, .6f to .72f)) oval(OL, x, y, .018f, .03f)
    },
    st("Comida", "strawberry", "Morango") {
        val p = Path().apply {
            moveTo(.5f, .94f); cubicTo(.04f, .66f, .1f, .24f, .5f, .3f); cubicTo(.9f, .24f, .96f, .66f, .5f, .94f); close()
        }
        drawPath(p, RedC); drawPath(p, OL, style = LN)
        poly(GreenC, .5f, .26f, .3f, .18f, .4f, .28f, .26f, .32f, .46f, .34f, .5f, .4f, .54f, .34f, .74f, .32f, .6f, .28f, .7f, .18f)
        for ((x, y) in listOf(.35f to .5f, .5f to .46f, .65f to .5f, .42f to .64f, .58f to .64f, .5f to .78f)) oval(YellowC, x, y, .016f, .024f)
    },
    st("Comida", "donut", "Rosquinha") {
        circ(Color(0xFFF2C27F), .5f, .5f, .4f, true)
        circ(Color(0xFFFF9EBB), .5f, .48f, .34f, true)
        circ(Color(0xFFF2C27F), .5f, .5f, .12f, true)
        for ((x, y, a) in listOf(Triple(.3f, .36f, 30f), Triple(.68f, .34f, -40f), Triple(.7f, .62f, 70f), Triple(.34f, .68f, 10f), Triple(.5f, .24f, 90f)))
            rotate(a, Offset(x, y)) { rr(W, x - .035f, y - .01f, .07f, .02f, .01f) }
    },
    st("Comida", "apple", "Maçã") {
        val p = Path().apply {
            moveTo(.5f, .3f); cubicTo(.3f, .12f, .06f, .3f, .1f, .56f); cubicTo(.14f, .84f, .36f, .98f, .5f, .88f)
            cubicTo(.64f, .98f, .86f, .84f, .9f, .56f); cubicTo(.94f, .3f, .7f, .12f, .5f, .3f); close()
        }
        drawPath(p, RedC); drawPath(p, OL, style = LN)
        ln(BrownC, .5f, .3f, .54f, .12f, .03f)
        rotate(-25f, Offset(.64f, .16f)) { oval(GreenC, .64f, .16f, .1f, .05f, true) }
        oval(W.copy(alpha = .5f), .28f, .46f, .04f, .08f)
    },
    st("Comida", "carrot", "Cenoura") {
        poly(OrangeC, .34f, .34f, .66f, .34f, .5f, .96f)
        for (y in listOf(.46f, .6f, .74f)) ln(Color(0xFFE08428), .4f + (y - .46f) * .1f, y, .5f, y, .015f)
        rotate(-25f, Offset(.4f, .26f)) { oval(GreenC, .4f, .2f, .06f, .14f, true) }
        rotate(25f, Offset(.6f, .26f)) { oval(GreenC, .6f, .2f, .06f, .14f, true) }
        oval(DGreenC, .5f, .16f, .06f, .14f, true)
    },

    // ───────── FESTA / DIA A DIA ─────────
    st("Festa", "balloons", "Balões") {
        ln(OL, .3f, .5f, .5f, .96f, .012f); ln(OL, .5f, .5f, .5f, .96f, .012f); ln(OL, .72f, .5f, .5f, .96f, .012f)
        oval(RedC, .3f, .32f, .17f, .21f, true); oval(Color(0xFFF3C969), .5f, .26f, .17f, .21f, true); oval(BlueC, .72f, .32f, .17f, .21f, true)
        for ((x, y) in listOf(.3f to .55f, .5f to .49f, .72f to .55f)) poly(OL, x, y, x - .02f, y + .03f, x + .02f, y + .03f, ol = false)
        oval(W.copy(alpha = .6f), .24f, .24f, .03f, .06f)
    },
    st("Festa", "gift", "Presente") {
        rr(PinkC, .14f, .42f, .72f, .5f, .04f, true)
        rr(Color(0xFFFFB0C8), .1f, .3f, .8f, .16f, .04f, true)
        rr(Color(0xFFFFE590), .44f, .3f, .12f, .62f, .01f, true)
        oval(Color(0xFFFFE590), .36f, .2f, .13f, .09f, true); oval(Color(0xFFFFE590), .64f, .2f, .13f, .09f, true)
        circ(Color(0xFFF3C969), .5f, .24f, .05f, true)
    },
    st("Festa", "bunting", "Bandeirinhas") {
        val line = Path().apply { moveTo(.04f, .22f); quadraticBezierTo(.5f, .62f, .96f, .22f) }
        drawPath(line, OL, style = Stroke(.016f, cap = StrokeCap.Round))
        val cols = listOf(RedC, Color(0xFFF3C969), BlueC, GreenC, PinkC)
        for (i in 0 until 5) {
            val t = .12f + i * .19f
            val y = .22f + .2f * (1f - (2f * t - 1f) * (2f * t - 1f))
            poly(cols[i], t - .07f, y, t + .07f, y, t, y + .22f)
        }
    },
    st("Festa", "partyhat", "Chapéu de festa") {
        poly(Color(0xFFB7A6E8), .5f, .12f, .84f, .88f, .16f, .88f)
        for (i in 0 until 3) ln(W.copy(alpha = .8f), .5f - (.1f * i) - .04f, .3f + i * .22f, .5f + (.1f * i) + .04f, .3f + i * .22f, .035f)
        circ(YellowC, .5f, .1f, .07f, true)
        for ((x, y) in listOf(.84f to .3f, .9f to .5f, .1f to .4f)) circ(listOf(RedC, BlueC, GreenC)[(x * 10).toInt() % 3], x, y, .02f)
    },
    st("Festa", "bdaycake", "Bolo de aniversário") {
        rr(Color(0xFFFFCFDC), .14f, .6f, .72f, .32f, .05f, true)
        rr(Color(0xFFFFE9C8), .24f, .38f, .52f, .24f, .05f, true)
        for (x in listOf(.34f, .5f, .66f)) { rr(BlueC, x - .02f, .22f, .04f, .16f, .01f, true); oval(OrangeC, x, .17f, .022f, .04f) }
        arc(W, .16f, .56f, .68f, .12f, 0f, 180f, .03f)
        circ(RedC, .5f, .76f, .035f)
    },
    st("Festa", "camera", "Câmera") {
        rr(Color(0xFF7690AF), .08f, .3f, .84f, .55f, .08f, true)
        rr(Color(0xFF8FA9C6), .3f, .2f, .22f, .14f, .03f, true)
        circ(W, .5f, .58f, .2f, true); circ(Color(0xFF5E7FA8), .5f, .58f, .13f, true); circ(W.copy(alpha = .7f), .46f, .54f, .035f)
        circ(YellowC, .8f, .4f, .04f, true)
    },
    st("Festa", "notes", "Notas musicais") {
        ln(OL, .36f, .7f, .36f, .24f, .03f); ln(OL, .74f, .62f, .74f, .16f, .03f)
        poly(OL, .36f, .24f, .74f, .16f, .74f, .27f, .36f, .35f, ol = false)
        oval(BlueC, .28f, .72f, .1f, .075f, true); oval(PinkC, .66f, .64f, .1f, .075f, true)
    },
    st("Festa", "paperplane", "Aviãozinho") {
        poly(W, .06f, .46f, .94f, .12f, .6f, .9f)
        poly(LBlueC, .06f, .46f, .94f, .12f, .4f, .6f)
        poly(Color(0xFFB4C8E0), .4f, .6f, .94f, .12f, .46f, .8f)
        val t = Path().apply { moveTo(.06f, .86f); cubicTo(.2f, .98f, .26f, .7f, .36f, .8f) }
        drawPath(t, Color(0xFF9DBEDF), style = Stroke(.014f, cap = StrokeCap.Round))
    },
    st("Festa", "headphones", "Fones") {
        arc(OL, .16f, .1f, .68f, .7f, 180f, 180f, .06f)
        rr(PinkC, .08f, .5f, .22f, .36f, .09f, true); rr(PinkC, .7f, .5f, .22f, .36f, .09f, true)
        rr(W.copy(alpha = .6f), .13f, .56f, .05f, .2f, .02f); rr(W.copy(alpha = .6f), .82f, .56f, .05f, .2f, .02f)
    },
    st("Festa", "car", "Carrinho") {
        rr(Color(0xFFF08A6B), .06f, .46f, .88f, .3f, .08f, true)
        val roof = Path().apply { moveTo(.24f, .46f); lineTo(.34f, .24f); lineTo(.66f, .24f); lineTo(.78f, .46f); close() }
        drawPath(roof, Color(0xFFF08A6B)); drawPath(roof, OL, style = LN)
        poly(LBlueC, .3f, .45f, .37f, .29f, .48f, .29f, .48f, .45f); poly(LBlueC, .53f, .45f, .53f, .29f, .64f, .29f, .72f, .45f)
        circ(OL, .28f, .76f, .11f); circ(W, .28f, .76f, .05f); circ(OL, .72f, .76f, .11f); circ(W, .72f, .76f, .05f)
        circ(YellowC, .9f, .56f, .03f, true)
    },
)

private fun androidc(l: Float, t: Float, r: Float, b: Float) = androidx.compose.ui.geometry.Rect(l, t, r, b)
