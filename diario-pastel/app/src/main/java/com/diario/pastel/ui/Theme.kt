package com.diario.pastel.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val Ink = Color(0xFF4A4458)
val PastelPink = Color(0xFFFFD6E0)
val PastelLilac = Color(0xFFE9DEFF)
val PastelMint = Color(0xFFD3F5E4)
val PastelPeach = Color(0xFFFFE3CC)
val PastelSky = Color(0xFFD6EBFF)
val PastelButter = Color(0xFFFFF5CC)

private val Scheme = lightColorScheme(
    primary = Color(0xFF9B7EDE),
    onPrimary = Color.White,
    primaryContainer = PastelLilac,
    onPrimaryContainer = Ink,
    secondary = Color(0xFFF08DB0),
    onSecondary = Color.White,
    secondaryContainer = PastelPink,
    onSecondaryContainer = Ink,
    tertiary = Color(0xFF6CCBA4),
    onTertiary = Color.White,
    tertiaryContainer = PastelMint,
    onTertiaryContainer = Ink,
    background = Color(0xFFFFF7FB),
    onBackground = Ink,
    surface = Color(0xFFFFFBFE),
    onSurface = Ink,
    surfaceVariant = Color(0xFFF3EAFB),
    onSurfaceVariant = Color(0xFF6E6580),
    outline = Color(0xFFCBBFE0),
    outlineVariant = Color(0xFFE6DDF2),
)

private val DiarioShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
)

@Composable
fun DiarioTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, shapes = DiarioShapes, content = content)
}
