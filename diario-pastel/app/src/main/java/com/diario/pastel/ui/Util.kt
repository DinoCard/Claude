package com.diario.pastel.ui

import com.diario.pastel.data.DiaryEntry
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Date
import java.util.Locale

val PtBr: Locale = Locale("pt", "BR")

fun fmt(pattern: String, millis: Long): String =
    SimpleDateFormat(pattern, PtBr).format(Date(millis))

fun String.capitalizeFirst(): String = replaceFirstChar { it.uppercase() }

/** Minúsculas e sem acentos, para busca tolerante. */
fun String.norm(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()

val TagRegex = Regex("#\\p{L}[\\p{L}\\p{N}_]*")

fun extractTags(text: String): String =
    TagRegex.findAll(text).map { it.value.removePrefix("#").lowercase() }.distinct().joinToString(" ")

fun epochDay(millis: Long): Long =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()

/** Dias seguidos escrevendo, contando até hoje (ou até ontem, se hoje ainda não tem registro). */
fun currentStreak(entries: List<DiaryEntry>): Int {
    val days = entries.map { epochDay(it.createdAt) }.toSet()
    val today = LocalDate.now().toEpochDay()
    var d = if (today in days) today else today - 1
    var n = 0
    while (d in days) { n++; d-- }
    return n
}

fun longestStreak(entries: List<DiaryEntry>): Int {
    val days = entries.map { epochDay(it.createdAt) }.toSortedSet().toList()
    var best = 0
    var run = 0
    var prev = Long.MIN_VALUE
    for (d in days) {
        run = if (d == prev + 1) run + 1 else 1
        best = maxOf(best, run)
        prev = d
    }
    return best
}

fun wordCount(text: String): Int = text.trim().split(Regex("\\s+")).count { it.isNotBlank() }

/** O seletor de data do Material trabalha em UTC; estes dois convertem de/para o horário local. */
fun pickerMillisFor(millis: Long): Long =
    LocalDate.ofEpochDay(epochDay(millis)).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

fun mergePickedDate(oldMillis: Long, pickedUtcMillis: Long): Long {
    val newDate = Instant.ofEpochMilli(pickedUtcMillis).atZone(ZoneOffset.UTC).toLocalDate()
    val oldTime = Instant.ofEpochMilli(oldMillis).atZone(ZoneId.systemDefault()).toLocalTime()
    return LocalDateTime.of(newDate, oldTime).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
}
