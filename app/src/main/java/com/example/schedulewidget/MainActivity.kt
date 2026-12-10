package com.example.schedulewidget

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
        
        val lessonId = intent.getStringExtra("lesson_id")
        val lessonSubject = intent.getStringExtra("lesson_subject") ?: "Урок"

        setContent {
            MaterialTheme {
                if (lessonId != null) {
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
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("Приложение установлено!", style = MaterialTheme.typography.headlineMedium)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Закрой это окно, зайди на рабочий стол, зажми пустое место и выбери 'Виджеты'. Найди виджет 'Расписание' и добавь его на экран.")
                    }
                }
            }
        }
    }
}
