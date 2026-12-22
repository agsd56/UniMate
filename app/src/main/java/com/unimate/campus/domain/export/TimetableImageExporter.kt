package com.unimate.campus.domain.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.unimate.campus.data.db.CourseEntity
import com.unimate.campus.data.prefs.TimetableBackgroundConfig
import com.unimate.campus.domain.model.SectionTime
import com.unimate.campus.ui.theme.CourseDarkPalettes
import com.unimate.campus.ui.theme.CourseLightPalettes
import java.io.File
import java.io.OutputStream
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

object TimetableImageExporter {

    private const val WIDTH = 1080
    private const val HEIGHT = 1920

    private val DAY_LABELS = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

    fun exportToStream(
        outputStream: OutputStream,
        week: Int,
        semesterName: String,
        studentName: String,
        semesterStartDate: LocalDate,
        courses: List<CourseEntity>,
        sectionTimes: List<SectionTime>,
        backgroundConfig: TimetableBackgroundConfig,
        showNonCurrentWeek: Boolean,
        isDark: Boolean
    ) {
        val bitmap = renderBitmap(
            week = week,
            semesterName = semesterName,
            studentName = studentName,
            semesterStartDate = semesterStartDate,
            courses = courses,
            sectionTimes = sectionTimes,
            backgroundConfig = backgroundConfig,
            showNonCurrentWeek = showNonCurrentWeek,
            isDark = isDark
        )
        try {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
        } finally {
            bitmap.recycle()
        }
    }

