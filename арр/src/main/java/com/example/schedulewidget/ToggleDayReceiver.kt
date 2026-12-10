package com.example.schedulewidget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ToggleDayReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
        val currentState = prefs.getInt("show_tomorrow", 0)
        
        // Переключаем состояние: 0 = Сегодня, 1 = Завтра
        prefs.edit().putInt("show_tomorrow", if (currentState == 0) 1 else 0).apply()
        
        // Обновляем виджет
        CoroutineScope(Dispatchers.IO).launch {
            ScheduleWidget().updateAll(context)
        }
    }
}
