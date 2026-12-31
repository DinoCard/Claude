package com.diario.pastel.ui

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/** Estilo de lista: [marker] nulo significa lista numerada (1. 2. 3.). */
class ListStyle(val id: Int, val marker: String?)

val ListStyles: List<ListStyle> = listOf(
    ListStyle(0, "•"), ListStyle(1, "★"), ListStyle(2, null),
    ListStyle(3, "✓"), ListStyle(4, "❀"), ListStyle(5, "☁"),
    ListStyle(6, "❤"), ListStyle(7, "❧"), ListStyle(8, "🌈"),
    ListStyle(9, "❄"), ListStyle(10, "◆"), ListStyle(11, "▲"),
    ListStyle(12, "➤"), ListStyle(13, "🌷"), ListStyle(14, "⚽"),
    ListStyle(15, "☾"), ListStyle(16, "✿"), ListStyle(17, "♪"),
)

private val numbered = Regex("^(\\d+)\\. ")

/** Prefixo de lista no começo da linha (ex.: "★ " ou "3. "), ou null. */
private fun prefixOf(line: String): String? {
    numbered.find(line)?.let { return it.value }
    return ListStyles.mapNotNull { it.marker }.firstOrNull { line.startsWith("$it ") }?.let { "$it " }
}

private fun nextPrefix(prefix: String): String =
    numbered.find(prefix)?.let { "${it.groupValues[1].toInt() + 1}. " } ?: prefix

/** Coloca (ou troca) o marcador no começo da linha em que o cursor está. */
fun applyListStyle(v: TextFieldValue, style: ListStyle): TextFieldValue {
    val text = v.text
    val pos = v.selection.start.coerceIn(0, text.length)
    val lineStart = if (pos == 0) 0 else text.lastIndexOf('\n', pos - 1) + 1
    val lineEnd = text.indexOf('\n', lineStart).let { if (it < 0) text.length else it }
    val old = prefixOf(text.substring(lineStart, lineEnd)) ?: ""
    val new = if (style.marker == null) "1. " else "${style.marker} "
    val result = text.substring(0, lineStart) + new + text.substring(lineStart + old.length)
    val cursor = (pos + new.length - old.length).coerceIn(0, result.length)
    return v.copy(text = result, selection = TextRange(cursor))
}

/** Ao apertar Enter numa linha de lista, começa o próximo item; Enter num item vazio encerra a lista. */
fun continueList(old: TextFieldValue, new: TextFieldValue): TextFieldValue {
    if (new.text.length != old.text.length + 1 || !new.selection.collapsed) return new
    val pos = new.selection.start
    if (pos < 1 || new.text[pos - 1] != '\n') return new
    val lineStart = new.text.lastIndexOf('\n', pos - 2).let { if (pos < 2) 0 else it + 1 }
    val line = new.text.substring(lineStart, pos - 1)
    val prefix = prefixOf(line) ?: return new
    return if (line == prefix) {
        val t = new.text.substring(0, lineStart) + new.text.substring(pos)
        new.copy(text = t, selection = TextRange(lineStart))
    } else {
        val next = nextPrefix(prefix)
        val t = new.text.substring(0, pos) + next + new.text.substring(pos)
        new.copy(text = t, selection = TextRange(pos + next.length))
    }
}
