@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)

package com.diario.pastel.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.material.icons.rounded.VerticalAlignCenter
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.diario.pastel.DiaryViewModel
import com.diario.pastel.data.Moods
import com.diario.pastel.data.PageItem
import com.diario.pastel.data.moodOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt
import kotlin.random.Random

private enum class Panel { None, Theme, Stickers, Font }

@Composable
fun EditorScreen(entryId: Long, vm: DiaryViewModel, onClose: () -> Unit) {
    val state = remember { EditorState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }

    var loaded by remember { mutableStateOf(false) }
    var initialSignature by remember { mutableStateOf("") }
    var panel by remember { mutableStateOf(Panel.None) }
    var selectedItem by remember { mutableStateOf<String?>(null) }
    var showDiscard by remember { mutableStateOf(false) }
    var showDate by remember { mutableStateOf(false) }

    LaunchedEffect(entryId) {
        if (entryId > 0) vm.get(entryId)?.let { state.load(it) }
        initialSignature = state.signature()
        loaded = true
    }

    val dirty = loaded && state.signature() != initialSignature

    fun save() {
        if (state.isBlank) { onClose(); return }
        scope.launch {
            vm.save(state.toEntry())
            onClose()
        }
    }

    BackHandler {
        when {
            panel != Panel.None -> panel = Panel.None
            dirty -> showDiscard = true
            else -> onClose()
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val path = withContext(Dispatchers.IO) { copyImage(context, uri) }
            if (path != null) {
                val item = PageItem(kind = "image", ref = path, x = 0.5f, y = 0.35f, scale = 1.4f)
                state.items.add(item)
                selectedItem = item.id
            }
        }
    }

    fun addSticker(kind: String, ref: String) {
        val r = Random.Default
        val item = PageItem(
            kind = kind, ref = ref,
            x = 0.5f + (r.nextFloat() - .5f) * .3f,
            y = 0.4f + (r.nextFloat() - .5f) * .3f,
            rotation = (r.nextFloat() - .5f) * 16f,
        )
        state.items.add(item)
        selectedItem = item.id
    }

    fun insertTag() {
        val t = state.text
        val sel = t.selection
        val before = t.text.substring(0, sel.min)
        val after = t.text.substring(sel.max)
        val needSpace = before.isNotEmpty() && !before.last().isWhitespace()
        val insertion = (if (needSpace) " " else "") + "#"
        state.text = TextFieldValue(before + insertion + after, TextRange(before.length + insertion.length))
        panel = Panel.None
        selectedItem = null
        focusRequester.requestFocus()
        keyboard?.show()
    }

    val theme = PageThemes.byId(state.themeId)

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        EditorTopBar(state, onBack = { if (dirty) showDiscard = true else onClose() }, onSave = ::save, onDate = { showDate = true })

        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
                .clip(RoundedCornerShape(22.dp))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp)),
        ) {
            Canvas(Modifier.fillMaxSize()) { drawPage(theme.id, preview = false) }

            val ins = theme.inset
            BoxWithConstraints(
                Modifier.fillMaxSize().padding(start = ins.l.dp, top = ins.t.dp, end = ins.r.dp, bottom = ins.b.dp),
            ) {
                val minH = maxHeight
                val color = Color(state.fontColor)
                val style = TextStyle(
                    color = color,
                    fontSize = state.fontSize.sp,
                    lineHeight = (state.fontSize * 1.55f).sp,
                    fontFamily = FontOptions[state.fontFamily.coerceIn(0, FontOptions.lastIndex)].second,
                    fontWeight = if (state.bold) FontWeight.Bold else FontWeight.Normal,
                    fontStyle = if (state.italic) FontStyle.Italic else FontStyle.Normal,
                    textAlign = when (state.hAlign) { 1 -> TextAlign.Center; 2 -> TextAlign.End; else -> TextAlign.Start },
                )
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = minH)
                        .verticalScroll(rememberScrollState())
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            focusRequester.requestFocus(); keyboard?.show()
                        },
                    verticalArrangement = when (state.vAlign) {
                        1 -> Arrangement.Center
                        2 -> Arrangement.Bottom
                        else -> Arrangement.Top
                    },
                ) {
                    BasicTextField(
                        value = state.text,
                        onValueChange = { state.text = it },
                        textStyle = style,
                        cursorBrush = SolidColor(color),
                        visualTransformation = remember(theme.id) { TagHighlight(if (theme.id == 12) Color(0xFFFFD6EC) else Color(0xFF8A62D6)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .onFocusChanged { if (it.isFocused) selectedItem = null },
                        decorationBox = { inner ->
                            Box(Modifier.fillMaxWidth()) {
                                if (state.text.text.isEmpty()) {
                                    Text("Querido diário…", style = style.copy(color = color.copy(alpha = .4f)))
                                }
                                inner()
                            }
                        },
                    )
                }
            }

            PageItemsLayer(
                items = state.items,
                selectedId = selectedItem,
                onSelect = { selectedItem = it },
                onUpdate = { state.update(it) },
                onDelete = { id -> state.items.removeAll { it.id == id }; selectedItem = null },
            )
        }

        AnimatedVisibility(
            visible = panel != Panel.None,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                shadowElevation = 6.dp,
                modifier = Modifier.padding(top = 8.dp),
            ) {
                when (panel) {
                    Panel.Theme -> ThemePanel(state.themeId) { state.changeTheme(it.id) }
                    Panel.Stickers -> StickerPanel(
                        onSticker = { addSticker("sticker", it) },
                        onEmoji = { addSticker("emoji", it) },
                    )
                    Panel.Font -> FontPanel(state)
                    Panel.None -> {}
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 10.dp,
            shape = RoundedCornerShape(topStart = if (panel == Panel.None) 24.dp else 0.dp, topEnd = if (panel == Panel.None) 24.dp else 0.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp)) {
                ToolButton(Icons.Rounded.Palette, "Tema", panel == Panel.Theme, Modifier.weight(1f)) {
                    panel = if (panel == Panel.Theme) Panel.None else Panel.Theme
                }
                ToolButton(Icons.Rounded.Image, "Imagem", false, Modifier.weight(1f)) {
                    imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
                ToolButton(Icons.Rounded.EmojiEmotions, "Adesivos", panel == Panel.Stickers, Modifier.weight(1f)) {
                    panel = if (panel == Panel.Stickers) Panel.None else Panel.Stickers
                }
                ToolButton(Icons.Rounded.TextFields, "Fonte", panel == Panel.Font, Modifier.weight(1f)) {
                    panel = if (panel == Panel.Font) Panel.None else Panel.Font
                }
                ToolButton(Icons.Rounded.Tag, "Tag", false, Modifier.weight(1f)) { insertTag() }
            }
        }
    }

    if (showDiscard) {
        AlertDialog(
            onDismissRequest = { showDiscard = false },
            title = { Text("Sair sem salvar?") },
            text = { Text("As alterações deste registro serão perdidas.") },
            confirmButton = { TextButton(onClick = { showDiscard = false; save() }) { Text("Salvar") } },
            dismissButton = {
                Row {
                    TextButton(onClick = { showDiscard = false }) { Text("Continuar editando") }
                    TextButton(onClick = { showDiscard = false; onClose() }) { Text("Descartar") }
                }
            },
        )
    }

    if (showDate) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = pickerMillisFor(state.createdAt))
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    picker.selectedDateMillis?.let { state.createdAt = mergePickedDate(state.createdAt, it) }
                    showDate = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDate = false }) { Text("Cancelar") } },
        ) { DatePicker(state = picker) }
    }
}

