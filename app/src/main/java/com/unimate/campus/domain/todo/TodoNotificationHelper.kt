package com.unimate.campus.domain.todo

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.core.app.NotificationCompat
import com.unimate.campus.MainActivity
import com.unimate.campus.R
import com.unimate.campus.data.db.TodoEntity
import com.unimate.campus.domain.alarm.AlarmScheduler
import com.unimate.campus.service.TodoReminderReceiver
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object TodoNotificationHelper {

    const val COLOR_LOW_SLATE = 0xFF64748B.toInt()
    const val COLOR_NORMAL_YELLOW = 0xFFF59E0B.toInt()
    const val COLOR_URGENT_RED = 0xFFDC2626.toInt()

    private const val PINNED_NOTIF_BASE = 70000
    private const val PINNED_NOTIF_MAX = 80000
    private const val ALERT_NOTIF_OFFSET = 60000
    private const val GROUP_PINNED_TODOS = "unimate_pinned_todos"

    fun priorityColorArgb(priority: Int): Int = when (priority) {
        2 -> COLOR_URGENT_RED
        1 -> COLOR_NORMAL_YELLOW
        else -> COLOR_LOW_SLATE
    }

    fun priorityTag(priority: Int): String = when (priority) {
        2 -> "紧急"
        1 -> "普通"
        else -> "低优"
    }

    fun syncPinnedOngoingNotifications(
        context: Context,
        pinnedTodos: List<TodoEntity>
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val expectedIds = pinnedTodos.map { PINNED_NOTIF_BASE + it.id.toInt() }.toSet()

        nm.activeNotifications.forEach { sbn ->
            if (sbn.id in PINNED_NOTIF_BASE until PINNED_NOTIF_MAX && sbn.id !in expectedIds) {
                nm.cancel(sbn.id)
            }
        }

        val timeFmt = DateTimeFormatter.ofPattern("M/d HH:mm")
        pinnedTodos.forEach { todo ->
            val notifId = PINNED_NOTIF_BASE + todo.id.toInt()
            val colorArgb = priorityColorArgb(todo.priority)
            val badgeText = if (todo.priority == 2) "急" else "办"
            val largeIcon = createPriorityBadgeBitmap(colorArgb, badgeText)

            val titlePrefix = if (todo.priority == 2) "【紧急待办】" else "【普通待办】"
            val subtitle = buildString {
                if (todo.linkedCourseName.isNotBlank()) append("[${todo.linkedCourseName}] ")
                todo.dueDateTimeMillis?.let { millis ->
                    val dt = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDateTime()
                    append("截止 ${dt.format(timeFmt)}")
                }
                if (todo.priority == 2 && todo.reminderEnabled) {
                    if (isNotEmpty()) append(" · ")
                    append(TodoReminderCalculator.formatUrgentFrequency(todo.urgentIntervalHours, todo.urgentRepeatCount))
                }
                if (todo.description.isNotBlank()) {
                    if (isNotEmpty()) append(" · ")
                    append(todo.description)
                }
                if (isEmpty()) append("待完成（点击查看或直接标为已完成）")
            }

            val notification = NotificationCompat.Builder(context, AlarmScheduler.CHANNEL_TODO_ONGOING)
                .setSmallIcon(R.drawable.ic_launcher_monochrome)
                .setLargeIcon(largeIcon)
                .setColor(colorArgb)
                .setColorized(true)
                .setContentTitle("$titlePrefix${todo.title}")
                .setContentText(subtitle)
                .setStyle(NotificationCompat.BigTextStyle().bigText(subtitle))
                .setOngoing(true)
                .setAutoCancel(false)
                .setOnlyAlertOnce(true)
                .setPriority(
                    if (todo.priority == 2) NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_LOW
                )
                .setGroup(GROUP_PINNED_TODOS)
                .setContentIntent(buildOpenAppPendingIntent(context, todo.id))
                .addAction(0, "标为已完成", buildMarkDonePendingIntent(context, todo.id))
                .build()

            nm.notify(notifId, notification)
        }
    }

    fun showTodoAlertNotification(
        context: Context,
        todo: TodoEntity,
        isUrgentRepeat: Boolean
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val isUrgent = todo.priority == 2
        val channelId = if (isUrgent) AlarmScheduler.CHANNEL_TODO_URGENT else AlarmScheduler.CHANNEL_TODO
        val colorArgb = priorityColorArgb(todo.priority)
        val badgeText = when (todo.priority) {
            2 -> "急"
            1 -> "办"
            else -> "记"
        }

        val titlePrefix = when {
            isUrgent && isUrgentRepeat -> "【紧急循环提醒】"
            isUrgent -> "【紧急待办提醒】"
            todo.priority == 1 -> "【待办提醒】"
            else -> ""
        }

        val contentText = buildString {
            if (todo.linkedCourseName.isNotBlank()) append("[${todo.linkedCourseName}] ")
            if (isUrgent && isUrgentRepeat) {
                append(TodoReminderCalculator.formatUrgentFrequency(todo.urgentIntervalHours, todo.urgentRepeatCount))
                if (todo.description.isNotBlank()) append(" · ${todo.description}")
            } else {
                append(todo.description.ifBlank { "该待办事项即将到期，请及时处理" })
            }
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setLargeIcon(createPriorityBadgeBitmap(colorArgb, badgeText))
            .setColor(colorArgb)
            .setColorized(true)
            .setContentTitle("$titlePrefix${todo.title}")
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(buildOpenAppPendingIntent(context, todo.id))
            .addAction(0, "标为已完成", buildMarkDonePendingIntent(context, todo.id))
            .build()

        nm.notify(ALERT_NOTIF_OFFSET + todo.id.toInt(), notification)
    }

    fun cancelTodoNotifications(context: Context, todoId: Long) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(ALERT_NOTIF_OFFSET + todoId.toInt())
        nm.cancel(PINNED_NOTIF_BASE + todoId.toInt())
    }

    private fun buildOpenAppPendingIntent(context: Context, todoId: Long): PendingIntent {
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            40000 + todoId.toInt(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildMarkDonePendingIntent(context: Context, todoId: Long): PendingIntent {
        val doneIntent = Intent(context, TodoReminderReceiver::class.java).apply {
            action = TodoReminderReceiver.ACTION_MARK_DONE
            putExtra(TodoReminderReceiver.EXTRA_TODO_ID, todoId)
        }
        return PendingIntent.getBroadcast(
            context,
            45000 + todoId.toInt(),
            doneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createPriorityBadgeBitmap(colorArgb: Int, text: String): Bitmap {
        val size = 96
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorArgb
            style = Paint.Style.FILL
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, circlePaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 44f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        val fontMetrics = textPaint.fontMetrics
        val baseline = size / 2f - (fontMetrics.ascent + fontMetrics.descent) / 2f
        canvas.drawText(text, size / 2f, baseline, textPaint)
        return bitmap
    }
}