    fun exportToShareableUri(
        context: Context,
        week: Int,
        semesterName: String,
        studentName: String,
        semesterStartDate: LocalDate,
        courses: List<CourseEntity>,
        sectionTimes: List<SectionTime>,
        backgroundConfig: TimetableBackgroundConfig,
        showNonCurrentWeek: Boolean,
        isDark: Boolean
    ): Uri {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "unimate_timetable_w${week}.png")
        file.outputStream().use { out ->
            exportToStream(
                outputStream = out,
                week = week,
                semesterName = semesterName,
                studentName = studentName,
                semesterStartDate = semesterStartDate,
                courses = courses,
                sectionTimes = sectionTimes,
                backgroundConfig = backgroundConfig,
                showNonCurrentWeek = showNonCurrentWeek,
                isDark = isDark
            )
        }
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    private fun renderBitmap(
        week: Int,
        semesterName: String,
        studentName: String,
        semesterStartDate: LocalDate,
        courses: List<CourseEntity>,
        sectionTimes: List<SectionTime>,
        backgroundConfig: TimetableBackgroundConfig,
        showNonCurrentWeek: Boolean,
        isDark: Boolean
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        drawBackground(canvas, backgroundConfig, isDark)

        val primaryText = if (isDark) 0xFFE3E1E9.toInt() else 0xFF1A1B21.toInt()
        val secondaryText = if (isDark) 0xFFC7C5D0.toInt() else 0xFF46464F.toInt()
        val gridLineColor = if (isDark) 0x33FFFFFF else 0x22000000
        val headerBg = if (isDark) 0xCC1A1B21.toInt() else 0xCCFFFFFF.toInt()

        // Top Header
        val headerHeight = 156f
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), headerHeight, Paint().apply { color = headerBg })

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryText
            textSize = 44f
            typeface = Typeface.DEFAULT_BOLD
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryText
            textSize = 26f
        }
        val weekStart = semesterStartDate
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .plusWeeks((week - 1).toLong())
        val weekEnd = weekStart.plusDays(6)

        val titleStr = "第 $week 周课表" + if (studentName.isNotBlank()) " · $studentName" else ""
        val subStr = "$semesterName   ${weekStart.monthValue}/${weekStart.dayOfMonth} - ${weekEnd.monthValue}/${weekEnd.dayOfMonth}"
        canvas.drawText(titleStr, 36f, 70f, titlePaint)
        canvas.drawText(subStr, 36f, 118f, subtitlePaint)

        // Day Header Strip
        val leftColWidth = 86f
        val dayColWidth = (WIDTH - leftColWidth) / 7f
        val dayHeaderTop = headerHeight
        val dayHeaderHeight = 82f
        canvas.drawRect(0f, dayHeaderTop, WIDTH.toFloat(), dayHeaderTop + dayHeaderHeight, Paint().apply {
            color = if (isDark) 0xB31E1F25.toInt() else 0xB3F4F3FA.toInt()
        })

        val dayLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryText
            textSize = 25f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        val dayDatePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryText
            textSize = 21f
            textAlign = Paint.Align.CENTER
        }

        canvas.drawText("${weekStart.monthValue}月", leftColWidth / 2f, dayHeaderTop + 50f, dayLabelPaint)
        for (i in 0..6) {
            val date = weekStart.plusDays(i.toLong())
            val cx = leftColWidth + dayColWidth * (i + 0.5f)
            canvas.drawText(DAY_LABELS[i], cx, dayHeaderTop + 36f, dayLabelPaint)
            canvas.drawText("${date.dayOfMonth}", cx, dayHeaderTop + 66f, dayDatePaint)
        }

        // Grid & Sections
        val maxSection = maxOf(12, courses.maxOfOrNull { it.endSection } ?: 12)
        val gridTop = dayHeaderTop + dayHeaderHeight
        val footerHeight = 46f
        val gridHeight = HEIGHT - gridTop - footerHeight
        val slotHeight = gridHeight / maxSection

        val linePaint = Paint().apply {
            color = gridLineColor
            strokeWidth = 1.5f
        }
        val secNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryText
            textSize = 23f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        val secTimePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryText
            textSize = 17f
            textAlign = Paint.Align.CENTER
        }

        for (sec in 1..maxSection) {
            val y = gridTop + (sec - 1) * slotHeight
            val st = sectionTimes.firstOrNull { it.section == sec }
            canvas.drawText("$sec", leftColWidth / 2f, y + slotHeight * 0.44f, secNumPaint)
            if (st != null) {
                canvas.drawText(st.formattedStart(), leftColWidth / 2f, y + slotHeight * 0.72f, secTimePaint)
            }
            canvas.drawLine(0f, y + slotHeight, WIDTH.toFloat(), y + slotHeight, linePaint)
        }

        // Course Cards
        val palettes = if (isDark) CourseDarkPalettes else CourseLightPalettes
        val cardAlphaInt = if (backgroundConfig.hasBackground) {
            (backgroundConfig.cardAlpha * 255).toInt().coerceIn(130, 255)
        } else {
            255
        }

        for (day in 1..7) {
            val dayCourses = courses.filter { it.dayOfWeek == day }.groupBy { it.startSection to it.endSection }
            dayCourses.forEach { (slot, list) ->
                val active = list.filter { it.isInWeek(week) }
                val visible = if (active.isNotEmpty()) active else if (showNonCurrentWeek) list else emptyList()
                if (visible.isEmpty()) return@forEach

                val course = visible.first()
                val inWeek = course.isInWeek(week)
                val palette = palettes[((course.colorIndex % palettes.size) + palettes.size) % palettes.size]

                val left = leftColWidth + (day - 1) * dayColWidth + 5f
                val right = left + dayColWidth - 10f
                val top = gridTop + (slot.first - 1) * slotHeight + 5f
                val bottom = gridTop + slot.second * slotHeight - 5f
                val rect = RectF(left, top, right, bottom)

                val bgArgb = if (inWeek) {
                    applyAlpha(palette.container.toArgb(), cardAlphaInt)
                } else {
                    applyAlpha(if (isDark) 0xFF292A2F.toInt() else 0xFFE8E7EF.toInt(), (cardAlphaInt * 0.75f).toInt())
                }
                val fgArgb = if (inWeek) palette.onContainer.toArgb() else secondaryText

                canvas.drawRoundRect(rect, 18f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgArgb })

                val textWidth = (rect.width() - 16f).toInt().coerceAtLeast(20)
                val bodyText = buildString {
                    if (!inWeek) append("[非本周]")
                    append(course.name)
                    if (course.location.isNotBlank()) append("\n@${course.location}")
                    if (course.teacher.isNotBlank()) append("\n${course.teacher}")
                }
                val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = fgArgb
                    textSize = 20f
                    typeface = Typeface.DEFAULT_BOLD
                }
                val layout = StaticLayout.Builder
                    .obtain(bodyText, 0, bodyText.length, tp, textWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(2f, 1.05f)
                    .build()

                canvas.save()
                canvas.clipRect(rect)
                canvas.translate(rect.left + 8f, rect.top + 8f)
                layout.draw(canvas)
                canvas.restore()
            }
        }

        // Footer watermark
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryText
            textSize = 20f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("校园助手 UniMate 生成", WIDTH / 2f, HEIGHT - 16f, footerPaint)

        return bitmap
    }

    private fun drawBackground(
        canvas: Canvas,
        config: TimetableBackgroundConfig,
        isDark: Boolean
    ) {
        val baseColor = if (isDark) 0xFF121318.toInt() else 0xFFFAF8FF.toInt()
        canvas.drawColor(baseColor)

        if (!config.hasBackground) return

        if (config.presetId == TimetableBackgroundConfig.PRESET_CUSTOM_IMAGE && config.customImagePath.isNotBlank()) {
            val bmp = decodeImage(config.customImagePath)
            if (bmp != null) {
                drawCenterCropBitmap(canvas, bmp)
                bmp.recycle()
            }
        } else {
            val colors = presetGradientColors(config.presetId, isDark)
            if (colors != null) {
                val shader = LinearGradient(
                    0f, 0f, 0f, HEIGHT.toFloat(),
                    colors, null, Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), Paint().apply { this.shader = shader })
            }
        }

        val scrimAlphaInt = (config.scrimAlpha * 255).toInt().coerceIn(0, 255)
        canvas.drawColor(applyAlpha(baseColor, scrimAlphaInt))
    }

    private fun drawCenterCropBitmap(canvas: Canvas, bmp: Bitmap) {
        val srcRatio = bmp.width.toFloat() / bmp.height.toFloat()
        val dstRatio = WIDTH.toFloat() / HEIGHT.toFloat()
        val srcRect = if (srcRatio > dstRatio) {
            val cropW = (bmp.height * dstRatio).toInt()
            val left = (bmp.width - cropW) / 2
            Rect(left, 0, left + cropW, bmp.height)
        } else {
            val cropH = (bmp.width / dstRatio).toInt()
            val top = (bmp.height - cropH) / 2
            Rect(0, top, bmp.width, top + cropH)
        }
        canvas.drawBitmap(bmp, srcRect, Rect(0, 0, WIDTH, HEIGHT), Paint(Paint.FILTER_BITMAP_FLAG))
    }

    private fun presetGradientColors(presetId: String, isDark: Boolean): IntArray? = when (presetId) {
        TimetableBackgroundConfig.PRESET_SKY_BLUE -> if (isDark) intArrayOf(0xFF0C2338.toInt(), 0xFF143554.toInt(), 0xFF091826.toInt())
        else intArrayOf(0xFFE0F2FE.toInt(), 0xFFBAE6FD.toInt(), 0xFFF0F9FF.toInt())
        TimetableBackgroundConfig.PRESET_SAKURA -> if (isDark) intArrayOf(0xFF3B1528.toInt(), 0xFF4F1D37.toInt(), 0xFF230E19.toInt())
        else intArrayOf(0xFFFCE7F3.toInt(), 0xFFFBCFE8.toInt(), 0xFFFFF1F2.toInt())
        TimetableBackgroundConfig.PRESET_MINT -> if (isDark) intArrayOf(0xFF0B2D24.toInt(), 0xFF134436.toInt(), 0xFF071D17.toInt())
        else intArrayOf(0xFFD1FAE5.toInt(), 0xFFA7F3D0.toInt(), 0xFFECFDF5.toInt())
        TimetableBackgroundConfig.PRESET_TWILIGHT -> if (isDark) intArrayOf(0xFF1F163B.toInt(), 0xFF2D2154.toInt(), 0xFF14172E.toInt())
        else intArrayOf(0xFFEDE9FE.toInt(), 0xFFDDD6FE.toInt(), 0xFFE0E7FF.toInt())
        TimetableBackgroundConfig.PRESET_PEACH -> if (isDark) intArrayOf(0xFF3A1D0E.toInt(), 0xFF4E2914.toInt(), 0xFF241209.toInt())
        else intArrayOf(0xFFFFEDD5.toInt(), 0xFFFED7AA.toInt(), 0xFFFFF7ED.toInt())
        else -> null
    }

    private fun decodeImage(path: String): Bitmap? {
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(file)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    val maxDim = maxOf(info.size.width, info.size.height)
                    if (maxDim > 1920) {
                        val scale = 1920f / maxDim
                        decoder.setTargetSize(
                            (info.size.width * scale).toInt().coerceAtLeast(1),
                            (info.size.height * scale).toInt().coerceAtLeast(1)
                        )
                    }
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            } else {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, opts)
                var sample = 1
                while (maxOf(opts.outWidth, opts.outHeight) / sample > 1920) sample *= 2
                BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
            }
        }.getOrNull()
    }

    private fun applyAlpha(argb: Int, alpha: Int): Int {
        return (alpha.coerceIn(0, 255) shl 24) or (argb and 0x00FFFFFF)
    }
}
