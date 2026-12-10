package com.example.schedulewidget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.action.actionStartBroadcastReceiver
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.unit.ColorProvider

class ScheduleWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        // Читаем настройку, какой день показывать (0 - сегодня, 1 - завтра)
        val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
        val showTomorrow = prefs.getInt("show_tomorrow", 0) == 1
        
        val todayIdx = ScheduleData.getTodayIndex()
        val tomorrowIdx = if (todayIdx == 7) 1 else todayIdx + 1
        
        // Выбираем день для отображения
        val displayIdx = if (showTomorrow) tomorrowIdx else todayIdx
        val lessons = ScheduleData.schedule[displayIdx] ?: emptyList()
        val dayName = ScheduleData.daysOfWeek[displayIdx - 1]

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(Color(0xFFF0F0F0)))
                    .padding(12.dp)
            ) {
                // Шапка с названием дня и кнопкой переключения
                Row(
                    modifier = GlanceModifier.fillMaxWidth().padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showTomorrow) "📅 Завтра ($dayName)" else "📅 Сегодня ($dayName)",
                        style = TextStyle(fontWeight = FontWeight.Bold, color = ColorProvider(Color.Black), fontSize = 16.sp),
                        modifier = GlanceModifier.defaultWeight()
                    )
                    
                    // Кнопка переключения
                    Box(
                        modifier = GlanceModifier
                            .background(ColorProvider(Color(0xFFE0E0E0)))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .clickable(actionStartBroadcastReceiver<ToggleDayReceiver>())
                    ) {
                        Text(
                            text = if (showTomorrow) "⬅️ Сегодня" else "Завтра ➡️",
                            style = TextStyle(fontSize = 12.sp, color = ColorProvider(Color.Black))
                        )
                    }
                }
                
                // Список уроков на выбранный день
                if (lessons.isEmpty()) {
                    Text("Уроков нет 🎉", style = TextStyle(color = ColorProvider(Color.Gray)))
                } else {
                    LazyColumn {
                        items(lessons) { lesson ->
                            LessonRow(context, lesson)
                            Spacer(modifier = GlanceModifier.height(4.dp))
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun LessonRow(context: Context, lesson: Lesson) {
        val hw = HomeworkStorage.get(context, lesson.id)
        
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(ColorProvider(Color.White))
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "${lesson.time} | ${lesson.subject} (${lesson.room})",
                    style = TextStyle(color = ColorProvider(Color.Black), fontWeight = FontWeight.Medium, fontSize = 13.sp)
                )
                if (hw.isNotEmpty()) {
                    Text(
                        text = "📝 ДЗ: $hw",
                        style = TextStyle(color = ColorProvider(Color(0xFF0066CC)), fontSize = 12.sp)
                    )
                }
            }
            Box(
                modifier = GlanceModifier
                    .background(ColorProvider(Color(0xFFE0E0E0)))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .clickable(
                        actionStartActivity<MainActivity>(
                            actionParametersOf(
                                ActionParameters.Key<String>("lesson_id") to lesson.id,
                                ActionParameters.Key<String>("lesson_subject") to lesson.subject
                            )
                        )
                    )
            ) {
                Text("➕ ДЗ", style = TextStyle(fontSize = 12.sp, color = ColorProvider(Color.Black)))
            }
        }
    }
}
