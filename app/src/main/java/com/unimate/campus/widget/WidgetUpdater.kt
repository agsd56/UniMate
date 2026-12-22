package com.unimate.campus.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent

object WidgetUpdater {

    fun refreshAllWidgets(context: Context) {
        refreshProvider(context, TodayTimetableWidgetProvider::class.java)
        refreshProvider(context, CampusSummaryWidgetProvider::class.java)
    }

    private fun refreshProvider(context: Context, cls: Class<*>) {
        val manager = AppWidgetManager.getInstance(context)
        val component = ComponentName(context, cls)
        val ids = manager.getAppWidgetIds(component)
        if (ids.isNotEmpty()) {
            val intent = Intent(context, cls).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(intent)
        }
    }

    fun requestPinTimetableWidget(context: Context): Boolean {
        return requestPin(context, TodayTimetableWidgetProvider::class.java)
    }

    fun requestPinSummaryWidget(context: Context): Boolean {
        return requestPin(context, CampusSummaryWidgetProvider::class.java)
    }

    private fun requestPin(context: Context, cls: Class<*>): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        return runCatching {
            manager.requestPinAppWidget(ComponentName(context, cls), null, null)
        }.getOrDefault(false)
    }
}