// ───────────────────────────── topo: título, salvar e humor ─────────────────────────────

@Composable
private fun EditorTopBar(state: EditorState, onBack: () -> Unit, onSave: () -> Unit, onDate: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 12.dp, top = 6.dp, bottom = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        androidx.compose.material3.IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
        }
        Column(Modifier.weight(1f).padding(top = 8.dp, end = 8.dp)) {
            Text(
                fmt("EEEE, d 'de' MMMM", state.createdAt).capitalizeFirst(),
                fontSize = 13.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onDate),
            )
            BasicTextField(
                value = state.title,
                onValueChange = { state.title = it },
                singleLine = true,
                textStyle = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                decorationBox = { inner ->
                    Box {
                        if (state.title.isEmpty()) {
                            Text(
                                "Título do dia",
                                fontSize = 24.sp, fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = .3f),
                            )
                        }
                        inner()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Button(onClick = onSave, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Salvar", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            MoodPicker(state.mood) { state.mood = it }
        }
    }
}

@Composable
private fun MoodPicker(selected: Int, onSelect: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Surface(
            onClick = { open = true },
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
            Row(Modifier.padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(moodOf(selected)?.emoji ?: "🙂", fontSize = 22.sp)
                Icon(Icons.Rounded.ArrowDropDown, contentDescription = "Escolher humor")
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Como você está?", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(moodOf(selected)?.label ?: "", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                for (row in 0 until 2) {
                    Row {
                        for (col in 0 until 5) {
                            val i = row * 5 + col
                            Box(
                                Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(if (i == selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                    .clickable { onSelect(i); open = false },
                                contentAlignment = Alignment.Center,
                            ) { Text(Moods[i].emoji, fontSize = 26.sp) }
                        }
                    }
                }
            }
        }
    }
}

