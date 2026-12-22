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
import com.unimate.campus.data.db.TodoEntity
import com.unimate.campus.data.prefs.ThemeMode
import com.unimate.campus.domain.alarm.SmartAlarmCalculator
import com.unimate.campus.domain.expense.ExpenseSummaryCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

class CampusSummaryWidgetProvider : AppWidgetProvider() {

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
                val now = LocalDateTime.now()
                val today = now.toLocalDate()
                val ym = YearMonth.from(today)

                val monthExpenses = app.container.expenseRepository.observeMonth(ym).first()
                val summary = ExpenseSummaryCalculator.calculate(
                    baseBudgetCents = prefs.monthlyBudgetCents,
                    items = monthExpenses,
                    yearMonth = ym,
                    today = today
                )

                val plans = SmartAlarmCalculator.computeSevenDayPlans(
                    today = today,
                    semesterStartDate = prefs.semesterStartDate,
                    totalWeeks = prefs.totalWeeks,
                    courses = courses,
                    sectionTimes = prefs.sectionTimes,
                    settings = prefs.smartAlarm
                )
                val nextAlarm = if (prefs.smartAlarm.enabled) {
                    SmartAlarmCalculator.findNextTrigger(plans, now)
                } else null

                val pendingTodos = app.container.todoRepository.getAllOnce()
                    .filter { !it.isCompleted }
                    .sortedWith(
                        compareByDescending<TodoEntity> { it.priority }
                            .thenBy { it.dueDateTimeMillis ?: Long.MAX_VALUE }
                    )

                val launchIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val launchPending = PendingIntent.getActivity(
                    context,
                    81002,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
                val remainingStr = if (summary.remainingBudgetCents >= 0L) {
                    "¥${formatCentsShort(summary.remainingBudgetCents)}"
                } else {
                    "-¥${formatCentsShort(-summary.remainingBudgetCents)}"
                }
                val alarmStr = if (nextAlarm != null) {
                    "闹钟 ${nextAlarm.triggerDateTime.toLocalTime().format(timeFmt)}"
                } else {
                    "暂无早课闹钟"
                }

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

                val remainingColor = if (isDark) 0xFFBAC3FF.toInt() else 0xFF3F51B5.toInt()
                val pillTextColor = if (isDark) 0xFFDEE1FF.toInt() else 0xFF001159.toInt()
                val primaryTextColor = if (isDark) 0xFFE3E1E9.toInt() else 0xFF1A1B21.toInt()
                val secondaryTextColor = if (isDark) 0xFFC7C5D0.toInt() else 0xFF46464F.toInt()

                appWidgetIds.forEach { widgetId ->
                    val views = RemoteViews(context.packageName, R.layout.widget_campus_summary)
                    views.setOnClickPendingIntent(R.id.widget_summary_root, launchPending)

                    views.setInt(R.id.widget_summary_root, "setBackgroundResource", cardBgRes)
                    views.setInt(R.id.tv_summary_alarm, "setBackgroundResource", pillBgRes)
                    views.setInt(R.id.layout_summary_todos, "setBackgroundResource", subpanelBgRes)
                    views.setInt(R.id.iv_summary_divider, "setBackgroundResource", R.drawable.widget_divider_normal)

                    views.setTextColor(R.id.tv_summary_label, secondaryTextColor)
                    views.setTextColor(R.id.tv_summary_remaining, remainingColor)
                    views.setTextColor(R.id.tv_summary_alarm, pillTextColor)
                    views.setTextColor(R.id.tv_summary_expense_line, secondaryTextColor)
                    views.setTextColor(R.id.tv_summary_todo_1, primaryTextColor)
                    views.setTextColor(R.id.tv_summary_todo_2, secondaryTextColor)

                    views.setTextViewText(R.id.tv_summary_label, "本月剩余生活费")
                    views.setTextViewText(R.id.tv_summary_remaining, remainingStr)
                    views.setTextViewText(R.id.tv_summary_alarm, alarmStr)
                    views.setTextViewText(
                        R.id.tv_summary_expense_line,
                        "本月已支 ¥${formatCentsShort(summary.totalExpenseCents)} · 日均可花 ¥${formatCentsShort(summary.dailyAllowanceCents)}"
                    )

                    if (pendingTodos.isEmpty()) {
                        views.setTextViewText(R.id.tv_summary_todo_1, "待办：暂无未完成事项")
                        views.setViewVisibility(R.id.tv_summary_todo_2, View.GONE)
                    } else {
                        val first = pendingTodos[0]
                        val pTag = when (first.priority) {
                            2 -> "[紧急]"
                            1 -> "[普通]"
                            else -> "[待办]"
                        }
                        views.setTextViewText(R.id.tv_summary_todo_1, "$pTag ${first.title}")
                        if (pendingTodos.size > 1) {
                            val second = pendingTodos[1]
                            val pTag2 = when (second.priority) {
                                2 -> "[紧急]"
                                1 -> "[普通]"
                                else -> "[待办]"
                            }
                            views.setViewVisibility(R.id.tv_summary_todo_2, View.VISIBLE)
                            views.setTextViewText(
                                R.id.tv_summary_todo_2,
                                "$pTag2 ${second.title}" + if (pendingTodos.size > 2) " 等${pendingTodos.size}项" else ""
                            )
                        } else {
                            views.setViewVisibility(R.id.tv_summary_todo_2, View.GONE)
                        }
                    }

                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun formatCentsShort(cents: Long): String {
        return if (cents % 100L == 0L) {
            String.format(Locale.CHINA, "%.0f", cents / 100.0)
        } else {
            String.format(Locale.CHINA, "%.2f", cents / 100.0)
        }
    }
}
