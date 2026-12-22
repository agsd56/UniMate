package com.unimate.campus.ui.tools

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.unimate.campus.domain.backup.BackupPayload
import com.unimate.campus.domain.model.SectionTime
import com.unimate.campus.domain.tools.AaPersonPayment
import com.unimate.campus.domain.tools.AaSplitCalculator
import com.unimate.campus.ui.expense.formatCentsFixed2
import com.unimate.campus.ui.profile.StudentProfileCard
import com.unimate.campus.ui.theme.LocalIsDarkTheme
import com.unimate.campus.widget.WidgetUpdater
import kotlin.math.abs
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import com.unimate.campus.ui.theme.AppCard
import com.unimate.campus.ui.theme.CurrencyAmountText
import com.unimate.campus.ui.theme.HeroCardSurface
import com.unimate.campus.ui.theme.SectionHeader
import com.unimate.campus.ui.theme.SubPanelSurface
import com.unimate.campus.ui.theme.AppEasing
import com.unimate.campus.ui.theme.SubtleGradientDivider

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolsScreen(
    viewModel: ToolsViewModel,
    onNavigateToTimetable: () -> Unit,
    onNavigateToExpense: () -> Unit,
    onNavigateToAlarm: () -> Unit,
    onNavigateToTodo: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = LocalIsDarkTheme.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showAaSheet by remember { mutableStateOf(false) }
    var csvOnlyMonth by remember { mutableStateOf(true) }

    val savePngLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null) {
            viewModel.exportTimetablePng(uri, isDark = isDark)
        }
    }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            viewModel.exportExpensesCsv(uri, onlyCurrentMonth = csvOnlyMonth)
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupJson(uri)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.previewBackupJson(uri)
        }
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
                                text = "今日概览与工具箱",
                                style = MaterialTheme.typography.titleLarge
                            )
                        },
                        actions = {
                            IconButton(onClick = onOpenSettings) {
                                Icon(Icons.Filled.Settings, contentDescription = "设置")
                            }
                        }
                    )
                }
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    TodayOverviewHubCard(
                        state = state,
                        onClickTimetable = onNavigateToTimetable,
                        onClickExpense = onNavigateToExpense,
                        onClickAlarm = onNavigateToAlarm,
                        onClickTodo = onNavigateToTodo,
                        onOpenProfile = onOpenProfile
                    )
                }

                item {
                    StudentProfileCard(
                        profile = state.studentProfile,
                        onOpenProfile = onOpenProfile,
                        onCopyStudentId = { sid ->
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("学号", sid))
                            viewModel.notifyMessage("学号已复制：$sid")
                        }
                    )
                }

                item {
                    SectionHeader(title = "校园实用工具", modifier = Modifier.padding(top = 4.dp))
                }


            // 1. 宿舍 AA 分摊小工具
            item {
                ToolActionCard(
                    icon = Icons.Filled.Groups,
                    title = "宿舍 AA 分摊小工具",
                    subtitle = "支持直接均摊或多人垫付最少转账结算，结果可一键记入账单或复制发群",
                    actions = {
                        Button(onClick = { showAaSheet = true }) {
                            Text("打开 AA 计算器")
                        }
                    }
                )
            }

            // 2. 课表长图导出
            item {
                ToolActionCard(
                    icon = Icons.Filled.Image,
                    title = "课表高清长图导出",
                    subtitle = "将第 ${state.currentWeek} 周课表（含自定义背景）生成 1080×1920 高清长图",
                    actions = {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = { savePngLauncher.launch("校园助手课表_第${state.currentWeek}周.png") },
                                enabled = state.hasCourses,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("保存 PNG")
                            }
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        viewModel.createShareableTimetableUri(isDark = isDark).onSuccess { uri ->
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "image/png"
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(intent, "分享课表长图"))
                                        }.onFailure { err ->
                                            viewModel.notifyMessage(err.message ?: "生成图片失败")
                                        }
                                    }
                                },
                                enabled = state.hasCourses,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("分享图片")
                            }
                        }
                    }
                )
            }

            // 3. 消费账单导出 (CSV)
            item {
                ToolActionCard(
                    icon = Icons.Filled.FileDownload,
                    title = "账单表格导出 (CSV / Excel)",
                    subtitle = "导出带 UTF-8 编码的明细表格，可直接用 Excel / WPS 打开复盘",
                    actions = {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    csvOnlyMonth = true
                                    saveCsvLauncher.launch("校园助手账单_${YearMonth.now()}.csv")
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("导出本月") }
                            OutlinedButton(
                                onClick = {
                                    csvOnlyMonth = false
                                    saveCsvLauncher.launch("校园助手账单_全部.csv")
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("导出全部") }
                        }
                    }
                )
            }

            // 4. 桌面小组件
            item {
                ToolActionCard(
                    icon = Icons.Filled.Widgets,
                    title = "手机桌面小组件",
                    subtitle = "将「今日课表」或「生活费与待办」卡片添加到手机桌面，随时查看",
                    actions = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalButton(
                                    onClick = { viewModel.pinTimetableWidget() },
                                    modifier = Modifier.weight(1f)
                                ) { Text("添「今日课表」") }
                                OutlinedButton(
                                    onClick = { viewModel.pinSummaryWidget() },
                                    modifier = Modifier.weight(1f)
                                ) { Text("添「生活费待办」") }
                            }
                            TextButton(
                                onClick = {
                                    WidgetUpdater.refreshAllWidgets(context)
                                    viewModel.notifyMessage("已刷新桌面小组件数据")
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("立即刷新桌面小组件")
                            }
                        }
                    }
                )
            }

            // 5. 数据一键备份与恢复
            item {
                ToolActionCard(
                    icon = Icons.Filled.Backup,
                    title = "数据一键备份与恢复 (JSON)",
                    subtitle = "离线打包课表、记账、闹钟、待办及全部设置，换机或重装快速恢复",
                    actions = {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    exportBackupLauncher.launch("校园助手备份_${LocalDate.now()}.json")
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("导出备份")
                            }
                            OutlinedButton(
                                onClick = { importBackupLauncher.launch(arrayOf("*/*")) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("恢复备份")
                            }
                        }
                    }
                )
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
    }

    if (showAaSheet) {
        AaSplitSheet(
            onDismiss = { showAaSheet = false },
            onCopyText = { text ->
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("宿舍AA结算", text))
                viewModel.notifyMessage("结算明细已复制到剪贴板")
            },
            onRecordToExpense = { amountCents, note ->
                viewModel.saveAaExpense(amountCents, note)
                showAaSheet = false
            }
        )
    }

    val restorePreview = state.pendingBackupRestore
    if (restorePreview != null) {
        RestoreBackupConfirmDialog(
            payload = restorePreview,
            onDismiss = { viewModel.dismissRestorePreview() },
            onConfirm = { viewModel.confirmRestoreBackup() }
        )
    }
}

