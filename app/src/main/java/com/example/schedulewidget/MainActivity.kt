package com.example.schedulewidget

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val action = intent.getStringExtra("action")
        val initLessonId = intent.getStringExtra("lesson_id")

        // Обработка кнопки переключения дня из виджета (просто обновляем виджет и закрываемся)
        if (action == "toggle_day") {
            val prefs = getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
            val current = prefs.getInt("show_tomorrow", 0)
            prefs.edit().putInt("show_tomorrow", if (current == 0) 1 else 0).apply()
            
            CoroutineScope(Dispatchers.Main).launch {
                ScheduleWidget().updateAll(this@MainActivity)
                finish()
            }
            return
        }

        setContent {
            // Включаем темную тему для всего приложения
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ScheduleAppScreen(initialLessonId = initLessonId)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleAppScreen(initialLessonId: String? = null) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var selectedLesson by remember { mutableStateOf<Lesson?>(null) }
    var homeworkText by remember { mutableStateOf("") }

    // Если пришли из виджета по кнопке "ДЗ", сразу открываем диалог для этого урока
    LaunchedEffect(initialLessonId) {
        if (initialLessonId != null) {
            for (lessons in ScheduleData.schedule.values) {
                val found = lessons.find { it.id == initialLessonId }
                if (found != null) {
                    selectedLesson = found
                    homeworkText = HomeworkStorage.get(context, found.id)
                    break
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Расписание на неделю", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Проходимся по всем дням недели
            ScheduleData.schedule.forEach { (dayIdx, lessons) ->
                if (dayIdx <= 6) { // Показываем только ПН-СБ
                    item {
                        Text(
                            text = ScheduleData.daysOfWeek[dayIdx - 1],
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                        )
                    }
                    
                    items(lessons) { lesson ->
                        val hw = HomeworkStorage.get(context, lesson.id)
                        val hasHw = hw.isNotEmpty()
                        
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { 
                                    selectedLesson = lesson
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
                                    Text(
                                        text = "📝 $hw",
                                        fontSize = 14.sp,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Всплывающее окно для ввода ДЗ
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
                    HomeworkStorage.save(context, selectedLesson!!.id, homeworkText)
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
