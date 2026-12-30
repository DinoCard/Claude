package com.diario.pastel.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "entries")
data class DiaryEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String = "",
    val content: String = "",
    val mood: Int = 1,
    val themeId: Int = 0,
    val fontColor: Int = 0xFF4A4458.toInt(),
    val fontSize: Int = 18,
    val fontFamily: Int = 0,
    val bold: Boolean = false,
    val italic: Boolean = false,
    /** 0 = esquerda, 1 = centro, 2 = direita */
    val hAlign: Int = 0,
    /** 0 = acima, 1 = centro, 2 = abaixo */
    val vAlign: Int = 0,
    /** Adesivos e imagens da página, em JSON (ver [PageItemCodec]). */
    val itemsJson: String = "[]",
    /** Tags em minúsculas, separadas por espaço (sem o #). */
    val tags: String = "",
    val favorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

fun DiaryEntry.tagList(): List<String> = tags.split(" ").filter { it.isNotBlank() }
