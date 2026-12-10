package com.example.schedulewidget

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val action = intent.getStringExtra("action")

        // Если нажали кнопку переключения дня (Сегодня/Завтра)
        if (action == "toggle_day") {
            val prefs = getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
            val current = prefs.getInt("show_tomorrow", 0)
            prefs.edit().putInt("show_tomorrow", if (current == 0) 1 else 0).apply()
            
            // Обновляем виджет в фоне и закрываем активити
            lifecycleScope.launch {
                ScheduleWidget().updateAll(this@MainActivity)
                finish()
            }
            return
        }

        // Если нажали кнопку добавления ДЗ
        val lessonId = intent.getStringExtra("lesson_id")
        val lessonSubject = intent.getStringExtra("lesson_subject") ?: "Урок"

        setContent {
            MaterialTheme {
                if (action == "add_homework" && lessonId != null) {
                    var text by remember { mutableStateOf(HomeworkStorage.get(this, lessonId)) }
                    val scope = rememberCoroutineScope()

                    AlertDialog(
                        onDismissRequest = { finish() },
                        title = { Text("ДЗ: $lessonSubject") },
                        text = {
                            OutlinedTextField(
                                value = text,
                                onValueChange = { text = it },
                                label = { Text("Что задали?") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                HomeworkStorage.save(this, lessonId, text)
                                scope.launch {
                                    ScheduleWidget().updateAll(this@MainActivity)
                                    finish()
                                }
                            }) {
                                Text("Сохранить")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { finish() }) {
                                Text("Отмена")
                            }
                        }
                    )
                } else {
                    // Заглушка, если открыли само приложение
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("Приложение установлено!", style = MaterialTheme.typography.headlineMedium)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Закрой это окно и добавь виджет на рабочий стол.")
                    }
                }
            }
        }
    }
}
