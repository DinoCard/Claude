package com.diario.pastel.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp

/** Cor de cada humor (mesma ordem de [com.diario.pastel.data.Moods]). */
val MoodColors = listOf(
    Color(0xFFFFD93D), // radiante
    Color(0xFFFFB156), // feliz
    Color(0xFFF7A8C4), // apaixonado
    Color(0xFF9EDBC5), // tranquilo
    Color(0xFFC98BD9), // animado
    Color(0xFF7DD3D0), // cansado
    Color(0xFF74B7F5), // triste
    Color(0xFFF2874A), // irritado
    Color(0xFFB9A4F0), // ansioso
    Color(0xFFA9D672), // mal
)

private val FaceInk = Color(0xFF3B2F2F)
private val Blush = Color(0xFFFF6F61).copy(alpha = .35f)

@Composable
fun MoodFace(index: Int, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) { drawMoodFace(index) }
}

/** Rostinhos planos e coloridos, desenhados em código para ficarem nítidos em qualquer tamanho. */
fun DrawScope.drawMoodFace(index: Int) {
    val s = size.minDimension
    fun px(f: Float) = size.width * f
    fun py(f: Float) = size.height * f
    val ink = FaceInk
    val stroke = Stroke(s * .05f, cap = StrokeCap.Round)
    val center = Offset(px(.5f), py(.5f))

    drawCircle(MoodColors.getOrElse(index) { MoodColors[1] }, s / 2f, center)
    drawCircle(Color.Black.copy(alpha = .07f), s / 2f - s * .01f, center, style = Stroke(s * .02f))

    fun dotEyes(y: Float, r: Float = .055f) {
        drawCircle(ink, s * r, Offset(px(.34f), py(y)))
        drawCircle(ink, s * r, Offset(px(.66f), py(y)))
    }
    fun upEye(cx: Float, cy: Float) =
        drawArc(ink, 200f, 140f, false, Offset(px(cx - .09f), py(cy - .07f)), Size(s * .18f, s * .14f), style = stroke)
    fun downEye(cx: Float, cy: Float) =
        drawArc(ink, 20f, 140f, false, Offset(px(cx - .09f), py(cy - .07f)), Size(s * .18f, s * .14f), style = stroke)
    fun cheeks(y: Float = .6f) {
        drawCircle(Blush, s * .075f, Offset(px(.2f), py(y)))
        drawCircle(Blush, s * .075f, Offset(px(.8f), py(y)))
    }
    fun smile(y: Float, wf: Float, hf: Float) =
        drawArc(ink, 20f, 140f, false, Offset(px(.5f - wf / 2), py(y)), Size(s * wf, s * hf), style = stroke)
    fun frown(y: Float, wf: Float, hf: Float) =
        drawArc(ink, 200f, 140f, false, Offset(px(.5f - wf / 2), py(y)), Size(s * wf, s * hf), style = stroke)
    fun wavy(y: Float) {
        val p = Path().apply {
            moveTo(px(.3f), py(y))
            cubicTo(px(.38f), py(y - .07f), px(.44f), py(y + .07f), px(.5f), py(y))
            cubicTo(px(.56f), py(y - .07f), px(.62f), py(y + .07f), px(.7f), py(y))
        }
        drawPath(p, ink, style = stroke)
    }
    fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
        drawLine(ink, Offset(px(x1), py(y1)), Offset(px(x2), py(y2)), strokeWidth = s * .05f, cap = StrokeCap.Round)

    when (index) {
        0 -> { // radiante
            upEye(.34f, .4f); upEye(.66f, .4f)
            drawArc(ink, 0f, 180f, true, Offset(px(.27f), py(.5f)), Size(s * .46f, s * .34f))
            drawArc(Color(0xFFFF8FA3), 0f, 180f, true, Offset(px(.38f), py(.7f)), Size(s * .24f, s * .12f))
            cheeks(.56f)
        }
        1 -> { // feliz
            dotEyes(.42f); smile(.46f, .42f, .3f); cheeks()
        }
        2 -> { // apaixonado
            downEye(.34f, .44f); downEye(.66f, .44f); smile(.52f, .26f, .2f); cheeks()
            drawPath(heartPath(px(.02f), py(.14f), s * .18f, s * .18f), Color(0xFFE5484D))
            drawPath(heartPath(px(.78f), py(.06f), s * .15f, s * .15f), Color(0xFFE5484D))
        }
        3 -> { // tranquilo
            downEye(.34f, .44f); downEye(.66f, .44f); smile(.56f, .2f, .14f); cheeks(.62f)
        }
        4 -> { // animado (piscadinha)
            drawCircle(ink, s * .055f, Offset(px(.34f), py(.42f)))
            downEye(.66f, .42f)
            smile(.46f, .42f, .3f)
            drawCircle(Color(0xFFFF8FB1).copy(alpha = .6f), s * .075f, Offset(px(.2f), py(.6f)))
            drawCircle(Color(0xFFFF8FB1).copy(alpha = .6f), s * .075f, Offset(px(.8f), py(.6f)))
        }
        5 -> { // cansado
            line(.26f, .44f, .42f, .44f); line(.58f, .44f, .74f, .44f)
            drawOval(ink, Offset(px(.45f), py(.62f)), Size(s * .1f, s * .12f))
            val z = Path().apply {
                moveTo(px(.7f), py(.14f)); lineTo(px(.8f), py(.14f)); lineTo(px(.7f), py(.24f)); lineTo(px(.8f), py(.24f))
            }
            drawPath(z, ink.copy(alpha = .6f), style = Stroke(s * .035f, cap = StrokeCap.Round))
        }
        6 -> { // triste
            dotEyes(.44f); frown(.62f, .34f, .22f)
            drawOval(Color(0xFFDFF1FF), Offset(px(.27f), py(.52f)), Size(s * .07f, s * .1f))
        }
        7 -> { // irritado
            dotEyes(.46f)
            line(.24f, .32f, .42f, .38f); line(.76f, .32f, .58f, .38f)
            frown(.64f, .3f, .18f)
        }
        8 -> { // ansioso
            for (cx in listOf(.34f, .66f)) {
                drawCircle(Color.White, s * .085f, Offset(px(cx), py(.42f)))
                drawCircle(ink, s * .04f, Offset(px(cx), py(.43f)))
            }
            wavy(.7f)
            drawOval(Color(0xFF8ED1FC), Offset(px(.78f), py(.22f)), Size(s * .09f, s * .13f))
        }
        else -> { // mal
            for (cx in listOf(.34f, .66f)) {
                line(cx - .05f, .38f, cx + .05f, .48f); line(cx + .05f, .38f, cx - .05f, .48f)
            }
            wavy(.7f)
        }
    }
}
