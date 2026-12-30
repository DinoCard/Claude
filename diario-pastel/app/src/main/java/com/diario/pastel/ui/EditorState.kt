package com.diario.pastel.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.TextFieldValue
import com.diario.pastel.data.DiaryEntry
import com.diario.pastel.data.PageItem
import com.diario.pastel.data.PageItemCodec
import com.diario.pastel.data.tagList

val FontOptions: List<Pair<String, FontFamily>> = listOf(
    "Padrão" to FontFamily.Default,
    "Serifada" to FontFamily.Serif,
    "Cursiva" to FontFamily.Cursive,
    "Máquina" to FontFamily.Monospace,
    "Limpa" to FontFamily.SansSerif,
)

val TextColors: List<Int> = listOf(
    0xFF4A4458, 0xFF2B2B2B, 0xFFD6457A, 0xFFD9534F, 0xFFE8833A, 0xFFC99A00,
    0xFF3E9B6B, 0xFF3F7FD0, 0xFF7B5CC9, 0xFF6B4A2B, 0xFFFFFFFF, 0xFFF2E9FF,
).map { it.toInt() }

/** Tudo o que está sendo editado na página do dia. */
class EditorState {
    var id by mutableLongStateOf(0L)
    var title by mutableStateOf("")
    var text by mutableStateOf(TextFieldValue(""))
    var mood by mutableIntStateOf(1)
    var themeId by mutableIntStateOf(0)
    var fontColor by mutableIntStateOf(0xFF4A4458.toInt())
    var fontSize by mutableIntStateOf(18)
    var fontFamily by mutableIntStateOf(0)
    var bold by mutableStateOf(false)
    var italic by mutableStateOf(false)
    var hAlign by mutableIntStateOf(0)
    var vAlign by mutableIntStateOf(0)
    var favorite by mutableStateOf(false)
    var createdAt by mutableLongStateOf(System.currentTimeMillis())
    val items = mutableStateListOf<PageItem>()
    val tags = mutableStateListOf<String>()

    fun load(e: DiaryEntry) {
        id = e.id
        title = e.title
        text = TextFieldValue(e.content, TextRange(e.content.length))
        mood = e.mood
        themeId = e.themeId
        fontColor = e.fontColor
        fontSize = e.fontSize
        fontFamily = e.fontFamily
        bold = e.bold
        italic = e.italic
        hAlign = e.hAlign
        vAlign = e.vAlign
        favorite = e.favorite
        createdAt = e.createdAt
        items.clear()
        items.addAll(PageItemCodec.decode(e.itemsJson))
        tags.clear()
        tags.addAll(e.tagList())
    }

    fun toEntry() = DiaryEntry(
        id = id,
        title = title.trim(),
        content = text.text,
        mood = mood,
        themeId = themeId,
        fontColor = fontColor,
        fontSize = fontSize,
        fontFamily = fontFamily,
        bold = bold,
        italic = italic,
        hAlign = hAlign,
        vAlign = vAlign,
        itemsJson = PageItemCodec.encode(items.toList()),
        tags = tags.joinToString(" "),
        favorite = favorite,
        createdAt = createdAt,
    )

    val isBlank: Boolean get() = title.isBlank() && text.text.isBlank() && items.isEmpty() && tags.isEmpty()

    /** Usada para saber se há alterações não salvas. */
    fun signature(): String = listOf(
        title, text.text, mood, themeId, fontColor, fontSize, fontFamily, bold, italic,
        hAlign, vAlign, createdAt, PageItemCodec.encode(items.toList()), tags.joinToString(" "),
    ).joinToString("\u0001")

    fun changeTheme(newId: Int) {
        val old = PageThemes.byId(themeId)
        val new = PageThemes.byId(newId)
        // Só troca a cor do texto se ela ainda for a sugerida pelo tema anterior.
        if (fontColor == old.text.toArgb()) fontColor = new.text.toArgb()
        themeId = newId
    }

    fun addTag(tag: String) {
        if (tag.isNotBlank() && tag !in tags) tags.add(tag)
    }

    fun update(item: PageItem) {
        val i = items.indexOfFirst { it.id == item.id }
        if (i >= 0) items[i] = item
    }
}
