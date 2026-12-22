package com.unimate.campus.ui.alarm

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.unimate.campus.data.db.AlarmRuleEntity
import com.unimate.campus.domain.alarm.SmartWakeDayPlan
import com.unimate.campus.ui.theme.LocalIsDarkTheme
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import com.unimate.campus.ui.theme.AppCard
import com.unimate.campus.ui.theme.HeroCardSurface
import com.unimate.campus.ui.theme.SectionHeader
import com.unimate.campus.ui.theme.SlidingSegmentedControl
import com.unimate.campus.ui.theme.SubPanelSurface
import com.unimate.campus.ui.theme.SubtleGradientDivider

private val WEEKDAY_SHORT = listOf("一", "二", "三", "四", "五", "六", "日")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmScreen(
    viewModel: AlarmViewModel,
    onOpenSettings: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var editingRule by remember { mutableStateOf<AlarmRuleEntity?>(null) }
    var showNoClassTimePicker by remember { mutableStateOf(false) }

    var hasNotifPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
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
                            Text(
                                text = "课程起床闹钟",
                                style = MaterialTheme.typography.titleLarge
                            )
                        },
                        actions = {
                            FilledTonalButton(
                                onClick = { viewModel.testRingNow() },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("测试响铃", style = MaterialTheme.typography.labelMedium)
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
                        editingRule = AlarmRuleEntity(
                            label = "自定义闹钟",
                            hour = 7,
                            minute = 30,
                            repeatDaysCsv = "1,2,3,4,5",
                            enabled = true,
                            vibrate = true
                        )
                    }) { Icon(Icons.Filled.Add, contentDescription = "添加手动闹钟") }
            }
        ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!hasNotifPermission || (!state.settings.useSystemAlarm && !state.canScheduleExactAlarms)) {
                item {
                    AlarmPermissionBanner(
                        missingNotification = !hasNotifPermission,
                        missingExactAlarm = !state.settings.useSystemAlarm && !state.canScheduleExactAlarms,
                        onRequestNotification = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onOpenExactAlarmSettings = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                context.startActivity(intent)
                            }
                        }
                    )
                }
            }

            item {
                SmartWakeStatusHeroCard(
                    state = state,
                    onToggleMaster = { viewModel.setSmartAlarmEnabled(it) },
                    onSetUseSystemAlarm = { viewModel.setUseSystemAlarm(it) }
                )
            }

            item {
                SmartWakeSettingsCard(
                    state = state,
                    onSetSystemSkipUi = { viewModel.setSystemAlarmSkipUi(it) },
                    onSyncNextToSystem = { viewModel.syncNextSmartAlarmToSystem() },
                    onOpenSystemClock = { viewModel.openSystemClockApp() },
                    onSelectLeadMinutes = { viewModel.setLeadMinutes(it) },
                    onToggleOnlyMorning = { viewModel.setOnlyMorningClasses(it) },
                    onToggleNoClassAlarm = { viewModel.setNoClassAlarmEnabled(it) },
                    onEditNoClassTime = { showNoClassTimePicker = true },
                    onToggleVibrate = { viewModel.setAlarmVibrate(it) }
                )
            }

            item {
                SectionHeader(title = "未来 7 天课程起床计划", modifier = Modifier.padding(top = 4.dp))
            }

            items(state.sevenDayPlans, key = { it.date.toString() }) { plan ->
                SevenDayPlanRow(
                    plan = plan,
                    masterEnabled = state.settings.enabled,
                    onToggleSkip = { viewModel.toggleSkipDate(plan.date) },
                    onSendToSystemClock = { viewModel.syncDayPlanToSystem(plan) }
                )
            }

            item {
                SectionHeader(title = "自定义独立闹钟", trailingText = "${state.manualRules.size} 个", modifier = Modifier.padding(top = 6.dp))
            }

            if (state.manualRules.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "暂无自定义闹钟，可点击右下角「+」添加早读、午休或实验提醒闹钟（支持一键写入系统闹钟）。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(state.manualRules, key = { it.id }) { rule ->
                    ManualAlarmCard(
                        rule = rule,
                        onToggle = { enabled -> viewModel.toggleManualRule(rule, enabled) },
                        onClick = { editingRule = rule },
                        onSendToSystem = { viewModel.syncManualRuleToSystem(rule) },
                        onDelete = { viewModel.deleteManualRule(rule) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
    }

    if (showNoClassTimePicker) {
        TimePickerDialogWrapper(
            initialHour = state.settings.noClassWakeHour,
            initialMinute = state.settings.noClassWakeMinute,
            title = "设置无课日兜底起床时间",
            onDismiss = { showNoClassTimePicker = false },
            onConfirm = { h, m ->
                viewModel.setNoClassWakeTime(h, m)
                showNoClassTimePicker = false
            }
        )
    }

    val ruleToEdit = editingRule
    if (ruleToEdit != null) {
        ManualAlarmEditorSheet(
            initial = ruleToEdit,
            courseNames = state.courseNames,
            onDismiss = { editingRule = null },
            onSave = { saved ->
                viewModel.saveManualRule(saved)
                editingRule = null
            },
            onWriteToSystem = { saved ->
                viewModel.saveManualRule(saved)
                viewModel.syncManualRuleToSystem(saved)
                editingRule = null
            }
        )
    }
}

@Composable
private fun AlarmPermissionBanner(
    missingNotification: Boolean,
    missingExactAlarm: Boolean,
    onRequestNotification: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "需要开启提醒权限以确保准时响铃",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (missingNotification) {
                    Button(onClick = onRequestNotification) {
                        Text("允许通知")
                    }
                }
                if (missingExactAlarm) {
                    OutlinedButton(onClick = onOpenExactAlarmSettings) {
                        Text("开启精确闹钟")
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartWakeStatusHeroCard(
    state: AlarmUiState,
    onToggleMaster: (Boolean) -> Unit,
    onSetUseSystemAlarm: (Boolean) -> Unit
) {
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val next = state.nextSmartTrigger

    HeroCardSurface(
        shape = RoundedCornerShape(24.dp),
        containerColor = if (state.settings.enabled) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "智能课表起床闹钟",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (!state.hasCourses) "请先导入课表以自动生成" else "根据每周实际首节课自动定闹钟",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(checked = state.settings.enabled, onCheckedChange = onToggleMaster)
            }

            SlidingSegmentedControl(
                options = listOf("应用内置闹钟", "调用系统闹钟"),
                selectedIndex = if (state.settings.useSystemAlarm) 1 else 0,
                onSelect = { idx -> onSetUseSystemAlarm(idx == 1) },
                modifier = Modifier.fillMaxWidth()
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    ,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (state.settings.enabled) {
                    if (next != null) {
                        val duration = Duration.between(LocalDateTime.now(), next.triggerDateTime)
                        val hours = duration.toHours()
                        val mins = duration.toMinutes() % 60
                        val dayText = when (next.plan.date) {
                            LocalDate.now() -> "今天"
                            LocalDate.now().plusDays(1) -> "明天"
                            else -> "${next.plan.date.monthValue}月${next.plan.date.dayOfMonth}日"
                        }
                        Text(
                            text = if (state.settings.useSystemAlarm) "建议系统闹钟 · $dayText" else "下次响铃 · $dayText",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = next.triggerDateTime.toLocalTime().format(timeFmt),
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 38.sp, lineHeight = 44.sp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${hours}小时${mins}分后 · ${next.plan.reason}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = if (state.hasCourses) "未来7天暂无需要响铃的早课" else "导入课表后将在此显示最近一次起床时间",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Text(
                        text = "智能课表起床闹钟已暂停，开启右上角开关自动按首节课叫醒",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

            }
        }
    }
}

@Composable
private fun SmartWakeSettingsCard(
    state: AlarmUiState,
    onSetSystemSkipUi: (Boolean) -> Unit,
    onSyncNextToSystem: () -> Unit,
    onOpenSystemClock: () -> Unit,
    onSelectLeadMinutes: (Int) -> Unit,
    onToggleOnlyMorning: (Boolean) -> Unit,
    onToggleNoClassAlarm: (Boolean) -> Unit,
    onEditNoClassTime: () -> Unit,
    onToggleVibrate: (Boolean) -> Unit
) {
    val next = state.nextSmartTrigger

    AppCard(
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.settings.enabled && state.settings.useSystemAlarm) {
                SubPanelSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "系统时钟模式：将通过 Android 系统闹钟创建闹钟（后台最稳，不怕杀后台）。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onSyncNextToSystem,
                                enabled = next != null,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("同步下次早课")
                            }
                            OutlinedButton(onClick = onOpenSystemClock) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("系统时钟")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "尝试静默写入（部分机型支持免跳转）",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Switch(
                                checked = state.settings.systemAlarmSkipUi,
                                onCheckedChange = onSetSystemSkipUi
                            )
                        }
                    }
                }
            }

            Text(
                text = "提前起床时间",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
                        Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(30, 45, 60, 75, 90).forEach { min ->
                    val chipSelected = state.settings.leadMinutes == min
                    FilterChip(
                        selected = chipSelected,
                        onClick = { onSelectLeadMinutes(min) },
                        label = { Text("提前 ${min} 分钟") },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "仅早课/上午课启用",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "上午无课（首节在12:30后）不自动叫醒",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = state.settings.onlyMorningClasses, onCheckedChange = onToggleOnlyMorning)
            }

            SubtleGradientDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onEditNoClassTime)
                ) {
                    Text(
                        text = "无课日兜底闹钟 (${"%02d:%02d".format(state.settings.noClassWakeHour, state.settings.noClassWakeMinute)})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "点击可修改时间，防止周末或没课睡过头",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = state.settings.noClassAlarmEnabled, onCheckedChange = onToggleNoClassAlarm)
            }

            SubtleGradientDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "响铃时震动提醒",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Switch(checked = state.settings.vibrate, onCheckedChange = onToggleVibrate)
            }
        }
    }
}