// ───────────────────────────── barra de ferramentas ─────────────────────────────

@Composable
private fun ToolButton(icon: ImageVector, label: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = label, tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
        Text(label, fontSize = 11.sp, color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

// ───────────────────────────── painel: temas de página ─────────────────────────────

@Composable
private fun ThemePanel(selected: Int, onPick: (PageTheme) -> Unit) {
    var category by remember { mutableStateOf(PageThemes.byId(selected).category) }
    Column(Modifier.padding(top = 10.dp)) {
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PageThemes.categories.forEach { c ->
                FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
            }
        }
        LazyRow(
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(PageThemes.all.filter { it.category == category }, key = { it.id }) { t ->
                val isSel = t.id == selected
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { onPick(t) },
                ) {
                    Box(
                        Modifier
                            .size(width = 66.dp, height = 88.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                if (isSel) 3.dp else 1.dp,
                                if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                RoundedCornerShape(12.dp),
                            ),
                    ) { Canvas(Modifier.fillMaxSize()) { drawPage(t.id, preview = true) } }
                    Text(t.name, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

// ───────────────────────────── painel: adesivos ─────────────────────────────

@Composable
private fun StickerPanel(onSticker: (String) -> Unit, onEmoji: (String) -> Unit) {
    var tab by remember { mutableStateOf(0) }
    Column(Modifier.padding(top = 10.dp)) {
        Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("Desenhados") })
            FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("Emojis") })
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(64.dp),
            modifier = Modifier.height(200.dp).padding(horizontal = 12.dp),
            contentPadding = PaddingValues(vertical = 8.dp),
        ) {
            if (tab == 0) {
                items(Stickers.all, key = { it.id }) { s ->
                    Box(
                        Modifier.padding(4.dp).aspectRatio(1f).clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onSticker(s.id) }.padding(8.dp),
                    ) { Canvas(Modifier.fillMaxSize()) { s.draw(this) } }
                }
            } else {
                items(Stickers.emojis, key = { it }) { e ->
                    Box(
                        Modifier.padding(4.dp).aspectRatio(1f).clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onEmoji(e) },
                        contentAlignment = Alignment.Center,
                    ) { Text(e, fontSize = 30.sp) }
                }
            }
        }
    }
}

// ───────────────────────────── painel: fonte ─────────────────────────────

