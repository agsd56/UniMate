package com.unimate.campus.ui.timetable

import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.unimate.campus.data.db.CourseEntity
import com.unimate.campus.data.prefs.TimetableBackgroundConfig
import com.unimate.campus.domain.model.SectionTime
import com.unimate.campus.domain.parser.ParsedTimetableResult
import com.unimate.campus.domain.parser.TimetableFileParser
import com.unimate.campus.ui.theme.LocalIsDarkTheme
import com.unimate.campus.ui.theme.courseCardPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

private val DAY_LABELS = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")
private val SLOT_HEIGHT = 56.dp
private val TIME_COL_WIDTH = 44.dp

private data class BackgroundPreset(
    val id: String,
    val label: String,
    val lightColors: List<Color>,
    val darkColors: List<Color>
)

private val BACKGROUND_PRESETS = listOf(
    BackgroundPreset(
        id = TimetableBackgroundConfig.PRESET_SKY_BLUE,
        label = "晴空浅蓝",
        lightColors = listOf(Color(0xFFE0F2FE), Color(0xFFBAE6FD), Color(0xFFF0F9FF)),
        darkColors = listOf(Color(0xFF0C2338), Color(0xFF143554), Color(0xFF091826))
    ),
    BackgroundPreset(
        id = TimetableBackgroundConfig.PRESET_SAKURA,
        label = "樱花粉韵",
        lightColors = listOf(Color(0xFFFCE7F3), Color(0xFFFBCFE8), Color(0xFFFFF1F2)),
        darkColors = listOf(Color(0xFF3B1528), Color(0xFF4F1D37), Color(0xFF230E19))
    ),
    BackgroundPreset(
        id = TimetableBackgroundConfig.PRESET_MINT,
        label = "薄荷晨露",
        lightColors = listOf(Color(0xFFD1FAE5), Color(0xFFA7F3D0), Color(0xFFECFDF5)),
        darkColors = listOf(Color(0xFF0B2D24), Color(0xFF134436), Color(0xFF071D17))
    ),
    BackgroundPreset(
        id = TimetableBackgroundConfig.PRESET_TWILIGHT,
        label = "暮色微光",
        lightColors = listOf(Color(0xFFEDE9FE), Color(0xFFDDD6FE), Color(0xFFE0E7FF)),
        darkColors = listOf(Color(0xFF1F163B), Color(0xFF2D2154), Color(0xFF14172E))
    ),
    BackgroundPreset(
        id = TimetableBackgroundConfig.PRESET_PEACH,
        label = "暖阳杏桃",
        lightColors = listOf(Color(0xFFFFEDD5), Color(0xFFFED7AA), Color(0xFFFFF7ED)),
        darkColors = listOf(Color(0xFF3A1D0E), Color(0xFF4E2914), Color(0xFF241209))
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimetableScreen(
    viewModel: TimetableViewModel,
    onOpenSettings: () -> Unit,
    onNavigateToAlarm: () -> Unit,
    onCreateTodoForCourse: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = LocalIsDarkTheme.current
    val hasEffectiveBg = state.backgroundConfig.hasBackground

    var showImportSheet by remember { mutableStateOf(false) }
    var showBackgroundSheet by remember { mutableStateOf(false) }
    var showWeekPickerSheet by remember { mutableStateOf(false) }
    var showBellScheduleDialog by remember { mutableStateOf(false) }
    var selectedSlotCourses by remember { mutableStateOf<List<CourseEntity>?>(null) }
    var editingCourse by remember { mutableStateOf<CourseEntity?>(null) }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            showImportSheet = false
            viewModel.parseUriForImport(uri)
        }
    }

    val openImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.saveCustomBackgroundImage(uri)
        }
    }

    val exportPngLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null) {
            viewModel.exportTimetablePngToUri(uri, isDark = isDark)
        }
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column(
                modifier = Modifier.background(
                    MaterialTheme.colorScheme.surface
                )
            ) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showWeekPickerSheet = true }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "第 ${state.selectedWeek} 周",
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.ArrowDropDown,
                                        contentDescription = "选择周次",
                                        modifier = Modifier.size(22.dp)
                                    )
                                    if (state.selectedWeek != state.currentActualWeek &&
                                        state.currentActualWeek in 1..state.totalWeeks
                                    ) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.tertiaryContainer,
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier.padding(start = 4.dp)
                                        ) {
                                            Text(
                                                text = "非本周",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                val sub = buildString {
                                    append(state.semesterName)
                                    if (state.studentName.isNotBlank()) append(" · ${state.studentName}")
                                }
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = { showBackgroundSheet = true }) {
                            Icon(Icons.Filled.Wallpaper, contentDescription = "课表背景")
                        }
                        IconButton(onClick = { showImportSheet = true }) {
                            Icon(Icons.Filled.FileUpload, contentDescription = "导入课表")
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(Icons.Filled.Settings, contentDescription = "设置")
                        }
                    }
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                    editingCourse = CourseEntity(
                        name = "",
                        dayOfWeek = LocalDate.now().dayOfWeek.value,
                        startSection = 1,
                        endSection = 2,
                        weeksCsv = (1..16).joinToString(","),
                        weekDescription = "1-16周",
                        colorIndex = 0
                    )
                }) { Icon(Icons.Filled.Add, contentDescription = "添加课程") }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TimetableBackgroundLayer(
                config = state.backgroundConfig
            )

            Column(modifier = Modifier.fillMaxSize()) {
                TodayQuickStatusBar(
                    state = state,
                    hasBackground = hasEffectiveBg,
                    onClickImport = { showImportSheet = true },
                    onClickAlarm = onNavigateToAlarm,
                    onClickBackToCurrentWeek = { viewModel.jumpToActualWeek() }
                )

                if (state.courses.isEmpty()) {
                    EmptyTimetableState(
                        onOpenImportSheet = { showImportSheet = true },
                        onAddCourseManually = {
                            editingCourse = CourseEntity(
                                name = "",
                                dayOfWeek = LocalDate.now().dayOfWeek.value,
                                startSection = 1,
                                endSection = 2,
                                weeksCsv = (1..16).joinToString(","),
                                weekDescription = "1-16周",
                                colorIndex = 0
                            )
                        }
                    )
                } else {
                    TimetableGrid(
                        selectedWeek = state.selectedWeek,
                        semesterStartDate = state.semesterStartDate,
                        showNonCurrentWeek = state.showNonCurrentWeek,
                        sectionTimes = state.sectionTimes,
                        courses = state.courses,
                        backgroundConfig = state.backgroundConfig,
                        hasEffectiveBg = hasEffectiveBg,
                        onSlotClick = { slotCourses -> selectedSlotCourses = slotCourses },
                        onTimeHeaderClick = { showBellScheduleDialog = true }
                    )
                }
            }
        }
    }

    if (showImportSheet) {
        ImportTimetableSheet(
            onDismiss = { showImportSheet = false },
            onPickFile = { openDocLauncher.launch(arrayOf("*/*")) },
            onOpenBellSchedule = {
                showImportSheet = false
                showBellScheduleDialog = true
            },
            onOpenBackground = {
                showImportSheet = false
                showBackgroundSheet = true
            },
            onSaveTimetableImage = {
                showImportSheet = false
                exportPngLauncher.launch("校园助手课表_第${state.selectedWeek}周.png")
            },
            onShareTimetableImage = {
                showImportSheet = false
                scope.launch {
                    viewModel.createShareableTimetableImageUri(isDark = isDark).onSuccess { shareUri ->
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "image/png"
                            putExtra(Intent.EXTRA_STREAM, shareUri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(intent, "分享第 ${state.selectedWeek} 周课表图片"))
                    }.onFailure { err ->
                        snackbarHostState.showSnackbar(err.message ?: "生成课表图片失败")
                    }
                }
            }
        )
    }

    if (showBackgroundSheet) {
        TimetableBackgroundSheet(
            config = state.backgroundConfig,
            hasEffectiveBg = hasEffectiveBg,
            onDismiss = { showBackgroundSheet = false },
            onPickImage = { openImageLauncher.launch(arrayOf("image/*")) },
            onSelectPreset = { viewModel.selectPresetBackground(it) },
            onScrimAlphaChange = { viewModel.setBackgroundScrimAlpha(it) },
            onCardAlphaChange = { viewModel.setCourseCardAlpha(it) },
            onReset = { viewModel.clearCustomBackground() }
        )
    }

    val preview = state.pendingImportPreview
    if (preview != null) {
        ImportPreviewDialog(
            sourceLabel = state.pendingImportSourceLabel,
            preview = preview,
            onDismiss = { viewModel.dismissImportPreview() },
            onConfirm = { replaceExisting, syncAlarm ->
                viewModel.confirmImport(replaceExisting, syncAlarm)
            }
        )
    }

    if (state.importErrorMessage != null) {
        AlertDialog(
            onDismissRequest = { viewModel.clearImportError() },
            title = { Text("课表解析提示") },
            text = { Text(state.importErrorMessage.orEmpty()) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearImportError() }) {
                    Text("知道了")
                }
            }
        )
    }

    if (showWeekPickerSheet) {
        WeekPickerSheet(
            selectedWeek = state.selectedWeek,
            actualWeek = state.currentActualWeek,
            totalWeeks = state.totalWeeks,
            semesterStartDate = state.semesterStartDate,
            showNonCurrentWeek = state.showNonCurrentWeek,
            onDismiss = { showWeekPickerSheet = false },
            onSelectWeek = { w ->
                viewModel.selectWeek(w)
                showWeekPickerSheet = false
            },
            onCalibrateCurrentWeek = { w ->
                viewModel.calibrateCurrentWeek(w)
                showWeekPickerSheet = false
            },
            onToggleShowNonCurrent = { viewModel.setShowNonCurrentWeek(it) },
            onSetStartDate = { date -> viewModel.setSemesterStartDate(date) }
        )
    }

    if (showBellScheduleDialog) {
        BellScheduleDialog(
            sectionTimes = state.sectionTimes,
            onDismiss = { showBellScheduleDialog = false },
            onSave = { updated ->
                viewModel.updateSectionTimes(updated)
                showBellScheduleDialog = false
            },
            onResetDefault = {
                viewModel.resetDefaultSectionTimes()
                showBellScheduleDialog = false
            }
        )
    }

    val slotCourses = selectedSlotCourses
    if (slotCourses != null && slotCourses.isNotEmpty()) {
        CourseDetailSheet(
            courses = slotCourses,
            selectedWeek = state.selectedWeek,
            sectionTimes = state.sectionTimes,
            onDismiss = { selectedSlotCourses = null },
            onEdit = { c ->
                selectedSlotCourses = null
                editingCourse = c
            },
            onDelete = { c ->
                viewModel.deleteCourse(c)
                selectedSlotCourses = null
            },
            onAddTodo = { c ->
                selectedSlotCourses = null
                onCreateTodoForCourse(c.name)
            },
            onOpenAlarm = {
                selectedSlotCourses = null
                onNavigateToAlarm()
            }
        )
    }

    val courseToEdit = editingCourse
    if (courseToEdit != null) {
        CourseEditorSheet(
            initial = courseToEdit,
            onDismiss = { editingCourse = null },
            onSave = { saved ->
                viewModel.saveCourse(saved)
                editingCourse = null
            }
        )
    }
}

