package com.diario.pastel.data

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Backup em um único .zip: entries.json + pasta images/. */
object Backup {
    private const val JSON = "entries.json"

    fun export(context: Context, uri: Uri, entries: List<DiaryEntry>): Int {
        val arr = JSONArray()
        val files = LinkedHashMap<String, File>()
        entries.forEach { e ->
            val items = PageItemCodec.decode(e.itemsJson).map { it ->
                if (it.kind == "image") {
                    val f = File(it.ref)
                    if (f.exists()) { files[f.name] = f; it.copy(ref = f.name) } else it
                } else it
            }
            arr.put(
                JSONObject()
                    .put("title", e.title).put("content", e.content).put("mood", e.mood)
                    .put("themeId", e.themeId).put("fontColor", e.fontColor).put("fontSize", e.fontSize)
                    .put("fontFamily", e.fontFamily).put("bold", e.bold).put("italic", e.italic)
                    .put("hAlign", e.hAlign).put("vAlign", e.vAlign)
                    .put("items", PageItemCodec.encode(items)).put("tags", e.tags)
                    .put("favorite", e.favorite).put("createdAt", e.createdAt).put("updatedAt", e.updatedAt)
            )
        }
        val root = JSONObject().put("app", "MeuDiario").put("version", 1).put("entries", arr)
        context.contentResolver.openOutputStream(uri)!!.use { out ->
            ZipOutputStream(out.buffered()).use { zip ->
                zip.putNextEntry(ZipEntry(JSON)); zip.write(root.toString().toByteArray()); zip.closeEntry()
                files.forEach { (name, f) ->
                    zip.putNextEntry(ZipEntry("images/$name")); f.inputStream().use { it.copyTo(zip) }; zip.closeEntry()
                }
            }
        }
        return entries.size
    }

    /** Devolve as entradas novas (sem as que já existem, iguais em data e texto). */
    fun read(context: Context, uri: Uri): List<DiaryEntry> {
        val dir = File(context.filesDir, "images").also { it.mkdirs() }
        val names = HashMap<String, String>()
        var json: String? = null
        context.contentResolver.openInputStream(uri)!!.use { input ->
            ZipInputStream(input.buffered()).use { zip ->
                while (true) {
                    val ze = zip.nextEntry ?: break
                    val n = File(ze.name).name
                    if (ze.name == JSON) json = zip.readBytes().toString(Charsets.UTF_8)
                    else if (ze.name.startsWith("images/") && n.isNotEmpty()) {
                        val newName = "${UUID.randomUUID()}_$n"
                        File(dir, newName).outputStream().use { zip.copyTo(it) }
                        names[n] = File(dir, newName).absolutePath
                    }
                }
            }
        }
        val arr = JSONObject(json ?: error("Arquivo inválido")).getJSONArray("entries")
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val items = PageItemCodec.decode(o.getString("items")).map {
                if (it.kind == "image") it.copy(ref = names[it.ref] ?: it.ref) else it
            }
            DiaryEntry(
                title = o.getString("title"), content = o.getString("content"), mood = o.getInt("mood"),
                themeId = o.getInt("themeId"), fontColor = o.getInt("fontColor"), fontSize = o.getInt("fontSize"),
                fontFamily = o.getInt("fontFamily"), bold = o.getBoolean("bold"), italic = o.getBoolean("italic"),
                hAlign = o.getInt("hAlign"), vAlign = o.getInt("vAlign"),
                itemsJson = PageItemCodec.encode(items), tags = o.getString("tags"),
                favorite = o.getBoolean("favorite"), createdAt = o.getLong("createdAt"), updatedAt = o.getLong("updatedAt"),
            )
        }
    }
}
