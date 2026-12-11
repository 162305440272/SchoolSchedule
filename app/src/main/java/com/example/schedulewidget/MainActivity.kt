package com.example.schedulewidget

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val action = intent.getStringExtra("action")
        val initialHwId = intent.getStringExtra("unique_hw_id")
        val initialSubject = intent.getStringExtra("lesson_subject")

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    ScheduleAppScreen(initialHwId, initialSubject)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleAppScreen(initialHwId: String?, initialSubject: String?) {
    val context = LocalContext.current
    var weekOffset by remember { mutableStateOf(0) } // 0 - эта неделя, 1 - следующая
    var selectedLesson by remember { mutableStateOf<Lesson?>(null) }
    var selectedHwId by remember { mutableStateOf("") }
    var homeworkText by remember { mutableStateOf("") }

    // Если открыли из виджета по кнопке "ДЗ", сразу открываем диалог
    LaunchedEffect(initialHwId) {
        if (initialHwId != null && initialSubject != null) {
            homeworkText = HomeworkStorage.get(context, initialHwId)
            selectedHwId = initialHwId
            // Создаем фейковый урок для заголовка
            selectedLesson = Lesson("", initialSubject, "", "")
        }
    }

    // Функция расчета реальной даты для дня недели (1 = ПН)
    fun getDateForDay(dayIndex: Int, offset: Int): LocalDate {
        val today = LocalDate.now()
        val monday = today.with(TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
        return monday.plusWeeks(offset.toLong()).plusDays((dayIndex - 1).toLong())
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Расписание", fontWeight = FontWeight.Bold) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                )
                // Кнопки переключения недель
                Row(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(onClick = { if (weekOffset > 0) weekOffset-- }) {
                        Text("⬅️ Прошлая")
                    }
                    Text(
                        text = if (weekOffset == 0) "Текущая неделя" else "Следующая неделя",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Button(onClick = { if (weekOffset < 1) weekOffset++ }) {
                        Text("Следующая ➡️")
                    }
                }
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(paddingValues).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ScheduleData.schedule.forEach { (dayIdx, lessons) ->
                if (dayIdx <= 6) {
                    val date = getDateForDay(dayIdx, weekOffset)
                    val dateStr = date.format(DateTimeFormatter.ofPattern("dd.MM"))
                    
                    item {
                        Text(
                            text = "${ScheduleData.daysOfWeek[dayIdx - 1]} ($dateStr)",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                        )
                    }
                    
                    items(lessons) { lesson ->
                        // Генерируем уникальный ID с учетом ДАТЫ
                        val dateId = date.format(DateTimeFormatter.ofPattern("yyyyMMdd"))
                        val uniqueId = "${dateId}_${lesson.id}"
                        
                        val hw = HomeworkStorage.get(context, uniqueId)
                        val hasHw = hw.isNotEmpty()
                        
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { 
                                selectedLesson = lesson
                                selectedHwId = uniqueId
                                homeworkText = hw
                            },
                            colors = CardDefaults.cardColors(
                                containerColor = if (hasHw) Color(0xFF1B3320) else MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = lesson.subject,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = if (hasHw) Color(0xFF81C784) else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${lesson.time} | ${lesson.room}",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (hasHw) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(text = "📝 $hw", fontSize = 14.sp, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedLesson != null) {
        AlertDialog(
            onDismissRequest = { selectedLesson = null },
            title = { Text("ДЗ: ${selectedLesson!!.subject}") },
            text = {
                OutlinedTextField(
                    value = homeworkText,
                    onValueChange = { homeworkText = it },
                    label = { Text("Что задали?") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    HomeworkStorage.save(context, selectedHwId, homeworkText)
                    CoroutineScope(Dispatchers.Main).launch {
                        ScheduleWidget().updateAll(context)
                    }
                    selectedLesson = null
                }) {
                    Text("Сохранить")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedLesson = null }) {
                    Text("Отмена")
                }
            }
        )
    }
}
