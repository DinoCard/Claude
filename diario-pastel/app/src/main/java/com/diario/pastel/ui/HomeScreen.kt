@file:OptIn(ExperimentalMaterial3Api::class)

package com.diario.pastel.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.diario.pastel.DiaryViewModel
import com.diario.pastel.data.DiaryEntry
import com.diario.pastel.data.Moods
import com.diario.pastel.data.tagList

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
    var toDelete by remember { mutableStateOf<DiaryEntry?>(null) }

    val allTags = remember(entries) {
        entries.flatMap { it.tagList() }.groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }.map { it.key }
    }
    val shown = remember(entries, tagFilter) {
        tagFilter?.let { t -> entries.filter { t in it.tagList() } } ?: entries
    }
    val groups = remember(shown) {
        shown.groupBy { fmt("MMMM 'de' yyyy", it.createdAt).capitalizeFirst() }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Meu Diário",
                            fontFamily = FontFamily.Cursive, fontWeight = FontWeight.Bold, fontSize = 36.sp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            fmt("EEEE, d 'de' MMMM", System.currentTimeMillis()).capitalizeFirst(),
                            fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FilledTonalIconButton(onClick = onStats) {
                        Icon(Icons.Rounded.BarChart, contentDescription = "Estatísticas")
                    }
                    Spacer(Modifier.size(8.dp))
                    FilledTonalIconButton(onClick = onSearch) {
                        Icon(Icons.Rounded.Search, contentDescription = "Buscar")
                    }
                }
            }

            if (state != null && entries.isNotEmpty()) {
                item { SummaryRow(entries) }
            }

            if (allTags.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = tagFilter == null,
                                onClick = { tagFilter = null },
                                label = { Text("Tudo") },
                            )
                        }
                        items(allTags, key = { it }) { tag ->
                            FilterChip(
                                selected = tagFilter == tag,
                                onClick = { tagFilter = if (tagFilter == tag) null else tag },
                                label = { Text("#$tag") },
                            )
                        }
                    }
                }
            }

            if (state != null && shown.isEmpty()) {
                item { EmptyState(filtered = tagFilter != null) }
            }

            groups.forEach { (month, list) ->
                item(key = "h-$month") {
                    Text(
                        month,
                        fontWeight = FontWeight.Bold, fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                items(list, key = { it.id }) { entry ->
                    EntryCard(
                        entry = entry,
                        onClick = { onOpen(entry.id) },
                        onFavorite = { vm.toggleFavorite(entry) },
                        onDelete = { toDelete = entry },
                    )
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = onNew,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(20.dp),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Spacer(Modifier.size(8.dp))
            Text("Escrever", fontWeight = FontWeight.Bold)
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
private fun SummaryRow(entries: List<DiaryEntry>) {
    val streak = currentStreak(entries)
    val topMood = entries.groupingBy { it.mood }.eachCount().maxByOrNull { it.value }?.key
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        SummaryCard("🔥", "$streak", if (streak == 1) "dia seguido" else "dias seguidos", PastelPeach, Modifier.weight(1f))
        SummaryCard("📖", "${entries.size}", "registros", PastelLilac, Modifier.weight(1f))
        SummaryCard(Moods.getOrNull(topMood ?: -1)?.emoji ?: "💭", "", "humor mais comum", PastelMint, Modifier.weight(1f))
    }
}

@Composable
private fun SummaryCard(emoji: String, value: String, label: String, color: Color, modifier: Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = color),
    ) {
        Column(Modifier.padding(12.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(emoji, fontSize = 24.sp)
            if (value.isNotEmpty()) Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text(label, fontSize = 11.sp, color = Ink.copy(alpha = .75f), textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun EmptyState(filtered: Boolean) {
    val inf = rememberInfiniteTransition(label = "bounce")
    val dy by inf.animateFloat(
        -10f, 10f,
        infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dy",
    )
    Column(
        Modifier.fillMaxWidth().padding(vertical = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("📔", fontSize = 76.sp, modifier = Modifier.offset(y = dy.dp))
        Spacer(Modifier.height(12.dp))
        Text(
            if (filtered) "Nenhum registro com essa tag" else "Seu diário está esperando",
            fontWeight = FontWeight.Bold, fontSize = 18.sp,
        )
        Text(
            if (filtered) "Escolha outra tag ou toque em “Tudo”." else "Toque em “Escrever” para registrar o seu dia.",
            fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
        )
    }
}
