package com.unimate.campus.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.view.View
import android.widget.RemoteViews
import com.unimate.campus.MainActivity
import com.unimate.campus.R
import com.unimate.campus.UniMateApp
import com.unimate.campus.data.db.CourseEntity
import com.unimate.campus.data.prefs.ThemeMode
import com.unimate.campus.domain.alarm.SmartAlarmCalculator
import com.unimate.campus.domain.model.SectionTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class TodayTimetableWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        val app = context.applicationContext as UniMateApp
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = app.container.userPreferences.preferencesFlow.first()
                val courses = app.container.courseRepository.getAllOnce()
                val today = LocalDate.now()
                val week = SmartAlarmCalculator.weekNumberForDate(prefs.semesterStartDate, today)
                val todayCourses = if (week in 1..prefs.totalWeeks) {
                    courses.filter { it.dayOfWeek == today.dayOfWeek.value && it.isInWeek(week) }
                        .sortedWith(
                            compareBy<CourseEntity>(
                                {
                                    SectionTime.resolveCourseStart(it.startSection, prefs.sectionTimes)
                                        ?: LocalTime.MAX
                                },
                                { it.startSection }
                            )
                        )
                } else {
                    emptyList()
                }
                val dateTitle = today.format(DateTimeFormatter.ofPattern("M月d日 E"))

                val launchIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val launchPending = PendingIntent.getActivity(
                    context,
                    81001,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val isSystemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                    Configuration.UI_MODE_NIGHT_YES
                val isDark = when (prefs.themeMode) {
                    ThemeMode.DARK -> true
                    ThemeMode.LIGHT -> false
                    ThemeMode.SYSTEM -> isSystemDark
                }

                val cardBgRes = if (isDark) R.drawable.widget_bg_card_dark else R.drawable.widget_bg_card
                val pillBgRes = if (isDark) R.drawable.widget_bg_accent_pill_dark else R.drawable.widget_bg_accent_pill
                val subpanelBgRes = if (isDark) R.drawable.widget_bg_subpanel_dark else R.drawable.widget_bg_subpanel_normal

                val titleColor = if (isDark) 0xFFE3E1E9.toInt() else 0xFF1A1B21.toInt()
                val pillTextColor = if (isDark) 0xFFDEE1FF.toInt() else 0xFF001159.toInt()
                val primaryRowColor = if (isDark) 0xFFE3E1E9.toInt() else 0xFF1A1B21.toInt()
                val secondaryTextColor = if (isDark) 0xFFC7C5D0.toInt() else 0xFF46464F.toInt()

                val rowIds = listOf(R.id.tv_course_1, R.id.tv_course_2, R.id.tv_course_3, R.id.tv_course_4)

                appWidgetIds.forEach { widgetId ->
                    val views = RemoteViews(context.packageName, R.layout.widget_today_timetable)
                    views.setOnClickPendingIntent(R.id.widget_root, launchPending)

                    views.setInt(R.id.widget_root, "setBackgroundResource", cardBgRes)
                    views.setInt(R.id.tv_widget_week, "setBackgroundResource", pillBgRes)
                    views.setInt(R.id.layout_course_box, "setBackgroundResource", subpanelBgRes)
                    views.setInt(R.id.iv_widget_divider, "setBackgroundResource", R.drawable.widget_divider_normal)

                    views.setTextColor(R.id.tv_widget_title, titleColor)
                    views.setTextColor(R.id.tv_widget_week, pillTextColor)
                    views.setTextColor(R.id.tv_empty_courses, secondaryTextColor)
                    rowIds.forEachIndexed { idx, rowId ->
                        views.setTextColor(rowId, if (idx == 3) secondaryTextColor else primaryRowColor)
                    }

                    views.setTextViewText(R.id.tv_widget_title, "今日课表 · $dateTitle")
                    views.setTextViewText(R.id.tv_widget_week, "第${week.coerceAtLeast(1)}周")

                    if (todayCourses.isEmpty()) {
                        views.setViewVisibility(R.id.tv_empty_courses, View.VISIBLE)
                        views.setViewVisibility(R.id.layout_course_list, View.GONE)
                        val emptyText = if (courses.isEmpty()) {
                            "尚未导入课表，点击打开校园助手导入"
                        } else {
                            "今日无课，自由安排"
                        }
                        views.setTextViewText(R.id.tv_empty_courses, emptyText)
                    } else {
                        views.setViewVisibility(R.id.tv_empty_courses, View.GONE)
                        views.setViewVisibility(R.id.layout_course_list, View.VISIBLE)

                        rowIds.forEachIndexed { idx, viewId ->
                            if (idx < todayCourses.size) {
                                if (idx == 3 && todayCourses.size > 4) {
                                    views.setViewVisibility(viewId, View.VISIBLE)
                                    views.setTextViewText(viewId, "还有 ${todayCourses.size - 3} 节课，点击查看全部")
                                } else {
                                    val c = todayCourses[idx]
                                    val startStr = SectionTime.formatCourseStart(c.startSection, prefs.sectionTimes)
                                    val locStr = if (c.location.isNotBlank()) " @${c.location}" else ""
                                    views.setViewVisibility(viewId, View.VISIBLE)
                                    views.setTextViewText(
                                        viewId,
                                        "第${c.startSection}-${c.endSection}节 $startStr  ${c.name}$locStr"
                                    )
                                }
                            } else {
                                views.setViewVisibility(viewId, View.GONE)
                            }
                        }
                    }

                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
