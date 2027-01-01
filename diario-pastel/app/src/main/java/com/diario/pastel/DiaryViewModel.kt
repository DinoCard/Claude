package com.diario.pastel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.diario.pastel.data.AppDatabase
import com.diario.pastel.data.DiaryEntry
import com.diario.pastel.data.PageItemCodec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class DiaryViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).dao()

    /** null enquanto o banco ainda está carregando. */
    val entries: StateFlow<List<DiaryEntry>?> = dao.all()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    suspend fun get(id: Long): DiaryEntry? = dao.get(id)

    suspend fun save(entry: DiaryEntry) {
        dao.upsert(entry.copy(updatedAt = System.currentTimeMillis()))
    }

    fun toggleFavorite(entry: DiaryEntry) {
        viewModelScope.launch { dao.upsert(entry.copy(favorite = !entry.favorite)) }
    }

    fun delete(entry: DiaryEntry) {
        viewModelScope.launch {
            dao.delete(entry)
            withContext(Dispatchers.IO) {
                PageItemCodec.decode(entry.itemsJson)
                    .filter { it.kind == "image" }
                    .forEach { runCatching { File(it.ref).delete() } }
            }
        }
    }

    /** Salva todos os registros (e fotos) num .zip. Devolve quantos registros foram salvos. */
    suspend fun exportBackup(uri: android.net.Uri): Int = withContext(Dispatchers.IO) {
        com.diario.pastel.data.Backup.export(getApplication(), uri, dao.snapshot())
    }

    /** Lê um .zip de backup e soma ao diário, sem duplicar o que já existe. Devolve quantos entraram. */
    suspend fun importBackup(uri: android.net.Uri): Int = withContext(Dispatchers.IO) {
        val existing = dao.snapshot().map { it.createdAt to it.content }.toSet()
        val fresh = com.diario.pastel.data.Backup.read(getApplication(), uri)
            .filter { (it.createdAt to it.content) !in existing }
        fresh.forEach { dao.upsert(it) }
        fresh.size
    }
}