@Composable
private fun SevenDayPlanRow(
    plan: SmartWakeDayPlan,
    masterEnabled: Boolean,
    onToggleSkip: () -> Unit,
    onSendToSystemClock: () -> Unit
) {
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val today = LocalDate.now()
    val dayTitle = when (plan.date) {
        today -> "今天"
        today.plusDays(1) -> "明天"
        else -> "周${WEEKDAY_SHORT[plan.date.dayOfWeek.value - 1]}"
    }
    val effectiveOn = masterEnabled && plan.isActive

    AppCard(
        shape = RoundedCornerShape(14.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (effectiveOn) 1f else 0.65f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$dayTitle · ${plan.date.monthValue}/${plan.date.dayOfMonth}",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "第${plan.weekNumber}周",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = plan.reason + (plan.earliestCourse?.location?.takeIf { it.isNotBlank() }?.let { " @$it" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (plan.wakeTime != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = plan.wakeTime.format(timeFmt),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (effectiveOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(
                        onClick = onSendToSystemClock,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "写入系统闹钟",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Switch(
                        checked = !plan.isSkipped,
                        onCheckedChange = { onToggleSkip() },
                        enabled = masterEnabled
                    )
                }
            } else {
                Text(
                    text = "不响铃",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ManualAlarmCard(
    rule: AlarmRuleEntity,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
    onSendToSystem: () -> Unit,
    onDelete: () -> Unit
) {
    AppCard(
        shape = RoundedCornerShape(14.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Alarm,
                contentDescription = null,
                tint = if (rule.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "%02d:%02d".format(rule.hour, rule.minute),
                    style = MaterialTheme.typography.headlineMedium
                )
                val repeatText = if (rule.repeatDays.isEmpty()) {
                    "单次"
                } else {
                    rule.repeatDays.sorted().joinToString(" ") { "周${WEEKDAY_SHORT[it - 1]}" }
                }
                Text(
                    text = "${rule.label} · $repeatText" +
                        if (rule.linkedCourseName.isNotBlank()) " · ${rule.linkedCourseName}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onSendToSystem) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = "写入系统闹钟",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Switch(checked = rule.enabled, onCheckedChange = onToggle)
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = "删除")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManualAlarmEditorSheet(
    initial: AlarmRuleEntity,
    courseNames: List<String>,
    onDismiss: () -> Unit,
    onSave: (AlarmRuleEntity) -> Unit,
    onWriteToSystem: (AlarmRuleEntity) -> Unit
) {
    val timeState = rememberTimePickerState(
        initialHour = initial.hour,
        initialMinute = initial.minute,
        is24Hour = true
    )
    var label by remember { mutableStateOf(initial.label) }
    var repeatDays by remember { mutableStateOf(initial.repeatDays) }
    var vibrate by remember { mutableStateOf(initial.vibrate) }
    var linkedCourse by remember { mutableStateOf(initial.linkedCourseName) }

    fun buildRule() = initial.copy(
        label = label.trim().ifBlank { "起床闹钟" },
        hour = timeState.hour,
        minute = timeState.minute,
        repeatDaysCsv = repeatDays.sorted().joinToString(","),
        vibrate = vibrate,
        linkedCourseName = linkedCourse,
        enabled = true
    )

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (initial.id == 0L) "添加自定义闹钟" else "编辑闹钟",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.fillMaxWidth()
            )

            TimePicker(state = timeState)

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("闹钟标签") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

                        Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                WEEKDAY_SHORT.forEachIndexed { idx, txt ->
                    val d = idx + 1
                    val selected = d in repeatDays
                    FilterChip(
                        selected = selected,
                        onClick = {
                            repeatDays = if (selected) repeatDays - d else repeatDays + d
                        },
                        label = { Text(txt) },
                    )
                }
            }

            if (courseNames.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val noCourseSelected = linkedCourse.isBlank()
                    FilterChip(
                        selected = noCourseSelected,
                        onClick = { linkedCourse = "" },
                        label = { Text("不关联课程") },
                    )
                    courseNames.forEach { name ->
                        val courseSelected = linkedCourse == name
                        FilterChip(
                            selected = courseSelected,
                            onClick = { linkedCourse = name },
                            label = { Text(name) },
                                )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("震动提醒", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = vibrate, onCheckedChange = { vibrate = it })
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onWriteToSystem(buildRule()) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("写入系统闹钟")
                }
                Button(
                    onClick = { onSave(buildRule()) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("保存应用闹钟")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerDialogWrapper(
    initialHour: Int,
    initialMinute: Int,
    title: String,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    val state = rememberTimePickerState(initialHour = initialHour, initialMinute = initialMinute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { TimePicker(state = state) },
        confirmButton = {
            Button(onClick = { onConfirm(state.hour, state.minute) }) { Text("确定") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
