package com.diario.pastel.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.diario.pastel.data.PageItem
import java.io.File
import kotlin.math.roundToInt

/**
 * Camada sobre a página com adesivos, emojis e imagens. Cada elemento pode ser arrastado,
 * ampliado e girado com dois dedos; um toque o seleciona e mostra o botão de remover.
 */
@Composable
fun PageItemsLayer(
    items: List<PageItem>,
    selectedId: String?,
    onSelect: (String?) -> Unit,
    onUpdate: (PageItem) -> Unit,
    onDelete: (String) -> Unit,
) {
    val density = LocalDensity.current
    val select by rememberUpdatedState(onSelect)
    val update by rememberUpdatedState(onUpdate)
    val selectedNow by rememberUpdatedState(selectedId)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wPx = constraints.maxWidth.toFloat()
        val hPx = constraints.maxHeight.toFloat()

        items.forEach { item ->
            key(item.id) {
                val current by rememberUpdatedState(item)
                val baseDp = if (item.kind == "image") 120.dp else 84.dp
                val sizePx = with(density) { (baseDp * item.scale).toPx() }
                val selected = item.id == selectedId

                Box(
                    Modifier
                        .offset { IntOffset((item.x * wPx - sizePx / 2).roundToInt(), (item.y * hPx - sizePx / 2).roundToInt()) }
                        .size(with(density) { sizePx.toDp() })
                        .pointerInput(Unit) {
                            detectTapGestures(onTap = { select(if (current.id == selectedNow) null else current.id) })
                        }
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, rotation ->
                                val c = current
                                select(c.id)
                                update(
                                    c.copy(
                                        x = (c.x + pan.x / wPx).coerceIn(0f, 1f),
                                        y = (c.y + pan.y / hPx).coerceIn(0f, 1f),
                                        scale = (c.scale * zoom).coerceIn(0.4f, 4f),
                                        rotation = c.rotation + rotation,
                                    )
                                )
                            }
                        },
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer { rotationZ = item.rotation }
                            .then(
                                if (selected) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                                else Modifier
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        when (item.kind) {
                            "sticker" -> {
                                val sticker = Stickers.get(item.ref)
                                if (sticker != null) {
                                    Canvas(Modifier.fillMaxSize().padding(4.dp)) { sticker.draw(this) }
                                }
                            }
                            "emoji" -> Text(
                                item.ref,
                                fontSize = with(density) { (sizePx * 0.62f).toSp() },
                                textAlign = TextAlign.Center,
                            )
                            "image" -> AsyncImage(
                                model = File(item.ref),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .shadow(4.dp, RoundedCornerShape(6.dp))
                                    .background(Color.White)
                                    .padding(5.dp),
                            )
                        }
                    }
                    if (selected) {
                        Box(
                            Modifier
                                .align(Alignment.TopEnd)
                                .size(24.dp)
                                .background(MaterialTheme.colorScheme.secondary, CircleShape)
                                .clickable { onDelete(item.id) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remover", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}