@Composable
private fun TimetableBackgroundLayer(
    config: TimetableBackgroundConfig
) {
    if (!config.hasBackground) return

    val isDark = LocalIsDarkTheme.current

    if (config.presetId == TimetableBackgroundConfig.PRESET_CUSTOM_IMAGE && config.customImagePath.isNotBlank()) {
        val imageBitmap by produceState<ImageBitmap?>(initialValue = null, config.customImagePath) {
            value = withContext(Dispatchers.IO) {
                decodeBackgroundBitmap(config.customImagePath)
            }
        }
        val bmp = imageBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        val preset = BACKGROUND_PRESETS.firstOrNull { it.id == config.presetId }
        if (preset != null) {
            val colors = if (isDark) preset.darkColors else preset.lightColors
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(colors))
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface.copy(alpha = config.scrimAlpha))
    )
}

private fun decodeBackgroundBitmap(path: String): ImageBitmap? {
    val file = File(path)
    if (!file.exists()) return null
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(file)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val maxDim = maxOf(info.size.width, info.size.height)
                if (maxDim > 1600) {
                    val scale = 1600f / maxDim.toFloat()
                    decoder.setTargetSize(
                        (info.size.width * scale).toInt().coerceAtLeast(1),
                        (info.size.height * scale).toInt().coerceAtLeast(1)
                    )
                }
            }.asImageBitmap()
        } else {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, boundsOpts)
            var sampleSize = 1
            while (maxOf(boundsOpts.outWidth, boundsOpts.outHeight) / sampleSize > 1600) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeFile(path, decodeOpts)?.asImageBitmap()
        }
    }.getOrNull()
}

