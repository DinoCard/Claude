@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class, ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)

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
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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

private enum class Panel { None, Theme, Stickers, Font, Lists }

@Composable
fun EditorScreen(entryId: Long, vm: DiaryViewModel, onClose: () -> Unit, startDay: Long = -1L) {
    val state = remember { EditorState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }

    var loaded by remember { mutableStateOf(false) }
    var initialSignature by remember { mutableStateOf("") }
    var panel by remember { mutableStateOf(Panel.None) }
    var selectedItem by remember { mutableStateOf<String?>(null) }
    var addingTag by remember { mutableStateOf(false) }
    var showDiscard by remember { mutableStateOf(false) }
    var showDate by remember { mutableStateOf(false) }

    LaunchedEffect(entryId) {
        if (entryId > 0) vm.get(entryId)?.let { state.load(it) }
        else if (startDay >= 0) {
            state.createdAt = java.time.LocalDate.ofEpochDay(startDay).atTime(java.time.LocalTime.now())
                .atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        }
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
        selectedItem = null
    }

    val theme = PageThemes.byId(state.themeId)

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        EditorTopBar(
            state,
            onBack = { if (dirty) showDiscard = true else onClose() },
            onSave = ::save,
            onDate = { showDate = true },
        )

        Box(Modifier.weight(1f).fillMaxWidth()) {
            // ── a folha ─────────────────────────────────────────────
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(start = 12.dp, end = 12.dp, bottom = 6.dp)
                    .shadow(10.dp, RoundedCornerShape(28.dp)),
            ) {
                Canvas(Modifier.fillMaxSize()) { drawPage(theme.id, preview = false) }

                val ins = theme.inset
                Column(
                    Modifier.fillMaxSize()
                        .padding(start = ins.l.dp, top = ins.t.dp, end = ins.r.dp, bottom = ins.b.dp),
                ) {
                    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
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
                            val bringIntoView = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
                            var layout by remember { mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }
                            val imeUp = androidx.compose.foundation.layout.WindowInsets.isImeVisible
                            val lineH = with(androidx.compose.ui.platform.LocalDensity.current) { (state.fontSize * 1.55f).sp.toPx() }
                            androidx.compose.runtime.LaunchedEffect(state.text.selection, state.text.text, layout, imeUp) {
                                val l = layout ?: return@LaunchedEffect
                                val pos = state.text.selection.end.coerceIn(0, l.layoutInput.text.length)
                                val r = l.getCursorRect(pos)
                                bringIntoView.bringIntoView(androidx.compose.ui.geometry.Rect(r.left, r.top - lineH * .5f, r.right + 1f, r.bottom + lineH * 1.5f))
                            }
                            BasicTextField(
                                value = state.text,
                                onTextLayout = { layout = it },
                                onValueChange = { state.text = continueList(state.text, it) },
                                textStyle = style,
                                cursorBrush = SolidColor(color),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                                    .bringIntoViewRequester(bringIntoView)
                                    .onFocusChanged { if (it.isFocused) selectedItem = null },
                                decorationBox = { inner ->
                                    Box(Modifier.fillMaxWidth()) {
                                        if (state.text.text.isEmpty()) {
                                            Text("Escreva mais aqui…", style = style.copy(color = color.copy(alpha = .4f)))
                                        }
                                        inner()
                                    }
                                },
                            )
                        }
                    }

                    TagStrip(
                        tags = state.tags,
                        adding = addingTag,
                        color = theme.text,
                        onRemove = { state.tags.remove(it) },
                        onCommit = { state.addTag(it); addingTag = false },
                        onCancel = { addingTag = false },
                    )
                    Spacer(Modifier.height(78.dp)) // espaço para a barra flutuante
                }

                PageItemsLayer(
                    items = state.items,
                    selectedId = selectedItem,
                    onSelect = { selectedItem = it },
                    onUpdate = { state.update(it) },
                    onDelete = { id -> state.items.removeAll { it.id == id }; selectedItem = null },
                )
            }

            // ── painéis e barra de ferramentas flutuantes ───────────
            Column(Modifier.align(Alignment.BottomCenter)) {
                if (panel != Panel.None) {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(28.dp),
                        shadowElevation = 14.dp,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    ) {
                        when (panel) {
                            Panel.Theme -> ThemePanel(state.themeId) { state.changeTheme(it.id) }
                            Panel.Stickers -> StickerPanel(
                                onSticker = { addSticker("sticker", it) },
                                onEmoji = { addSticker("emoji", it) },
                            )
                            Panel.Font -> FontPanel(state)
                            Panel.Lists -> ListPanel { st -> state.text = applyListStyle(state.text, st); panel = Panel.None; focusRequester.requestFocus() }
                            Panel.None -> {}
                        }
                    }
                }
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(30.dp),
                    shadowElevation = 14.dp,
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp).fillMaxWidth(),
                ) {
                    Row(
                        Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        ToolIcon(Icons.Rounded.Palette, "Tema da página", panel == Panel.Theme) {
                            panel = if (panel == Panel.Theme) Panel.None else Panel.Theme
                        }
                        ToolIcon(Icons.AutoMirrored.Rounded.FormatListBulleted, "Lista", panel == Panel.Lists) {
                            panel = if (panel == Panel.Lists) Panel.None else Panel.Lists
                        }
                        ToolIcon(Icons.Rounded.Image, "Inserir imagem", false) {
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        ToolIcon(Icons.Rounded.EmojiEmotions, "Adesivos", panel == Panel.Stickers) {
                            panel = if (panel == Panel.Stickers) Panel.None else Panel.Stickers
                        }
                        ToolIcon(Icons.Rounded.TextFields, "Fonte", panel == Panel.Font) {
                            panel = if (panel == Panel.Font) Panel.None else Panel.Font
                        }
                        ToolIcon(Icons.Rounded.Tag, "Criar tag", addingTag) {
                            panel = Panel.None
                            selectedItem = null
                            addingTag = true
                        }
                    }
                }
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

// ───────────────────────────── topo: data, título, salvar e humor ─────────────────────────────

@Composable
private fun EditorTopBar(state: EditorState, onBack: () -> Unit, onSave: () -> Unit, onDate: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 4.dp, bottom = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
        }
        Column(Modifier.weight(1f).padding(top = 6.dp, end = 8.dp)) {
            Row(
                Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onDate),
                verticalAlignment = Alignment.Bottom,
            ) {
                DayNumeral(state.createdAt, MoodColors[state.mood.coerceIn(0, MoodColors.lastIndex)], fontSize = 34)
                Text(
                    "  " + fmt("MMM. yyyy", state.createdAt).replace("..", "."),
                    fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 5.dp),
                )
                Icon(
                    Icons.Rounded.ArrowDropDown, contentDescription = "Mudar data",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 2.dp),
                )
            }
            BasicTextField(
                value = state.title,
                onValueChange = { state.title = it },
                singleLine = true,
                textStyle = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Ink),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                decorationBox = { inner ->
                    Box(Modifier.padding(top = 6.dp)) {
                        if (state.title.isEmpty()) {
                            Text("Título do dia", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Ink.copy(alpha = .28f))
                        }
                        inner()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Button(onClick = onSave, shape = CircleShape, contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Salvar", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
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
            shape = CircleShape,
            color = Color.White.copy(alpha = .9f),
            border = BorderStroke(1.dp, Color.White),
            shadowElevation = 3.dp,
        ) {
            Row(Modifier.padding(start = 6.dp, end = 4.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                MoodFace(selected, 34.dp)
                Icon(Icons.Rounded.ArrowDropDown, contentDescription = "Escolher humor", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            shape = RoundedCornerShape(26.dp),
            containerColor = Color.White,
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Como está o seu dia?", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Ink)
                Text(
                    moodOf(selected)?.label ?: "",
                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(10.dp))
                for (row in 0 until 2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (col in 0 until 5) {
                            val i = row * 5 + col
                            Box(
                                Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (i == selected) Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                        else Modifier
                                    )
                                    .clickable { onSelect(i); open = false },
                                contentAlignment = Alignment.Center,
                            ) { MoodFace(i, 40.dp) }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
    }
}

// ───────────────────────────── tags em chips ─────────────────────────────

@Composable
private fun TagStrip(
    tags: List<String>,
    adding: Boolean,
    color: Color,
    onRemove: (String) -> Unit,
    onCommit: (String) -> Unit,
    onCancel: () -> Unit,
) {
    if (tags.isEmpty() && !adding) return
    FlowRow(
        Modifier.fillMaxWidth().padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        tags.forEach { TagChip(it, color) { onRemove(it) } }
        if (adding) TagInput(color, onCommit, onCancel)
    }
}

@Composable
private fun TagChip(tag: String, color: Color, onRemove: () -> Unit) {
    Box {
        Text(
            "# $tag",
            fontSize = 16.sp, color = color,
            modifier = Modifier
                .padding(top = 9.dp, start = 9.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = .13f))
                .padding(horizontal = 16.dp, vertical = 9.dp),
        )
        Box(
            Modifier
                .align(Alignment.TopStart)
                .size(20.dp)
                .clip(CircleShape)
                .background(Color(0xFFE5484D))
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Close, contentDescription = "Remover tag $tag", tint = Color.White, modifier = Modifier.size(14.dp))
        }
    }
}

/** Chip de borda tracejada: "# |" — digite o nome e confirme com Ok, espaço ou vírgula. */
@Composable
private fun TagInput(color: Color, onCommit: (String) -> Unit, onCancel: () -> Unit) {
    var value by remember { mutableStateOf("") }
    var hadFocus by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) { focus.requestFocus(); keyboard?.show() }

    fun commit() {
        val t = value.trim().lowercase()
        if (t.isEmpty()) onCancel() else onCommit(t)
    }

    Row(
        Modifier
            .padding(top = 9.dp)
            .drawBehind {
                drawRoundRect(
                    color.copy(alpha = .6f),
                    cornerRadius = CornerRadius(12.dp.toPx()),
                    style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f))),
                )
            }
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("#", fontSize = 16.sp, color = color)
        Spacer(Modifier.width(6.dp))
        BasicTextField(
            value = value,
            onValueChange = { v ->
                val ended = v.lastOrNull()?.let { it == ' ' || it == ',' || it == '\n' } == true
                val clean = v.filter { it.isLetterOrDigit() || it == '_' }.take(24)
                if (ended && clean.isNotEmpty()) onCommit(clean.lowercase()) else value = clean
            },
            singleLine = true,
            textStyle = TextStyle(fontSize = 16.sp, color = color),
            cursorBrush = SolidColor(color),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { commit() }),
            modifier = Modifier
                .widthIn(min = 56.dp, max = 180.dp)
                .width(IntrinsicSize.Min)
                .focusRequester(focus)
                .onFocusChanged {
                    if (hadFocus && !it.isFocused) commit()
                    hadFocus = it.isFocused
                },
        )
    }
}

