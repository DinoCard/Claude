@file:OptIn(ExperimentalMaterial3Api::class)

package com.diario.pastel.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.diario.pastel.DiaryViewModel
import com.diario.pastel.data.DiaryEntry
import com.diario.pastel.data.Moods

@Composable
fun SearchScreen(vm: DiaryViewModel, onBack: () -> Unit, onOpen: (Long) -> Unit) {
    val state by vm.entries.collectAsStateWithLifecycle()
    val entries = state ?: emptyList()
    var query by remember { mutableStateOf("") }
    var mood by remember { mutableStateOf<Int?>(null) }
    var favOnly by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    val results = remember(entries, query, mood, favOnly) {
        val q = query.norm().trim().removePrefix("#").trim()
        entries.filter { e ->
            (mood == null || e.mood == mood) &&
                (!favOnly || e.favorite) &&
                (q.isEmpty() || (e.title + " " + e.content + " " + e.tags).norm().contains(q))
        }
    }
    val filtering = query.isNotBlank() || mood != null || favOnly

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar") }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Text("Buscar por texto, título ou tag") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, contentDescription = "Limpar") }
                    }
                },
                shape = RoundedCornerShape(28.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                    unfocusedIndicatorColor = MaterialTheme.colorScheme.outline,
                ),
                modifier = Modifier.weight(1f).focusRequester(focus),
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterChip(
                    selected = favOnly, onClick = { favOnly = !favOnly },
                    label = { Text("Favoritos") },
                    leadingIcon = { Icon(Icons.Rounded.Favorite, null, tint = Color(0xFFE5688F), modifier = Modifier.size(18.dp)) },
                )
            }
            items(Moods.indices.toList()) { i ->
                FilterChip(
                    selected = mood == i,
                    onClick = { mood = if (mood == i) null else i },
                    label = { Text(Moods[i].label) },
                    leadingIcon = { MoodFace(i, 20.dp) },
                )
            }
        }

        if (filtering) {
            Text(
                "${results.size} ${if (results.size == 1) "resultado" else "resultados"}",
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 20.dp, top = 12.dp),
            )
        }

        if (results.isEmpty()) {
            Column(
                Modifier.fillMaxWidth().padding(top = 64.dp, start = 32.dp, end = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                MoodFace(6, 64.dp)
                Text(
                    if (filtering) "Nada encontrado por aqui" else "Digite algo para procurar nos seus registros",
                    fontSize = 16.sp, textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(results, key = { it.id }) { e: DiaryEntry ->
                    EntryCard(
                        entry = e,
                        onClick = { onOpen(e.id) },
                        onFavorite = { vm.toggleFavorite(e) },
                    )
                }
            }
        }
    }
}
