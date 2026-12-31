package com.diario.pastel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.diario.pastel.DiaryViewModel
import java.time.LocalDate
import java.time.YearMonth

private val Weekdays = listOf("dom.", "seg.", "ter.", "qua.", "qui.", "sex.", "sáb.")
private val MonthNames = listOf("JANEIRO", "FEVEREIRO", "MARÇO", "ABRIL", "MAIO", "JUNHO", "JULHO", "AGOSTO", "SETEMBRO", "OUTUBRO", "NOVEMBRO", "DEZEMBRO")

/** Agenda: calendário do mês com o humor de cada dia e os registros do dia escolhido. */
@Composable
fun CalendarScreen(vm: DiaryViewModel, onBack: () -> Unit, onNew: (Long) -> Unit, onOpen: (Long) -> Unit) {
    val entries = vm.entries.collectAsStateWithLifecycle().value ?: emptyList()
    val today = remember { LocalDate.now() }
    var month by remember { mutableStateOf(YearMonth.from(today)) }
    var selected by remember { mutableStateOf(today) }

    val byDay = remember(entries) { entries.groupBy { epochDay(it.createdAt) } }
    val dayEntries = (byDay[selected.toEpochDay()] ?: emptyList()).sortedBy { it.createdAt }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(Modifier.padding(start = 4.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Voltar") }
                Text("Agenda", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
            }

            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { month = month.minusMonths(1) }) { Icon(Icons.Rounded.ChevronLeft, "Mês anterior") }
                Text(
                    "${MonthNames[month.monthValue - 1]} ${month.year}",
                    fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Ink,
                    modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                )
                IconButton(onClick = { month = month.plusMonths(1) }) { Icon(Icons.Rounded.ChevronRight, "Próximo mês") }
                IconButton(onClick = { month = YearMonth.from(today); selected = today }) { Icon(Icons.Rounded.Today, "Hoje") }
            }

            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                Weekdays.forEach {
                    Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            val first = month.atDay(1)
            val start = first.minusDays((first.dayOfWeek.value % 7).toLong())
            Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (week in 0 until 6) {
                    Row(Modifier.fillMaxWidth()) {
                        for (d in 0 until 7) {
                            val date = start.plusDays((week * 7 + d).toLong())
                            DayCell(
                                date = date,
                                inMonth = date.month == month.month,
                                isToday = date == today,
                                isSelected = date == selected,
                                moodOfDay = byDay[date.toEpochDay()]?.maxByOrNull { it.createdAt }?.mood,
                                modifier = Modifier.weight(1f),
                            ) { selected = date; if (date.month != month.month) month = YearMonth.from(date) }
                        }
                    }
                }
            }

            Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = .35f))) {
                Column(Modifier.fillMaxSize()) {
                    Text(
                        fmt("EEEE, d 'de' MMMM 'de' yyyy", java.sql.Date.valueOf(selected.toString()).time).capitalizeFirst(),
                        fontSize = 17.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 8.dp)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = .12f)).padding(horizontal = 4.dp),
                    )
                    if (dayEntries.isEmpty()) {
                        Text("Nenhum registro neste dia.", Modifier.padding(20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(dayEntries, key = { it.id }) { e ->
                            EntryCard(e, onClick = { onOpen(e.id) }, onFavorite = { vm.toggleFavorite(e) })
                        }
                    }
                }
            }
        }

        Box(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 18.dp)
                .size(66.dp).clip(CircleShape)
                .background(Brush.linearGradient(listOf(Color(0xFF6F9BC8), Color(0xFF4F7CAC))))
                .clickable { onNew(selected.toEpochDay()) },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.Add, "Novo registro", tint = Color.White, modifier = Modifier.size(32.dp)) }
    }
}

@Composable
private fun DayCell(
    date: LocalDate, inMonth: Boolean, isToday: Boolean, isSelected: Boolean, moodOfDay: Int?,
    modifier: Modifier, onClick: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    Box(modifier.padding(2.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(46.dp).clip(CircleShape)
                .then(if (isSelected && moodOfDay == null) Modifier.background(primary) else Modifier)
                .then(if (isToday && !isSelected) Modifier.border(2.dp, primary, CircleShape) else Modifier)
                .then(if (isSelected && moodOfDay != null) Modifier.border(2.5.dp, primary, CircleShape) else Modifier)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (moodOfDay != null) {
                MoodFace(moodOfDay, 38.dp)
            } else {
                Text(
                    "${date.dayOfMonth}", fontSize = 17.sp,
                    color = when {
                        isSelected -> Color.White
                        inMonth -> Ink
                        else -> Ink.copy(alpha = .35f)
                    },
                    fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }
    }
}