@Composable
private fun TodayQuickStatusBar(
    state: TimetableUiState,
    hasBackground: Boolean,
    onClickImport: () -> Unit,
    onClickAlarm: () -> Unit,
    onClickBackToCurrentWeek: () -> Unit
) {
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val isDark = LocalIsDarkTheme.current
    val barAlpha = if (hasBackground) 0.88f else 1f
    val barColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = barAlpha)
    val barBorder: BorderStroke? = null

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        color = barColor,
        border = barBorder
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val nextCourse = state.todayNextCourse
            Column(modifier = Modifier.weight(1f)) {
                if (state.courses.isEmpty()) {
                    Text(
                        text = "尚未导入课表",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "点击右上角导入教务系统的 .doc / .docx 课表",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (nextCourse != null) {
                    val rangeStr = SectionTime.formatCourseRange(nextCourse.startSection, nextCourse.endSection, state.sectionTimes)
                    Text(
                        text = "今日课程 · ${nextCourse.name}",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "第${nextCourse.startSection}-${nextCourse.endSection}节" +
                            (if (rangeStr.isNotBlank()) " $rangeStr" else "") +
                            if (nextCourse.location.isNotBlank()) " · @${nextCourse.location}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = "今日无课，自由安排",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = state.semesterRemark.ifBlank { "适合复习、运动或处理待办" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (state.selectedWeek != state.currentActualWeek &&
                state.currentActualWeek in 1..state.totalWeeks
            ) {
                FilledTonalButton(
                    onClick = onClickBackToCurrentWeek,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text("回本周", style = MaterialTheme.typography.labelMedium)
                }
            } else if (state.courses.isEmpty()) {
                FilledTonalButton(
                    onClick = onClickImport,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text("导入课表", style = MaterialTheme.typography.labelMedium)
                }
            } else {
                val nextAlarm = state.nextSmartAlarm
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.clickable(onClick = onClickAlarm)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Alarm,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (nextAlarm != null) {
                                nextAlarm.triggerDateTime.toLocalTime().format(timeFmt)
                            } else {
                                "闹钟"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyTimetableState(
    onOpenImportSheet: () -> Unit,
    onAddCourseManually: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
                modifier = Modifier.size(72.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "导入你的大学课表",
            style = MaterialTheme.typography.titleLarge
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "支持导入教务系统导出的 .doc (RTF/HTML) 与 .docx 课表文件，自动解析单双周、多段周次、教师和教室。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onOpenImportSheet,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.FileUpload, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("选择课表文件 (.doc / .docx)")
        }
        Spacer(modifier = Modifier.height(10.dp))
        FilledTonalButton(
            onClick = onAddCourseManually,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("手动添加课程")
        }
}

@Composable
private fun TimetableGrid(
    selectedWeek: Int,
    semesterStartDate: LocalDate,
    showNonCurrentWeek: Boolean,
    sectionTimes: List<SectionTime>,
    courses: List<CourseEntity>,
    backgroundConfig: TimetableBackgroundConfig,
    hasEffectiveBg: Boolean,
    onSlotClick: (List<CourseEntity>) -> Unit,
    onTimeHeaderClick: () -> Unit
) {
    val weekStartDate = remember(semesterStartDate, selectedWeek) {
        semesterStartDate
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .plusWeeks((selectedWeek - 1).toLong())
    }
    val today = LocalDate.now()
    val nowTime = LocalTime.now()
    val isDark = LocalIsDarkTheme.current
    val maxSection = maxOf(12, courses.maxOfOrNull { it.endSection } ?: 12)
    val verticalScroll = rememberScrollState()
    val hasBg = hasEffectiveBg
    val cardAlpha = if (hasBg) backgroundConfig.cardAlpha else 1f
    val headerBg = if (hasBg) MaterialTheme.colorScheme.surface.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surface
    val todayInDisplayedWeek = !today.isBefore(weekStartDate) && !today.isAfter(weekStartDate.plusDays(6))
    val currentTimeSectionPos = remember(nowTime, sectionTimes, maxSection, todayInDisplayedWeek) {
        if (todayInDisplayedWeek) currentTimeFractionY(nowTime, sectionTimes, maxSection) else null
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerBg)
                .padding(vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(TIME_COL_WIDTH)
                    .height(44.dp)
                    .clickable(onClick = onTimeHeaderClick),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${weekStartDate.monthValue}月",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            for (dayIndex in 0..6) {
                val date = weekStartDate.plusDays(dayIndex.toLong())
                val isToday = date == today
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .padding(horizontal = 1.5.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = if (isToday) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
                    } else {
                        Color.Transparent
                    },
                    border = null
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = DAY_LABELS[dayIndex],
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                color = if (isToday) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                        Text(
                            text = "${date.dayOfMonth}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isToday) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        Row(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(verticalScroll)
        ) {
            Column(
                modifier = Modifier
                    .width(TIME_COL_WIDTH)
                    .background(
                        if (hasBg) {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.36f)
                        } else {
                            Color.Transparent
                        }
                    )
            ) {
                for (sec in 1..maxSection) {
                    val st = sectionTimes.firstOrNull { it.section == sec }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(SLOT_HEIGHT)
                            .clickable(onClick = onTimeHeaderClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$sec",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (st != null) {
                                Text(
                                    text = st.formattedStart(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        lineHeight = 10.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(84.dp))
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(SLOT_HEIGHT * maxSection + 84.dp)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    for (day in 1..7) {
                        val dayDate = weekStartDate.plusDays((day - 1).toLong())
                        val isTodayCol = dayDate == today
                        val dayCourses = courses.filter { it.dayOfWeek == day }
                        val groupedBySlot = dayCourses.groupBy { it.startSection to it.endSection }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .then(
                                    if (false) {
                                        Modifier.background(
                                            Color.Transparent
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                for (sec in 1..maxSection) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(SLOT_HEIGHT)
                                    ) {
                                        HorizontalDivider(
                                            modifier = Modifier.align(Alignment.BottomCenter),
                                            thickness = 0.5.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(
                                                alpha = if (hasBg) 0.25f else 0.35f
                                            )
                                        )
                                    }
                                }
                            }

                            groupedBySlot.forEach { (slot, slotList) ->
                                val activeCourses = slotList.filter { it.isInWeek(selectedWeek) }
                                val visibleList = if (activeCourses.isNotEmpty()) {
                                    activeCourses + slotList.filterNot { it.isInWeek(selectedWeek) }
                                } else if (showNonCurrentWeek) {
                                    slotList
                                } else {
                                    emptyList()
                                }

                                if (visibleList.isNotEmpty()) {
                                    val primary = visibleList.first()
                                    val isCurrentWeek = primary.isInWeek(selectedWeek)
                                    val span = (slot.second - slot.first + 1).coerceAtLeast(1)
                                    val topOffset = SLOT_HEIGHT * (slot.first - 1)
                                    val cardHeight = SLOT_HEIGHT * span

                                    CourseGridCard(
                                        course = primary,
                                        isCurrentWeek = isCurrentWeek,
                                        extraCount = (activeCourses.size - 1).coerceAtLeast(
                                            if (activeCourses.isEmpty()) visibleList.size - 1 else 0
                                        ),
                                        cardAlpha = cardAlpha,
                                        modifier = Modifier
                                            .padding(top = topOffset)
                                            .fillMaxWidth()
                                            .height(cardHeight)
                                            .padding(2.dp),
                                        onClick = { onSlotClick(visibleList) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Current-time violet-white Electro indicator line with left diamond node
                if (currentTimeSectionPos != null) {
                    val primaryColor = MaterialTheme.colorScheme.primary
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val yPx = (currentTimeSectionPos * SLOT_HEIGHT.toPx()).coerceIn(4f, size.height - 4f)
                        val nodeX = 5.dp.toPx()
                        val nodeR = 4.dp.toPx()

                            drawLine(
                                color = primaryColor.copy(alpha = 0.85f),
                                start = Offset(nodeX, yPx),
                                end = Offset(size.width, yPx),
                                strokeWidth = 1.5.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawCircle(color = primaryColor, radius = 3.5.dp.toPx(), center = Offset(nodeX, yPx))
                    }
                }
            }
        }
    }
}

private fun currentTimeFractionY(
    now: LocalTime,
    sectionTimes: List<SectionTime>,
    maxSection: Int
): Float? {
    val sorted = sectionTimes.filter { it.section in 1..maxSection }.sortedBy { it.section }
    if (sorted.isEmpty()) return null
    val first = sorted.first()
    if (now.isBefore(first.startTime)) {
        val minsBefore = Duration.between(now, first.startTime).toMinutes()
        if (minsBefore > 30L) return null
        return ((first.section - 1) - minsBefore.toFloat() / 60f).coerceAtLeast(0.05f)
    }
    for (i in sorted.indices) {
        val st = sorted[i]
        if (!now.isBefore(st.startTime) && !now.isAfter(st.endTime)) {
            val total = Duration.between(st.startTime, st.endTime).toMinutes().coerceAtLeast(1L)
            val elapsed = Duration.between(st.startTime, now).toMinutes().toFloat()
            return (st.section - 1) + (elapsed / total.toFloat()).coerceIn(0f, 1f)
        }
        if (i < sorted.lastIndex) {
            val next = sorted[i + 1]
            if (now.isAfter(st.endTime) && now.isBefore(next.startTime)) {
                return st.section.toFloat()
            }
        }
    }
    val last = sorted.last()
    val minsAfter = Duration.between(last.endTime, now).toMinutes()
    if (minsAfter > 30L) return null
    return last.section.toFloat().coerceAtMost(maxSection - 0.05f)
}

@Composable
private fun CourseGridCard(
    course: CourseEntity,
    isCurrentWeek: Boolean,
    extraCount: Int,
    cardAlpha: Float,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val palette = courseCardPalette(course.colorIndex)
    val effectiveAlpha = cardAlpha
    val bgColor = if (isCurrentWeek) palette.container.copy(alpha = effectiveAlpha) else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f)
    val fgColor = if (isCurrentWeek) palette.onContainer else MaterialTheme.colorScheme.onSurfaceVariant
    val stripeColor = if (isCurrentWeek) palette.accent else MaterialTheme.colorScheme.outline

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = if (!isCurrentWeek) BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)) else null
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(stripeColor)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isCurrentWeek) course.name else "[非本周]${course.name}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        lineHeight = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = fgColor,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )

                val footer = when {
                    course.location.isNotBlank() -> "@${course.location}"
                    course.teacher.isNotBlank() -> course.teacher
                    else -> ""
                }
                if (footer.isNotBlank() || extraCount > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        if (footer.isNotBlank()) {
                            Column(modifier = Modifier.weight(1f)) {
                                if (footer.isNotBlank()) {
                                    Text(
                                        text = footer,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, lineHeight = 11.sp),
                                        color = fgColor.copy(alpha = 0.88f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                        if (extraCount > 0) {
                            Surface(
                                shape = CircleShape,
                                color = if (isCurrentWeek) palette.accent else stripeColor,
                                modifier = Modifier.padding(start = 2.dp)
                            ) {
                                Text(
                                    text = "+$extraCount",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimetableBackgroundSheet(
    config: TimetableBackgroundConfig,
    hasEffectiveBg: Boolean,
    onDismiss: () -> Unit,
    onPickImage: () -> Unit,
    onSelectPreset: (String) -> Unit,
    onScrimAlphaChange: (Float) -> Unit,
    onCardAlphaChange: (Float) -> Unit,
    onReset: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("自定义课表背景", style = MaterialTheme.typography.titleLarge)


            Button(
                onClick = onPickImage,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Image, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (config.presetId == TimetableBackgroundConfig.PRESET_CUSTOM_IMAGE && config.customImagePath.isNotBlank()) {
                        "更换相册背景图片"
                    } else {
                        "从手机相册 / 文件选择背景图片"
                    }
                )
            }

            Text("内置渐变风格", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val noneSelected = config.presetId == TimetableBackgroundConfig.PRESET_NONE
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { onSelectPreset(TimetableBackgroundConfig.PRESET_NONE) }
                ) {
                    Surface(
                        modifier = Modifier.size(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = if (noneSelected) BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary) else null
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("默认", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("纯色", style = MaterialTheme.typography.labelSmall)
                }

                BACKGROUND_PRESETS.forEach { preset ->
                    val selected = config.presetId == preset.id
                    val colors = if (isDark) preset.darkColors else preset.lightColors
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onSelectPreset(preset.id) }
                    ) {
                        Surface(
                            modifier = Modifier.size(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = if (selected) BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary) else null
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.verticalGradient(colors))
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(preset.label, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            if (hasEffectiveBg) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("背景柔化遮罩", style = MaterialTheme.typography.labelLarge)
                        Text("${(config.scrimAlpha * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                    }
                    Slider(
                        value = config.scrimAlpha,
                        onValueChange = onScrimAlphaChange,
                        valueRange = 0f..0.8f
                    )
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("课程卡片不透明度", style = MaterialTheme.typography.labelLarge)
                        Text("${(config.cardAlpha * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                    }
                    Slider(
                        value = config.cardAlpha,
                        onValueChange = onCardAlphaChange,
                        valueRange = 0.55f..1f
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    onReset()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("恢复默认纯色背景")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ImportTimetableSheet(
    onDismiss: () -> Unit,
    onPickFile: () -> Unit,
    onOpenBellSchedule: () -> Unit,
    onOpenBackground: () -> Unit,
    onSaveTimetableImage: () -> Unit,
    onShareTimetableImage: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("导入与课表设置", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "支持教务系统导出的 .doc (RTF/HTML) 与 .docx 课表文件。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = onPickFile,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.FileUpload, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("从手机文件选择课表 (.doc / .docx)")
            }


            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSaveTimetableImage,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("保存课表长图")
                }
                OutlinedButton(
                    onClick = onShareTimetableImage,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("分享图片")
                }
            }

            OutlinedButton(
                onClick = onOpenBackground,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Wallpaper, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("自定义课表背景图片 / 渐变")
            }

            OutlinedButton(
                onClick = onOpenBellSchedule,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Schedule, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("编辑上下课作息时间 (第1-12节)")
            }
        }
    }
}

@Composable
private fun ImportPreviewDialog(
    sourceLabel: String,
    preview: ParsedTimetableResult,
    onDismiss: () -> Unit,
    onConfirm: (replaceExisting: Boolean, syncAlarm: Boolean) -> Unit
) {
    var replaceExisting by remember { mutableStateOf(true) }
    var syncAlarm by remember { mutableStateOf(true) }
    val distinctNames = remember(preview) { preview.courses.map { it.name }.distinct() }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("课表解析成功") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = sourceLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("学期：${preview.semesterName.ifBlank { "未注明" }}", style = MaterialTheme.typography.bodyMedium)
                        if (preview.studentName.isNotBlank()) {
                            Text("姓名：${preview.studentName}", style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(
                            "共识别 ${preview.courses.size} 个排课片段（${distinctNames.size} 门课程）",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = distinctNames.take(6).joinToString("、") +
                                if (distinctNames.size > 6) " 等" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (preview.remark.isNotBlank()) {
                            Text(
                                text = preview.remark,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { replaceExisting = !replaceExisting }
                ) {
                    Checkbox(checked = replaceExisting, onCheckedChange = { replaceExisting = it })
                    Text("覆盖当前已有课表", style = MaterialTheme.typography.bodyMedium)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { syncAlarm = !syncAlarm }
                ) {
                    Checkbox(checked = syncAlarm, onCheckedChange = { syncAlarm = it })
                    Text("同步开启智能课程起床闹钟", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(replaceExisting, syncAlarm) }) {
                Text("确认导入")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeekPickerSheet(
    selectedWeek: Int,
    actualWeek: Int,
    totalWeeks: Int,
    semesterStartDate: LocalDate,
    showNonCurrentWeek: Boolean,
    onDismiss: () -> Unit,
    onSelectWeek: (Int) -> Unit,
    onCalibrateCurrentWeek: (Int) -> Unit,
    onToggleShowNonCurrent: (Boolean) -> Unit,
    onSetStartDate: (LocalDate) -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("切换周次", style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = { showDatePicker = true }) {
                    Text("开学日期: $semesterStartDate")
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.height(210.dp)
            ) {
                items((1..totalWeeks).toList()) { week ->
                    val isSelected = week == selectedWeek
                    val isActual = week == actualWeek
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = when {
                            isSelected -> MaterialTheme.colorScheme.primary
                            isActual -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectWeek(week) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (isActual) "第${week}周*" else "第${week}周",
                                style = MaterialTheme.typography.labelMedium,
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                    isActual -> MaterialTheme.colorScheme.onPrimaryContainer
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("网格中淡色显示非本周课程", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = showNonCurrentWeek, onCheckedChange = onToggleShowNonCurrent)
            }

            FilledTonalButton(
                onClick = { onCalibrateCurrentWeek(selectedWeek) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("将第 $selectedWeek 周设为现实中的「本周」（同步闹钟周次）")
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = semesterStartDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        onSetStartDate(date)
                    }
                    showDatePicker = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("取消") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CourseDetailSheet(
    courses: List<CourseEntity>,
    selectedWeek: Int,
    sectionTimes: List<SectionTime>,
    onDismiss: () -> Unit,
    onEdit: (CourseEntity) -> Unit,
    onDelete: (CourseEntity) -> Unit,
    onAddTodo: (CourseEntity) -> Unit,
    onOpenAlarm: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (courses.size > 1) {
                Text(
                    text = "该时段共有 ${courses.size} 个排课安排",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            courses.forEach { course ->
                val palette = courseCardPalette(course.colorIndex)
                val inThisWeek = course.isInWeek(selectedWeek)
                val rangeStr = SectionTime.formatCourseRange(course.startSection, course.endSection, sectionTimes)

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = course.name,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = palette.container
                            ) {
                                Text(
                                    text = if (inThisWeek) "本周有课" else "非本周",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.onContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        DetailRow(
                            icon = Icons.Filled.Schedule,
                            text = "${DAY_LABELS.getOrElse(course.dayOfWeek - 1) { "" }} 第${course.startSection}-${course.endSection}节" +
                                if (rangeStr.isNotBlank()) " ($rangeStr)" else ""
                        )
                        DetailRow(
                            icon = Icons.Filled.CalendarMonth,
                            text = "周次：${course.weekDescription}"
                        )
                        if (course.location.isNotBlank()) {
                            DetailRow(icon = Icons.Filled.LocationOn, text = "地点：${course.location}")
                        }
                        if (course.teacher.isNotBlank()) {
                            DetailRow(icon = Icons.Filled.Person, text = "教师：${course.teacher}")
                        }
                        if (course.classGroup.isNotBlank()) {
                            val countSuffix = course.studentCount?.let { " ($it 人)" }.orEmpty()
                            DetailRow(icon = Icons.Filled.Groups, text = "班级：${course.classGroup}$countSuffix")
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { onAddTodo(course) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.TaskAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("记待办")
                            }
                            OutlinedButton(
                                onClick = onOpenAlarm,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("起床闹钟")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { onEdit(course) }) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("编辑")
                            }
                            TextButton(onClick = { onDelete(course) }) {
                                Icon(
                                    Icons.Filled.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("删除", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CourseEditorSheet(
    initial: CourseEntity,
    onDismiss: () -> Unit,
    onSave: (CourseEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var dayOfWeek by remember { mutableIntStateOf(initial.dayOfWeek) }
    var startSection by remember { mutableIntStateOf(initial.startSection) }
    var endSection by remember { mutableIntStateOf(initial.endSection) }
    var weekExpr by remember { mutableStateOf(initial.weekDescription.ifBlank { "1-16周" }) }
    var teacher by remember { mutableStateOf(initial.teacher) }
    var location by remember { mutableStateOf(initial.location) }
    var classGroup by remember { mutableStateOf(initial.classGroup) }
    var colorIndex by remember { mutableIntStateOf(initial.colorIndex) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial.id == 0L) "添加课程" else "编辑课程",
                style = MaterialTheme.typography.titleLarge
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("课程名称 *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("星期", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DAY_LABELS.forEachIndexed { idx, label ->
                    val d = idx + 1
                    val selected = dayOfWeek == d
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.clickable { dayOfWeek = d }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = startSection.toString(),
                    onValueChange = { startSection = it.toIntOrNull()?.coerceIn(1, 12) ?: startSection },
                    label = { Text("开始节次") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = endSection.toString(),
                    onValueChange = { endSection = it.toIntOrNull()?.coerceIn(startSection, 12) ?: endSection },
                    label = { Text("结束节次") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = weekExpr,
                onValueChange = { weekExpr = it },
                label = { Text("周次 (如 1-16周 / 7-17 单周 / 6-13;15-18周)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = teacher,
                    onValueChange = { teacher = it },
                    label = { Text("授课教师") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("教室地点") },
                    placeholder = { Text("如 教A-201") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = classGroup,
                onValueChange = { classGroup = it },
                label = { Text("上课班级") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("卡片配色", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (idx in 0 until 12) {
                    val palette = courseCardPalette(idx)
                    Surface(
                        modifier = Modifier
                            .size(32.dp)
                            .clickable { colorIndex = idx },
                        shape = CircleShape,
                        color = palette.container,
                        border = if (colorIndex == idx) {
                            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                        } else null
                    ) {}
                }
            }

            Button(
                onClick = {
                    val parsedWeeks = TimetableFileParser.parseWeeksExpression(weekExpr)
                        .ifEmpty { (1..16).toList() }
                    val safeEnd = maxOf(startSection, endSection)
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            dayOfWeek = dayOfWeek,
                            startSection = startSection,
                            endSection = safeEnd,
                            weeksCsv = parsedWeeks.joinToString(","),
                            weekDescription = weekExpr.trim(),
                            teacher = teacher.trim(),
                            location = location.trim().trimStart('@', '＠').trim(),
                            classGroup = classGroup.trim(),
                            colorIndex = colorIndex
                        )
                    )
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("保存课程")
            }
        }
    }
}

@Composable
private fun BellScheduleDialog(
    sectionTimes: List<SectionTime>,
    onDismiss: () -> Unit,
    onSave: (List<SectionTime>) -> Unit,
    onResetDefault: () -> Unit
) {
    var draft by remember(sectionTimes) {
        mutableStateOf(sectionTimes.map { it.section to (it.formattedStart() to it.formattedEnd()) })
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("作息时间表 (第1-12节)") },
        text = {
            Column(
                modifier = Modifier
                    .height(360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "格式 HH:mm（修改后将自动同步智能起床闹钟与小组件）",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                draft.forEachIndexed { idx, item ->
                    val (sec, pair) = item
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "第${sec}节",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.width(46.dp)
                        )
                        OutlinedTextField(
                            value = pair.first,
                            onValueChange = { v ->
                                draft = draft.toMutableList().apply {
                                    this[idx] = sec to (v to pair.second)
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Text("-")
                        OutlinedTextField(
                            value = pair.second,
                            onValueChange = { v ->
                                draft = draft.toMutableList().apply {
                                    this[idx] = sec to (pair.first to v)
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val parsed = draft.mapNotNull { (sec, pair) ->
                    val start = runCatching { LocalTime.parse(pair.first.trim()) }.getOrNull() ?: return@mapNotNull null
                    val end = runCatching { LocalTime.parse(pair.second.trim()) }.getOrNull() ?: return@mapNotNull null
                    SectionTime(sec, start, end)
                }
                if (parsed.size == draft.size) {
                    onSave(parsed)
                }
            }) {
                Text("保存")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onResetDefault) { Text("恢复默认") }
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        }
    )
}
