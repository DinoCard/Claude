package com.diario.pastel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Tela de entrada: cobre o app até a digital ser aceita. */
@Composable
fun LockScreen(onUnlock: () -> Unit) {
    PastelBackground(
        Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onUnlock),
    ) {
        HeaderIllustration()
        Column(
            Modifier.fillMaxSize().padding(bottom = 90.dp),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.size(92.dp).clip(CircleShape).background(Color.White.copy(alpha = .85f)).clickable(onClick = onUnlock),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Fingerprint, contentDescription = "Desbloquear", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(54.dp)) }
            Spacer(Modifier.height(18.dp))
            Text("Meu Diário", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
            Text("Toque para entrar com a digital", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
