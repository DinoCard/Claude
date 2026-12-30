@file:OptIn(ExperimentalMaterial3Api::class)

package com.diario.pastel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.diario.pastel.DiaryViewModel
import com.diario.pastel.data.Moods
import com.diario.pastel.data.tagList

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatsScreen(vm: DiaryViewModel, onBack: () -> Unit) {
    val state by vm.entries.collectAsStateWithLifecycle()
    val entries = state ?: emptyList()

    val moodCounts = remember(entries) { entries.groupingBy { it.mood }.eachCount() }
    val maxMood = (moodCounts.values.maxOrNull() ?: 1).coerceAtLeast(1)
    val tags = remember(entries) {
        entries.flatMap { it.tagList() }.groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }.take(14)
    }
    val words = remember(entries) { entries.sumOf { wordCount(it.content) } }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar") }
            Text("Suas estatísticas", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Stat(Icons.Rounded.LocalFireDepartment, Color(0xFFFF9F68), "${currentStreak(entries)}", "sequência atual", PastelPeach, Modifier.weight(1f))
                Stat(Icons.Rounded.EmojiEvents, Color(0xFFE0A800), "${longestStreak(entries)}", "maior sequência", PastelButter, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Stat(Icons.Rounded.AutoStories, Color(0xFF9B7EDE), "${entries.size}", "registros", PastelLilac, Modifier.weight(1f))
                Stat(Icons.Rounded.Edit, Color(0xFF3E9B6B), "$words", "palavras", PastelMint, Modifier.weight(1f))
            }

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = .92f)),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Como você tem se sentido", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    if (entries.isEmpty()) {
                        Text("Seus humores aparecerão aqui.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Moods.forEachIndexed { i, m ->
                        val n = moodCounts[i] ?: 0
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.width(38.dp)) { MoodFace(i, 26.dp) }
                            Box(
                                Modifier.weight(1f).height(14.dp).clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                            ) {
                                if (n > 0) {
                                    Box(
                                        Modifier.fillMaxHeight().fillMaxWidth(n / maxMood.toFloat())
                                            .clip(CircleShape)
                                            .background(MoodBarColors[i % MoodBarColors.size]),
                                    )
                                }
                            }
                            Text("$n", fontSize = 13.sp, textAlign = TextAlign.End, modifier = Modifier.width(32.dp))
                        }
                    }
                }
            }

            if (tags.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = .92f)),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Tags mais usadas", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            tags.forEach { (tag, n) ->
                                Text(
                                    "#$tag · $n",
                                    fontSize = 13.sp, color = Ink,
                                    modifier = Modifier.clip(CircleShape).background(PastelLilac)
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private val MoodBarColors = listOf(
    Color(0xFFFFB5D0), Color(0xFFFFD6A5), Color(0xFFF08DB0), Color(0xFFA8E6CF), Color(0xFFC9B6FF),
    Color(0xFFB5DEFF), Color(0xFF9DB5E8), Color(0xFFF59E9E), Color(0xFFFFE08A), Color(0xFFBFD8A8),
)

@Composable
private fun Stat(icon: ImageVector, tint: Color, value: String, label: String, color: Color, modifier: Modifier) {
    Card(modifier = modifier, shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = color)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(30.dp))
            Text(value, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text(label, fontSize = 12.sp, color = Ink.copy(alpha = .75f))
        }
    }
}
