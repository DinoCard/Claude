package com.diario.pastel.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Fingerprint
import kotlinx.coroutines.launch
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.diario.pastel.AppSettings
import com.diario.pastel.DiaryViewModel
import com.diario.pastel.canAuthenticate
import com.diario.pastel.data.PageItemCodec
import java.io.File

/** Tela "Mais": galeria, estatísticas e ajustes (bloqueio por digital). */
@Composable
fun MoreScreen(vm: DiaryViewModel, onBack: () -> Unit, onGallery: () -> Unit, onStats: () -> Unit) {
    val context = LocalContext.current
    val available = remember { canAuthenticate(context) }
    var lock by remember { mutableStateOf(AppSettings.lockEnabled(context)) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    fun toast(m: String) = android.widget.Toast.makeText(context, m, android.widget.Toast.LENGTH_LONG).show()
    val exporter = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        if (uri != null) scope.launch {
            runCatching { vm.exportBackup(uri) }
                .onSuccess { toast("Backup salvo: $it registros") }
                .onFailure { toast("Não consegui salvar o backup") }
        }
    }
    val importer = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) scope.launch {
            runCatching { vm.importBackup(uri) }
                .onSuccess { toast(if (it == 0) "Nada novo para importar" else "$it registros importados") }
                .onFailure { toast("Arquivo de backup inválido") }
        }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.padding(start = 4.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Voltar") }
            Text("Mais", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
        }
        Column(Modifier.padding(16.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            MoreRow(Icons.Rounded.Photo, "Galeria de fotos", "Todas as imagens dos seus registros", onGallery)
            MoreRow(Icons.Rounded.BarChart, "Estatísticas", "Sequência, humores e palavras", onStats)
            MoreRow(Icons.Rounded.CloudUpload, "Fazer backup", "Salva registros e fotos em um arquivo .zip") {
                exporter.launch("meu-diario-backup-${java.time.LocalDate.now()}.zip")
            }
            MoreRow(Icons.Rounded.CloudDownload, "Restaurar backup", "Importa um .zip salvo antes, sem duplicar") {
                importer.launch(arrayOf("application/zip", "application/octet-stream"))
            }
            Surface(shape = RoundedCornerShape(22.dp), color = Color.White.copy(alpha = .82f), border = BorderStroke(1.dp, Color.White)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconBubble(Icons.Rounded.Fingerprint)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Entrar com digital", fontWeight = FontWeight.Bold, color = Ink)
                        Text(
                            if (available) "Pede a digital ao abrir o app" else "Cadastre uma digital nas configurações do celular",
                            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = lock && available, enabled = available, onCheckedChange = { lock = it; AppSettings.setLock(context, it) })
                }
            }
            Text(
                "Meu Diário · versão 2.0\nSeus registros ficam só neste aparelho.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp, start = 4.dp),
            )
        }
    }
}

@Composable
private fun IconBubble(icon: ImageVector) {
    Box(Modifier.size(42.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun MoreRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(22.dp), color = Color.White.copy(alpha = .82f), border = BorderStroke(1.dp, Color.White)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBubble(icon)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, color = Ink)
                Text(subtitle, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.outline)
        }
    }
}

/** Todas as fotos que você colocou nas páginas; tocar abre o registro. */
@Composable
fun GalleryScreen(vm: DiaryViewModel, onBack: () -> Unit, onOpen: (Long) -> Unit) {
    val entries = vm.entries.collectAsStateWithLifecycle().value ?: emptyList()
    val photos = remember(entries) {
        entries.flatMap { e -> PageItemCodec.decode(e.itemsJson).filter { it.kind == "image" }.map { e.id to it.ref } }
    }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.padding(start = 4.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Voltar") }
            Text("Galeria", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
        }
        if (photos.isEmpty()) {
            Text("Nenhuma foto ainda. Use o botão de imagem no editor para inserir fotos nas páginas.", Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(photos, key = { it.second }) { (id, path) ->
                AsyncImage(
                    model = File(path), contentDescription = null, contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp)).clickable { onOpen(id) },
                )
            }
        }
    }
}
