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
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items

class ScheduleWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val todayIdx = ScheduleData.getTodayIndex()
        val tomorrowIdx = if (todayIdx == 7) 1 else todayIdx + 1
        
        val todayLessons = ScheduleData.schedule[todayIdx] ?: emptyList()
        val tomorrowLessons = ScheduleData.schedule[tomorrowIdx] ?: emptyList()

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(Color(0xFFF0F0F0))
                    .padding(12.dp)
            ) {
                Text(
                    text = "📅 Сегодня (${ScheduleData.daysOfWeek[todayIdx - 1]})",
                    style = TextStyle(fontWeight = FontWeight.Bold, color = Color.Black, fontSize = 16.sp)
                )
                Spacer(modifier = GlanceModifier.height(8.dp))
                
                if (todayLessons.isEmpty()) {
                    Text("Уроков нет 🎉", style = TextStyle(color = Color.Gray))
                } else {
                    LazyColumn {
                        items(todayLessons) { lesson ->
                            LessonRow(context, lesson)
                            Spacer(modifier = GlanceModifier.height(4.dp))
                        }
                    }
                }

                Spacer(modifier = GlanceModifier.height(16.dp))
                
                Text(
                    text = "📅 Завтра (${ScheduleData.daysOfWeek[tomorrowIdx - 1]})",
                    style = TextStyle(fontWeight = FontWeight.Bold, color = Color.Black, fontSize = 16.sp)
                )
                Spacer(modifier = GlanceModifier.height(8.dp))
                
                if (tomorrowLessons.isEmpty()) {
                    Text("Уроков нет 🎉", style = TextStyle(color = Color.Gray))
                } else {
                    LazyColumn {
                        items(tomorrowLessons) { lesson ->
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
                .background(Color.White)
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "${lesson.time} | ${lesson.subject} (${lesson.room})",
                    style = TextStyle(color = Color.Black, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                )
                if (hw.isNotEmpty()) {
                    Text(
                        text = "📝 ДЗ: $hw",
                        style = TextStyle(color = Color(0xFF0066CC), fontSize = 12.sp)
                    )
                }
            }
            Box(
                modifier = GlanceModifier
                    .background(Color(0xFFE0E0E0))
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
                Text("➕ ДЗ", style = TextStyle(fontSize = 12.sp, color = Color.Black))
            }
        }
    }
}