// ───────────────────────────── barra de ferramentas ─────────────────────────────

@Composable
private fun ToolIcon(icon: ImageVector, description: String, active: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(50.dp)
            .clip(CircleShape)
            .background(if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon, contentDescription = description, modifier = Modifier.size(26.dp),
            tint = if (active) MaterialTheme.colorScheme.primary else Ink,
        )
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
    Column(Modifier.padding(top = 14.dp)) {
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PageThemes.categories.forEach { c ->
                FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
            }
        }
        LazyRow(
            contentPadding = PaddingValues(14.dp),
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
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                if (isSel) 3.dp else 1.dp,
                                if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(14.dp),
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
    val tabs = Stickers.categories + "Emojis"
    var tab by remember { mutableStateOf(0) }
    Column(Modifier.padding(top = 14.dp)) {
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            tabs.forEachIndexed { i, name -> FilterChip(selected = tab == i, onClick = { tab = i }, label = { Text(name) }) }
        }
        val list = if (tab < Stickers.categories.size) Stickers.all.filter { it.category == tabs[tab] } else emptyList()
        LazyVerticalGrid(
            columns = GridCells.Adaptive(68.dp),
            modifier = Modifier.height(260.dp).padding(horizontal = 14.dp),
            contentPadding = PaddingValues(vertical = 8.dp),
        ) {
            if (tab < Stickers.categories.size) {
                items(list, key = { it.id }) { s ->
                    Box(
                        Modifier.padding(4.dp).aspectRatio(1f).clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onSticker(s.id) }.padding(8.dp),
                    ) { Canvas(Modifier.fillMaxSize()) { s.draw(this) } }
                }
            } else {
                items(Stickers.emojis, key = { it }) { e ->
                    Box(
                        Modifier.padding(4.dp).aspectRatio(1f).clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onEmoji(e) },
                        contentAlignment = Alignment.Center,
                    ) { Text(e, fontSize = 30.sp) }
                }
            }
        }
    }
}

// ───────────────────────────── painel: listas ─────────────────────────────

@Composable
private fun ListPanel(onPick: (ListStyle) -> Unit) {
    Column(Modifier.padding(16.dp)) {
        Text("Lista", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Ink, modifier = Modifier.padding(bottom = 8.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.height(250.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(ListStyles, key = { it.id }) { st ->
                Column(
                    Modifier.clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { onPick(st) }.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    for (n in 1..3) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(st.marker ?: "$n", fontSize = 15.sp, color = Ink, modifier = Modifier.width(24.dp))
                            Box(Modifier.height(5.dp).weight(1f).clip(CircleShape).background(MaterialTheme.colorScheme.outlineVariant))
                        }
                    }
                }
            }
        }
    }
}

// ───────────────────────────── painel: fonte ─────────────────────────────

@Composable
private fun FontPanel(state: EditorState) {
    Column(
        Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()).padding(16.dp),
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
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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

// ───────────────────────────── imagens ─────────────────────────────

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
