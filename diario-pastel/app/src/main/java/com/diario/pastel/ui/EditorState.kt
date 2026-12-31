package com.diario.pastel.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.diario.pastel.R
import androidx.compose.ui.text.input.TextFieldValue
import com.diario.pastel.data.DiaryEntry
import com.diario.pastel.data.PageItem
import com.diario.pastel.data.PageItemCodec
import com.diario.pastel.data.tagList

private fun ff(res: Int) = FontFamily(Font(res))

val FontOptions: List<Pair<String, FontFamily>> = listOf(
    // as 5 primeiras mantêm a ordem antiga (registros salvos usam o índice)
    "Padrão" to FontFamily.Default,
    "Serifada" to FontFamily.Serif,
    "Cursiva" to FontFamily.Cursive,
    "Máquina" to FontFamily.Monospace,
    "Limpa" to FontFamily.SansSerif,
    "Dancing Script" to ff(R.font.dancing_script),
    "Pacifico" to ff(R.font.pacifico),
    "Lobster" to ff(R.font.lobster),
    "Caveat" to ff(R.font.caveat),
    "Great Vibes" to ff(R.font.great_vibes),
    "Sacramento" to ff(R.font.sacramento),
    "Courgette" to ff(R.font.courgette),
    "Kaushan" to ff(R.font.kaushan),
    "Indie Flower" to ff(R.font.indie_flower),
    "Patrick Hand" to ff(R.font.patrick_hand),
    "Handlee" to ff(R.font.handlee),
    "Shadows" to ff(R.font.shadows),
    "Gloria" to ff(R.font.gloria),
    "Amatic" to ff(R.font.amatic_bold),
    "Playfair" to ff(R.font.playfair),
    "Cardo" to ff(R.font.cardo),
    "Abril" to ff(R.font.abril_fatface),
    "Cutive Mono" to ff(R.font.cutive_mono),
    "Bebas Neue" to ff(R.font.bebas_neue),
    "League Gothic" to ff(R.font.league_gothic),
    "Quicksand" to ff(R.font.quicksand),
    "Comfortaa" to ff(R.font.comfortaa),
    "Fredoka" to ff(R.font.fredoka),
    "Nunito" to ff(R.font.nunito),
    "Josefin" to ff(R.font.josefin),
)

val TextColors: List<Int> = listOf(
    0xFF2E3B4E, 0xFF000000, 0xFF5E6B7A, 0xFF8E9BAA, 0xFF6E0F1A, 0xFF9C1C5A, 0xFFD6457A, 0xFFFF6FA5,
    0xFFD9534F, 0xFFE8833A, 0xFFF2B134, 0xFFC99A00, 0xFF7CB342, 0xFF2E7D32, 0xFF3E9B6B, 0xFF26A69A,
    0xFF4F7CAC, 0xFF1F4E79, 0xFF3F7FD0, 0xFF4FC3F7, 0xFF7B5CC9, 0xFF5E2C91, 0xFF6B4A2B, 0xFFF3C6B8,
    0xFFE6EEF7, 0xFFFFFFFF,
).map { it.toInt() }

/** Tudo o que está sendo editado na página do dia. */
class EditorState {
    var id by mutableLongStateOf(0L)
    var title by mutableStateOf("")
    var text by mutableStateOf(TextFieldValue(""))
    var mood by mutableIntStateOf(1)
    var themeId by mutableIntStateOf(0)
    var fontColor by mutableIntStateOf(0xFF2E3B4E.toInt())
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
