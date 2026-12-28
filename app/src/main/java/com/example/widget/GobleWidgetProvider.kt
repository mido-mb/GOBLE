package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R

class GobleWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_goble)
            views.setOnClickPendingIntent(R.id.widget_ask_btn, launchPendingIntent(context, "chat", 101))
            views.setOnClickPendingIntent(R.id.widget_voice_btn, launchPendingIntent(context, "voice", 102))
            views.setOnClickPendingIntent(R.id.widget_camera_btn, launchPendingIntent(context, "camera", 103))
            appWidgetManager.updateAppWidget(id, views)
        }
    }

    private fun launchPendingIntent(context: Context, action: String, reqCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("goble_action", action)
        }
        return PendingIntent.getActivity(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
