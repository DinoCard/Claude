@file:OptIn(ExperimentalMaterial3Api::class)

package com.diario.pastel.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.diario.pastel.DiaryViewModel
import com.diario.pastel.data.DiaryEntry
import com.diario.pastel.data.Moods
import com.diario.pastel.data.tagList
import java.util.Calendar

private fun greeting(): String {
    val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        h < 12 -> "Bom dia"
        h < 18 -> "Boa tarde"
        else -> "Boa noite"
    }
}

@Composable
fun HomeScreen(
    vm: DiaryViewModel,
    onNew: () -> Unit,
    onOpen: (Long) -> Unit,
    onSearch: () -> Unit,
    onStats: () -> Unit,
) {
    val state by vm.entries.collectAsStateWithLifecycle()
    val entries = state ?: emptyList()
    var tagFilter by remember { mutableStateOf<String?>(null) }
    var favOnly by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<DiaryEntry?>(null) }

    val allTags = remember(entries) {
        entries.flatMap { it.tagList() }.groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }.map { it.key }
    }
    val shown = remember(entries, tagFilter, favOnly) {
        entries.filter { (tagFilter == null || tagFilter in it.tagList()) && (!favOnly || it.favorite) }
    }
    val groups = remember(shown) {
        shown.groupBy { fmt("MMMM 'de' yyyy", it.createdAt).capitalizeFirst() }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 150.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Box(Modifier.fillMaxWidth()) {
                    HeaderIllustration()
                    Column(Modifier.statusBarsPadding().padding(start = 20.dp, top = 64.dp)) {
                        Text(greeting(), fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Meu Diário", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                        Text(
                            fmt("EEEE, d 'de' MMMM", System.currentTimeMillis()).capitalizeFirst(),
                            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (state != null && entries.isNotEmpty()) {
                item { SummaryRow(entries) }
            }

            if (allTags.isNotEmpty()) {
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item { TagFilterChip("Tudo", tagFilter == null) { tagFilter = null } }
                        items(allTags, key = { it }) { tag ->
                            TagFilterChip("# $tag", tagFilter == tag) { tagFilter = if (tagFilter == tag) null else tag }
                        }
                    }
                }
            }

            if (state != null && shown.isEmpty()) {
                item { EmptyState(filtered = tagFilter != null || favOnly) }
            }

            groups.forEach { (month, list) ->
                item(key = "h-$month") {
                    Text(
                        month,
                        fontWeight = FontWeight.Bold, fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 22.dp, top = 6.dp),
                    )
                }
                items(list, key = { it.id }) { entry ->
                    val dismissState = rememberSwipeToDismissBoxState(
                        confirmValueChange = { value ->
                            if (value == SwipeToDismissBoxValue.EndToStart) toDelete = entry
                            false // o cartão volta; a exclusão só acontece após confirmar
                        },
                    )
                    SwipeToDismissBox(
                        state = dismissState,
                        enableDismissFromStartToEnd = false,
                        modifier = Modifier.padding(horizontal = 16.dp),
                        backgroundContent = {
                            Box(
                                Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp))
                                    .background(Color(0xFFFFC9D4)).padding(end = 24.dp),
                                contentAlignment = Alignment.CenterEnd,
                            ) { Icon(Icons.Rounded.Delete, contentDescription = "Excluir", tint = Color(0xFFB4234B)) }
                        },
                    ) {
                        EntryCard(
                            entry = entry,
                            onClick = { onOpen(entry.id) },
                            onFavorite = { vm.toggleFavorite(entry) },
                        )
                    }
                }
            }
        }

        // lupa sempre visível no topo
        Row(Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp)) {
            RoundAction(Icons.Rounded.Search, "Buscar", size = 44, onClick = onSearch)
        }

        // barra flutuante de baixo: estatísticas · novo registro · favoritos
        Row(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(30.dp),
        ) {
            RoundAction(Icons.Rounded.BarChart, "Estatísticas", onClick = onStats)
            Box(
                Modifier.size(70.dp).clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFF9B7EDE), Color(0xFFF08DB0))))
                    .clickable(onClick = onNew),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Add, contentDescription = "Escrever", tint = Color.White, modifier = Modifier.size(34.dp)) }
            RoundAction(
                if (favOnly) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                "Favoritos",
                tint = if (favOnly) Color(0xFFE5688F) else MaterialTheme.colorScheme.onSurfaceVariant,
                onClick = { favOnly = !favOnly },
            )
        }
    }

    toDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Excluir registro?") },
            text = { Text("“${entry.title.ifBlank { "Sem título" }}” será apagado para sempre.") },
            confirmButton = {
                TextButton(onClick = { vm.delete(entry); toDelete = null }) { Text("Excluir") }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun RoundAction(
    icon: ImageVector,
    description: String,
    size: Int = 54,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.White.copy(alpha = .85f),
        border = BorderStroke(1.dp, Color.White),
        shadowElevation = 3.dp,
        modifier = Modifier.size(size.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description, tint = tint)
        }
    }
}

@Composable
private fun TagFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = .75f),
        border = BorderStroke(1.dp, if (selected) Color.Transparent else Color.White),
    ) {
        Text(
            label,
            fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else Ink,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun SummaryRow(entries: List<DiaryEntry>) {
    val streak = currentStreak(entries)
    val topMood = entries.groupingBy { it.mood }.eachCount().maxByOrNull { it.value }?.key
    Row(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        StatPill(Modifier.weight(1f), "$streak", if (streak == 1) "dia seguido" else "dias seguidos") {
            Icon(Icons.Rounded.LocalFireDepartment, null, tint = Color(0xFFFF9F68))
        }
        StatPill(Modifier.weight(1f), "${entries.size}", "registros") {
            Icon(Icons.Rounded.AutoStories, null, tint = Color(0xFF9B7EDE))
        }
        StatPill(Modifier.weight(1f), Moods.getOrNull(topMood ?: -1)?.label ?: "—", "humor mais comum") {
            MoodFace(topMood ?: 1, 26.dp)
        }
    }
}

@Composable
private fun StatPill(modifier: Modifier, value: String, label: String, icon: @Composable () -> Unit) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = Color.White.copy(alpha = .78f),
        border = BorderStroke(1.dp, Color.White),
    ) {
        Column(Modifier.padding(vertical = 12.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) { icon() }
            Text(value, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Ink, maxLines = 1)
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun EmptyState(filtered: Boolean) {
    val inf = rememberInfiniteTransition(label = "bounce")
    val dy by inf.animateFloat(
        -8f, 8f,
        infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dy",
    )
    Column(
        Modifier.fillMaxWidth().padding(vertical = 40.dp, horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(104.dp).offset(y = dy.dp).clip(CircleShape).background(Color.White.copy(alpha = .7f)),
            contentAlignment = Alignment.Center,
        ) { MoodFace(1, 64.dp) }
        Spacer(Modifier.height(16.dp))
        Text(
            if (filtered) "Nada por aqui" else "Seu diário está esperando",
            fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Ink,
        )
        Text(
            if (filtered) "Nenhum registro combina com o filtro escolhido."
            else "Toque no + para registrar o seu dia.",
            fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}
