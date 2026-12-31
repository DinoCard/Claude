package com.diario.pastel.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val Ink = Color(0xFF2E3B4E)
val PastelPink = Color(0xFFF3D9E2)
val PastelLilac = Color(0xFFDCE4F7)
val PastelMint = Color(0xFFD5EBE2)
val PastelPeach = Color(0xFFF6E3D3)
val PastelSky = Color(0xFFD3E6F8)
val PastelButter = Color(0xFFF5EFD0)

private val Scheme = lightColorScheme(
    primary = Color(0xFF4F7CAC),
    onPrimary = Color.White,
    primaryContainer = PastelLilac,
    onPrimaryContainer = Ink,
    secondary = Color(0xFF7B93AD),
    onSecondary = Color.White,
    secondaryContainer = PastelPink,
    onSecondaryContainer = Ink,
    tertiary = Color(0xFF6FA591),
    onTertiary = Color.White,
    tertiaryContainer = PastelMint,
    onTertiaryContainer = Ink,
    background = Color(0xFFE6EFF8),
    onBackground = Ink,
    surface = Color(0xFFF4F8FC),
    onSurface = Ink,
    surfaceVariant = Color(0xFFDCE6F1),
    onSurfaceVariant = Color(0xFF59697E),
    outline = Color(0xFF9DB0C6),
    outlineVariant = Color(0xFFCCD9E7),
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
