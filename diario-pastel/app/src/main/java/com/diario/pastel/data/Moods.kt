package com.diario.pastel.data

data class Mood(val emoji: String, val label: String)

/** As 10 opções de humor. O índice é o que fica salvo no banco. */
val Moods = listOf(
    Mood("😄", "Radiante"),
    Mood("😊", "Feliz"),
    Mood("🥰", "Apaixonado"),
    Mood("😌", "Tranquilo"),
    Mood("🤩", "Animado"),
    Mood("😴", "Cansado"),
    Mood("😢", "Triste"),
    Mood("😡", "Irritado"),
    Mood("😰", "Ansioso"),
    Mood("🤒", "Mal"),
)

fun moodOf(index: Int): Mood? = Moods.getOrNull(index)
