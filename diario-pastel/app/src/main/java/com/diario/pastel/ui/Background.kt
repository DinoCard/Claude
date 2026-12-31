package com.diario.pastel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Fundo fixo de todas as telas: degradê em azul pastel que escurece de leve até um azul acinzentado. */
@Composable
fun PastelBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFFDCEBF9), Color(0xFFCFE0F1), Color(0xFFB9CCE0))),
        ),
        content = content,
    )
}