@Composable
private fun TodayOverviewHubCard(
    state: ToolsUiState,
    onClickTimetable: () -> Unit,
    onClickExpense: () -> Unit,
    onClickAlarm: () -> Unit,
    onClickTodo: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val dateLabel = state.today.format(DateTimeFormatter.ofPattern("M月d日 EEEE"))
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }
    
    HeroCardSurface(
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.58f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenProfile)
                ) {
                    Column {
                        Text(
                            text = "今日概览",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val profileMeta = buildString {
                            append("$dateLabel · 第${state.currentWeek}周")
                            if (state.studentProfile.name.isNotBlank()) append(" · ${state.studentProfile.name}")
                            else if (state.studentName.isNotBlank()) append(" · ${state.studentName}")
                        }
                        Text(
                            text = profileMeta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                SubPanelSurface(
                    shape = RoundedCornerShape(10.dp),
                    onClick = onClickTimetable
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "完整课表",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Today classes summary box (concentric 24 - 14 = 10dp)
            SubPanelSurface(
                shape = RoundedCornerShape(10.dp),
                onClick = onClickTimetable,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (state.todayCourses.isEmpty()) "今日课程 (无课)" else "今日课程 (${state.todayCourses.size}节)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (state.todayCourses.isEmpty()) {
                        Text(
                            text = if (state.hasCourses) "今天没有排课，可以处理待办或休息一下" else "暂未导入课表，点击前往「课表」导入",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        state.todayCourses.forEach { c ->
                            val start = SectionTime.formatCourseStart(c.startSection, state.sectionTimes)
                            val loc = if (c.location.isNotBlank()) "@${c.location}" else ""
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "第${c.startSection}-${c.endSection}节 $start · ${c.name}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (loc.isNotBlank()) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = loc,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3 Quick Metric Tiles (concentric 24 - 14 = 10dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OverviewMiniTile(
                    icon = Icons.Filled.Alarm,
                    label = "下次闹钟",
                    value = state.nextAlarm?.triggerDateTime?.toLocalTime()?.format(timeFmt) ?: "--:--",
                    sub = state.nextAlarm?.plan?.earliestCourse?.name ?: "暂无",
                    onClick = onClickAlarm,
                    modifier = Modifier.weight(1f)
                )
                OverviewCurrencyMiniTile(
                    icon = Icons.Filled.AccountBalanceWallet,
                    label = "剩余生活费",
                    amountCents = state.remainingBudgetCents,
                    sub = "日均 ¥${formatCentsFixed2(state.dailyAllowanceCents)}",
                    onClick = onClickExpense,
                    modifier = Modifier.weight(1f)
                )
                OverviewMiniTile(
                    icon = Icons.Filled.TaskAlt,
                    label = "待办事项",
                    value = "${state.pendingTodos.size} 项",
                    sub = if (state.urgentTodoCount > 0) "含 ${state.urgentTodoCount} 项紧急" else "点击查看",
                    onClick = onClickTodo,
                    modifier = Modifier.weight(1f)
                )
            }

        }
    }
}

@Composable
private fun OverviewMiniTile(
    icon: ImageVector,
    label: String,
    value: String,
    sub: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    SubPanelSurface(
        shape = RoundedCornerShape(10.dp),
        onClick = onClick,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(4.dp))
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OverviewCurrencyMiniTile(
    icon: ImageVector,
    label: String,
    amountCents: Long,
    sub: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    SubPanelSurface(
        shape = RoundedCornerShape(10.dp),
        onClick = onClick,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(4.dp))
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            CurrencyAmountText(
                amountCents = abs(amountCents),
                signedPrefix = if (amountCents < 0L) "-" else "",
                integerStyle = MaterialTheme.typography.titleMedium,
                color = if (amountCents >= 0L) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                maxLines = 1
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ToolActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actions: @Composable () -> Unit
) {
    
    AppCard(
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            actions()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AaSplitSheet(
    onDismiss: () -> Unit,
    onCopyText: (String) -> Unit,
    onRecordToExpense: (amountCents: Long, note: String) -> Unit
) {
    var mode by remember { mutableIntStateOf(0) } // 0 = Equal, 1 = Multi-payer
    var title by remember { mutableStateOf("宿舍电费/聚餐") }
    var equalAmountText by remember { mutableStateOf("") }
    var peopleCount by remember { mutableIntStateOf(4) }

    val payers = remember {
        mutableStateListOf(
            "我" to "",
            "室友A" to "",
            "室友B" to "",
            "室友C" to ""
        )
    }

    val result = if (mode == 0) {
        val totalCents = ((equalAmountText.toDoubleOrNull() ?: 0.0) * 100).toLong()
        AaSplitCalculator.calculateEqualSplit(title, totalCents, peopleCount)
    } else {
        val list = payers.map { (name, amtStr) ->
            AaPersonPayment(name, ((amtStr.toDoubleOrNull() ?: 0.0) * 100).toLong())
        }
        AaSplitCalculator.calculateSettlement(title, list)
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("宿舍 AA 分摊小工具", style = MaterialTheme.typography.titleLarge)

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = mode == 0,
                    onClick = { mode = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) { Text("直接均摊") }
                SegmentedButton(
                    selected = mode == 1,
                    onClick = { mode = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) { Text("多人垫付结算") }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("消费事由") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (mode == 0) {
                OutlinedTextField(
                    value = equalAmountText,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                            equalAmountText = input
                        }
                    },
                    label = { Text("总金额 (元)") },
                    prefix = { Text("¥ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("分摊人数", style = MaterialTheme.typography.titleSmall)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedIconButton(
                            onClick = { peopleCount = (peopleCount - 1).coerceAtLeast(1) },
                            modifier = Modifier.size(34.dp)
                        ) { Text("-") }
                        Text("$peopleCount 人", style = MaterialTheme.typography.titleMedium)
                        OutlinedIconButton(
                            onClick = { peopleCount = (peopleCount + 1).coerceAtMost(20) },
                            modifier = Modifier.size(34.dp)
                        ) { Text("+") }
                    }
                }
            } else {
                payers.forEachIndexed { idx, pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = pair.first,
                            onValueChange = { v -> payers[idx] = v to pair.second },
                            label = { Text("姓名") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = pair.second,
                            onValueChange = { input ->
                                if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                                    payers[idx] = pair.first to input
                                }
                            },
                            label = { Text("垫付(元)") },
                            prefix = { Text("¥") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        if (payers.size > 2) {
                            IconButton(onClick = { payers.removeAt(idx) }) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "移除")
                            }
                        }
                    }
                }
                TextButton(
                    onClick = { payers.add("室友${payers.size}" to "") }
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("添加参与室友")
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "每人应付：¥${AaSplitCalculator.formatYuan(result.perPersonCents)}" +
                            if (result.remainderCents > 0) "（余 ¥${AaSplitCalculator.formatYuan(result.remainderCents.toLong())}）" else "",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (mode == 1) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        if (result.transfers.isEmpty()) {
                            Text("垫付金额已持平，无需转账", style = MaterialTheme.typography.bodySmall)
                        } else {
                            result.transfers.forEach { t ->
                                Text(
                                    text = "• ${t.fromName} 转给 ${t.toName}：¥${AaSplitCalculator.formatYuan(t.amountCents)}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onCopyText(result.summaryText) },
                    enabled = result.totalCents > 0L,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("复制发群")
                }
                Button(
                    onClick = {
                        onRecordToExpense(result.perPersonCents, "${result.title} (AA个人份额)")
                    },
                    enabled = result.perPersonCents > 0L,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("记入我的账单")
                }
            }
        }
    }
}

@Composable
private fun RestoreBackupConfirmDialog(
    payload: BackupPayload,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("确认恢复本地备份？") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "恢复操作将覆盖当前设备上的课表、记账、闹钟和待办数据：",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text("• 学期：${payload.preferences.semesterName}", style = MaterialTheme.typography.bodyMedium)
                Text("• 课程片段：${payload.courses.size} 条", style = MaterialTheme.typography.bodyMedium)
                Text("• 记账流水：${payload.expenses.size} 笔", style = MaterialTheme.typography.bodyMedium)
                Text("• 自定义闹钟：${payload.alarmRules.size} 个", style = MaterialTheme.typography.bodyMedium)
                Text("• 待办事项：${payload.todos.size} 条", style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) { Text("确认恢复") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
