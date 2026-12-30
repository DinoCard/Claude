@file:OptIn(ExperimentalMaterial3Api::class)

package com.diario.pastel.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.diario.pastel.data.DiaryEntry
import com.diario.pastel.data.moodOf
import com.diario.pastel.data.tagList

/** Cartão de um registro: usa a cor do tema de página escolhido para aquele dia. */
@Composable
fun EntryCard(
    entry: DiaryEntry,
    onClick: () -> Unit,
    onFavorite: () -> Unit,
    onDelete: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val theme = PageThemes.byId(entry.themeId)
    val textColor = theme.text
    val mood = moodOf(entry.mood)
    val hasImage = entry.itemsJson.contains("\"image\"")

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = theme.base),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(48.dp)) {
                Text(fmt("dd", entry.createdAt), fontSize = 26.sp, fontWeight = FontWeight.Bold, color = textColor)
                Text(fmt("EEE", entry.createdAt).uppercase(), fontSize = 11.sp, color = textColor.copy(alpha = .7f))
                Spacer(Modifier.height(6.dp))
                Text(mood?.emoji ?: "📝", fontSize = 26.sp)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    entry.title.ifBlank { "Sem título" },
                    fontSize = 17.sp, fontWeight = FontWeight.Bold, color = textColor,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (entry.content.isNotBlank()) {
                    Text(
                        entry.content.replace('\n', ' ').take(160),
                        fontSize = 14.sp, color = textColor.copy(alpha = .85f),
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                val tags = entry.tagList()
                if (tags.isNotEmpty() || hasImage) {
                    Row(
                        Modifier.padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (hasImage) {
                            Icon(Icons.Rounded.Image, null, tint = textColor.copy(alpha = .7f), modifier = Modifier.size(16.dp))
                        }
                        Text(
                            tags.take(4).joinToString("  ") { "#$it" },
                            fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                            color = if (theme.id == 12) Color(0xFFFFE0F0) else Color(0xFF8A62D6),
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(onClick = onFavorite, modifier = Modifier.size(36.dp)) {
                    Icon(
                        if (entry.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favoritar",
                        tint = if (entry.favorite) Color(0xFFE5688F) else textColor.copy(alpha = .6f),
                    )
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Excluir", tint = textColor.copy(alpha = .5f))
                    }
                }
            }
        }
    }
}
