package com.example.schedulewidget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// ЭТОТ КЛАСС ПЕРЕКЛЮЧАЕТ ДЕНЬ БЕЗ ОТКРЫТИЯ ПРИЛОЖЕНИЯ И МОРГАНИЯ
class ToggleDayAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
        val current = prefs.getInt("show_tomorrow", 0)
        prefs.edit().putInt("show_tomorrow", if (current == 0) 1 else 0).apply()
        ScheduleWidget().updateAll(context)
    }
}

class ScheduleWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
        val showTomorrow = prefs.getInt("show_tomorrow", 0) == 1

        val todayIdx = ScheduleData.getTodayIndex()
        val tomorrowIdx = if (todayIdx == 7) 1 else todayIdx + 1

        val displayIdx = if (showTomorrow) tomorrowIdx else todayIdx
        val lessons = ScheduleData.schedule[displayIdx] ?: emptyList()
        val dayName = ScheduleData.daysOfWeek[displayIdx - 1]

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(Color(0xFF121212))) // Темный фон
                    .padding(12.dp)
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth().padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val openAppIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }

                    Text(
                        text = if (showTomorrow) "📅 Завтра ($dayName)" else "📅 Сегодня ($dayName)",
                        style = TextStyle(fontWeight = FontWeight.Bold, color = ColorProvider(Color.White), fontSize = 16.sp),
                        modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(openAppIntent))
                    )
                    
                    Box(
                        modifier = GlanceModifier
                            .background(ColorProvider(Color(0xFF333333)))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .clickable(actionRunCallback<ToggleDayAction>())
                    ) {
                        Text(
                            text = if (showTomorrow) "⬅️ Сегодня" else "Завтра ➡️",
                            style = TextStyle(fontSize = 12.sp, color = ColorProvider(Color.White))
                        )
                    }
                }
                
                if (lessons.isEmpty()) {
                    Text("Уроков нет 🎉", style = TextStyle(color = ColorProvider(Color.Gray)))
                } else {
                    LazyColumn {
                        items(lessons) { lesson ->
                            LessonRow(context, lesson, showTomorrow)
                            Spacer(modifier = GlanceModifier.height(4.dp))
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun LessonRow(context: Context, lesson: Lesson, isTomorrow: Boolean) {
        // Привязка домашки к конкретной дате (Год-Месяц-День)
        val targetDate = if (isTomorrow) LocalDate.now().plusDays(1) else LocalDate.now()
        val dateString = targetDate.format(DateTimeFormatter.ofPattern("yyyyMMdd"))
        val uniqueHwId = "${dateString}_${lesson.id}"

        val hasHomework = HomeworkStorage.get(context, uniqueHwId).isNotEmpty()
        
        // Темно-зеленый фон, если есть ДЗ
        val bgColor = if (hasHomework) Color(0xFF1B3320) else Color(0xFF1E1E1E)
        val dotColor = if (hasHomework) Color(0xFF4CAF50) else Color.Transparent

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(ColorProvider(bgColor))
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier
                    .size(8.dp)
                    .background(ColorProvider(dotColor))
            ) {}
            
            Spacer(modifier = GlanceModifier.width(8.dp))

            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "${lesson.time} | ${lesson.subject} (${lesson.room})",
                    style = TextStyle(color = ColorProvider(Color.White), fontWeight = FontWeight.Medium, fontSize = 13.sp)
                )
            }
            
            val hwIntent = Intent(context, MainActivity::class.java).apply {
                putExtra("action", "add_homework")
                putExtra("unique_hw_id", uniqueHwId)
                putExtra("lesson_subject", lesson.subject)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }

            Box(
                modifier = GlanceModifier
                    .background(ColorProvider(Color(0xFF333333)))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .clickable(actionStartActivity(hwIntent))
            ) {
                Text("➕ ДЗ", style = TextStyle(fontSize = 12.sp, color = ColorProvider(Color.White)))
            }
        }
    }
}