@Composable
private fun FontPanel(state: EditorState) {
    Column(
        Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SectionLabel("COR")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 2.dp)) {
            items(TextColors) { c ->
                val sel = state.fontColor == c
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(Color(c))
                        .border(if (sel) 3.dp else 1.dp, if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                        .clickable { state.fontColor = c },
                )
            }
        }

        SectionLabel("TAMANHO · ${state.fontSize}")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("A", fontSize = 12.sp)
            Slider(
                value = state.fontSize.toFloat(),
                onValueChange = { state.fontSize = it.roundToInt() },
                valueRange = 12f..36f,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            )
            Text("A", fontSize = 26.sp)
        }

        SectionLabel("ESTILO")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FontOptions.forEachIndexed { i, (name, family) ->
                FilterChip(
                    selected = state.fontFamily == i,
                    onClick = { state.fontFamily = i },
                    label = { Text(name, fontFamily = family) },
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalIconToggleButton(checked = state.bold, onCheckedChange = { state.bold = it }) {
                Icon(Icons.Rounded.FormatBold, contentDescription = "Negrito")
            }
            FilledTonalIconToggleButton(checked = state.italic, onCheckedChange = { state.italic = it }) {
                Icon(Icons.Rounded.FormatItalic, contentDescription = "Itálico")
            }
        }

        SectionLabel("POSIÇÃO DO TEXTO")
        Row(verticalAlignment = Alignment.CenterVertically) {
            val h = listOf(Icons.Rounded.FormatAlignLeft, Icons.Rounded.FormatAlignCenter, Icons.Rounded.FormatAlignRight)
            val hNames = listOf("Esquerda", "Centralizado", "Direita")
            h.forEachIndexed { i, icon ->
                FilledTonalIconToggleButton(checked = state.hAlign == i, onCheckedChange = { state.hAlign = i }) {
                    Icon(icon, contentDescription = hNames[i])
                }
            }
            Spacer(Modifier.width(18.dp))
            val v = listOf(Icons.Rounded.VerticalAlignTop, Icons.Rounded.VerticalAlignCenter, Icons.Rounded.VerticalAlignBottom)
            val vNames = listOf("Mais acima", "Ao centro", "Mais abaixo")
            v.forEachIndexed { i, icon ->
                FilledTonalIconToggleButton(checked = state.vAlign == i, onCheckedChange = { state.vAlign = i }) {
                    Icon(icon, contentDescription = vNames[i])
                }
            }
        }
    }
}

// ───────────────────────────── tags e imagens ─────────────────────────────

/** Pinta de destaque tudo que começa com # enquanto a pessoa digita. */
private class TagHighlight(private val color: Color) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val styled = buildAnnotatedString {
            append(text.text)
            TagRegex.findAll(text.text).forEach {
                addStyle(SpanStyle(color = color, fontWeight = FontWeight.Bold), it.range.first, it.range.last + 1)
            }
            // um "#" solto, recém-digitado, também fica destacado
            Regex("#(?![\\p{L}])").findAll(text.text).forEach {
                addStyle(SpanStyle(color = color, fontWeight = FontWeight.Bold), it.range.first, it.range.last + 1)
            }
        }
        return TransformedText(styled, OffsetMapping.Identity)
    }
}

/** Copia a foto escolhida para o armazenamento do app (reduzida), para continuar existindo depois. */
private fun copyImage(context: Context, uri: Uri): String? = runCatching {
    val dir = File(context.filesDir, "images").apply { mkdirs() }
    val out = File(dir, "${UUID.randomUUID()}.jpg")
    if (Build.VERSION.SDK_INT >= 28) {
        val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            val longest = maxOf(info.size.width, info.size.height)
            if (longest > 1600) {
                val f = 1600f / longest
                decoder.setTargetSize((info.size.width * f).roundToInt(), (info.size.height * f).roundToInt())
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        out.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it) }
    } else {
        context.contentResolver.openInputStream(uri)?.use { input -> out.outputStream().use { input.copyTo(it) } }
    }
    out.absolutePath
}.getOrNull()
