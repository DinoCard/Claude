package com.diario.pastel.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Um elemento solto sobre a página: adesivo desenhado, emoji ou imagem.
 * [x] e [y] são frações (0..1) do centro do elemento dentro da página.
 */
data class PageItem(
    val id: String = UUID.randomUUID().toString(),
    /** "sticker" | "emoji" | "image" */
    val kind: String,
    /** id do adesivo, o emoji em si, ou o caminho do arquivo da imagem */
    val ref: String,
    val x: Float = 0.5f,
    val y: Float = 0.4f,
    val scale: Float = 1f,
    val rotation: Float = 0f,
)

object PageItemCodec {
    fun encode(items: List<PageItem>): String {
        val arr = JSONArray()
        items.forEach {
            arr.put(
                JSONObject()
                    .put("id", it.id).put("kind", it.kind).put("ref", it.ref)
                    .put("x", it.x.toDouble()).put("y", it.y.toDouble())
                    .put("s", it.scale.toDouble()).put("r", it.rotation.toDouble())
            )
        }
        return arr.toString()
    }

    fun decode(json: String): List<PageItem> = runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            PageItem(
                id = o.getString("id"),
                kind = o.getString("kind"),
                ref = o.getString("ref"),
                x = o.getDouble("x").toFloat(),
                y = o.getDouble("y").toFloat(),
                scale = o.getDouble("s").toFloat(),
                rotation = o.getDouble("r").toFloat(),
            )
        }
    }.getOrDefault(emptyList())
}
