package com.unimate.campus.ui.expense

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.unimate.campus.data.db.ExpenseEntity
import com.unimate.campus.domain.expense.PendingExpenseDeletion
import com.unimate.campus.domain.model.ExpenseCategories
import com.unimate.campus.ui.theme.LocalIsDarkTheme
import com.unimate.campus.ui.theme.AppEasing
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import com.unimate.campus.ui.theme.AppCard
import com.unimate.campus.ui.theme.CurrencyAmountText
import com.unimate.campus.ui.theme.HeroCardSurface
import com.unimate.campus.ui.theme.SlidingSegmentedControl
import com.unimate.campus.ui.theme.SubPanelSurface
import com.unimate.campus.ui.theme.SubtleGradientDivider

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseScreen(
    viewModel: ExpenseViewModel,
    onOpenSettings: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val isDark = LocalIsDarkTheme.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }

    var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
    var actionSheetExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var exportOnlySelectedMonth by remember { mutableStateOf(true) }
    var lastDisplayedPending by remember { mutableStateOf<PendingExpenseDeletion?>(null) }
    if (state.pendingDeletion != null) {
        lastDisplayedPending = state.pendingDeletion
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            viewModel.exportCsvToUri(uri, onlySelectedMonth = exportOnlySelectedMonth)
        }
    }

    DisposableEffect(lifecycleOwner, viewModel, activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && activity?.isChangingConfigurations != true) {
                viewModel.flushPendingDelete()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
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
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { viewModel.previousMonth() },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Filled.ChevronLeft, contentDescription = "上个月")
                                    }
                                    Text(
                                        text = "${state.yearMonth.year}年${state.yearMonth.monthValue}月",
                                        style = MaterialTheme.typography.titleLarge,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 2.dp)
                                    )
                                    IconButton(
                                        onClick = { viewModel.nextMonth() },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Filled.ChevronRight, contentDescription = "下个月")
                                    }
                                }
                            }
                        },
                        actions = {
                            IconButton(onClick = { showExportDialog = true }) {
                                Icon(Icons.Filled.FileDownload, contentDescription = "导出账单 CSV")
                            }
                            TextButton(onClick = { showBudgetDialog = true }) {
                                Text("预算设置")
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
                        editingExpense = ExpenseEntity(
                            type = ExpenseEntity.TYPE_EXPENSE,
                            amountCents = 0L,
                            categoryId = "food",
                            note = "",
                            dateIso = LocalDate.now().toString(),
                            timestampMillis = System.currentTimeMillis()
                        )
                    }) { Icon(Icons.Filled.Add, contentDescription = "记一笔") }
            }
        ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                BudgetHeroCard(
                    state = state,
                    onEditBudget = { showBudgetDialog = true },
                    onQuickAddAllowance = {
                        editingExpense = ExpenseEntity(
                            type = ExpenseEntity.TYPE_INCOME,
                            amountCents = 0L,
                            categoryId = "allowance",
                            note = "生活费入账",
                            dateIso = LocalDate.now().toString(),
                            timestampMillis = System.currentTimeMillis()
                        )
                    }
                )
            }

            if (state.categoryBreakdowns.isNotEmpty()) {
                item {
                    CategoryDonutCard(
                        totalExpenseCents = state.totalExpenseCents,
                        breakdowns = state.categoryBreakdowns
                    )
                }
            }

            if (state.last7DaysTrend.any { it.expenseCents > 0L } ||
                state.last6MonthsTrend.any { it.expenseCents > 0L }
            ) {
                item {
                    ExpenseTrendCard(state = state)
                }
            }

            if (state.dayGroups.isEmpty()) {
                item {
                    AppCard(
                        shape = RoundedCornerShape(16.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "本月还没有消费或入账记录",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "基础预算默认为 0 元，点击「记生活费」入账后会自动增加剩余生活费，消费时自动扣减。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(state.dayGroups, key = { "day_${it.date}" }) { group ->
                    DayGroupedExpenseCard(
                        group = group,
                        onEditExpense = { editingExpense = it },
                        onLongPressExpense = { actionSheetExpense = it }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

        AnimatedVisibility(
            visible = state.pendingDeletion != null,
            enter = fadeIn(tween(durationMillis = 180, easing = AppEasing)) +
                slideInVertically(tween(durationMillis = 220, easing = AppEasing)) { it / 2 },
            exit = fadeOut(tween(durationMillis = 160, easing = AppEasing)) +
                slideOutVertically(tween(durationMillis = 180, easing = AppEasing)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(20f)
                .padding(start = 16.dp, end = 16.dp, bottom = 86.dp)
        ) {
            val shown = lastDisplayedPending
            if (shown != null) {
                ExpenseUndoBar(
                    pending = shown,
                    actionEnabled = state.pendingDeletion?.token == shown.token,
                    onUndo = { viewModel.undoPendingDelete(shown.token) }
                )
            }
        }
    }
    }

    val toAction = actionSheetExpense
    if (toAction != null) {
        ExpenseLongPressActionSheet(
            expense = toAction,
            onDismiss = { actionSheetExpense = null },
            onEdit = {
                actionSheetExpense = null
                editingExpense = toAction
            },
            onDelete = {
                actionSheetExpense = null
                viewModel.requestDeleteExpense(toAction)
            }
        )
    }

    val toEdit = editingExpense
    if (toEdit != null) {
        ExpenseEditorSheet(
            initial = toEdit,
            onDismiss = { editingExpense = null },
            onSave = { saved ->
                viewModel.saveExpense(saved)
                editingExpense = null
            },
            onDelete = if (toEdit.id != 0L) {
                {
                    editingExpense = null
                    viewModel.requestDeleteExpense(toEdit)
                }
            } else null
        )
    }

    if (showBudgetDialog) {
        BudgetEditDialog(
            currentBudgetCents = state.monthlyBudgetCents,
            onDismiss = { showBudgetDialog = false },
            onConfirm = { newCents ->
                viewModel.setMonthlyBudgetCents(newCents)
                showBudgetDialog = false
            }
        )
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("导出消费账单 (CSV)") },
            text = {
                Text(
                    text = "导出 UTF-8 带表头 CSV 表格，可直接用 Excel 或 WPS 打开复盘。",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        showExportDialog = false
                        exportOnlySelectedMonth = false
                        exportCsvLauncher.launch("校园助手账单_全部.csv")
                    }) { Text("导出全部") }
                    Button(onClick = {
                        showExportDialog = false
                        exportOnlySelectedMonth = true
                        exportCsvLauncher.launch("校园助手账单_${state.yearMonth}.csv")
                    }) { Text("导出本月") }
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun BudgetHeroCard(
    state: ExpenseUiState,
    onEditBudget: () -> Unit,
    onQuickAddAllowance: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val clampedProgress = state.budgetProgress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clampedProgress,
        animationSpec = tween(durationMillis = 420, easing = AppEasing),
        label = "budget_progress"
    )
    val isOverBudget = state.remainingBudgetCents < 0L || state.budgetProgress >= 1f
    val progressBrush = if (isOverBudget) {
        SolidColor(MaterialTheme.colorScheme.error)
    } else {
        SolidColor(MaterialTheme.colorScheme.primary)
    }

    HeroCardSurface(
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.58f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (state.remainingBudgetCents >= 0) "本月剩余生活费" else "本月已超支",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CurrencyAmountText(
                        amountCents = abs(state.remainingBudgetCents),
                        integerStyle = MaterialTheme.typography.headlineMedium,
                        color = if (state.remainingBudgetCents >= 0) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalButton(
                        onClick = onQuickAddAllowance,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("记生活费", style = MaterialTheme.typography.labelMedium)
                    }
                    SubPanelSurface(
                        shape = RoundedCornerShape(10.dp),
                        onClick = onEditBudget
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "基础预算 ¥${formatCentsFixed2(state.monthlyBudgetCents)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Text(
                text = if (state.totalAvailableCents == 0L && state.totalExpenseCents == 0L) {
                    "基础预算默认 0 元 · 点击「记生活费」入账后将自动累加剩余生活费"
                } else {
                    "基础预算 ¥${formatCentsFixed2(state.monthlyBudgetCents)} + 本月入账 ¥${formatCentsFixed2(state.totalIncomeCents)} = 可用 ¥${formatCentsFixed2(state.totalAvailableCents)}"
                },
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
            ) {
                val barH = 7.dp.toPx()
                val topY = (size.height - barH) / 2f
                val cr = barH / 2f
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(0f, topY),
                    size = Size(size.width, barH),
                    cornerRadius = CornerRadius(cr, cr)
                )
                val fillW = (size.width * animatedProgress).coerceIn(0f, size.width)
                if (fillW > 1f) {
                    drawRoundRect(
                        brush = progressBrush,
                        topLeft = Offset(0f, topY),
                        size = Size(fillW, barH),
                        cornerRadius = CornerRadius(cr, cr)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    ,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricMiniColumn("本月支出", state.totalExpenseCents)
                MetricMiniColumn("本月入账", state.totalIncomeCents)
                MetricMiniColumn("日均可花", state.dailyAllowanceCents)
            }
        }
    }
}

@Composable
private fun MetricMiniColumn(label: String, amountCents: Long) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        CurrencyAmountText(
            amountCents = amountCents,
            integerStyle = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
                    )
    }
}

@Composable
private fun CategoryDonutCard(
    totalExpenseCents: Long,
    breakdowns: List<CategoryBreakdown>
) {
    val isDark = LocalIsDarkTheme.current

    AppCard(
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("支出分类占比", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(132.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("总支出", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        CurrencyAmountText(
                            amountCents = totalExpenseCents,
                            integerStyle = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                    )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    breakdowns.take(5).forEach { item ->
                        val catColor = Color(item.category.colorHex)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .background(catColor, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = item.category.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${(item.ratio * 100).toInt()}% · ¥${formatCentsFixed2(item.totalCents)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayGroupedExpenseCard(
    group: DayExpenseGroup,
    onEditExpense: (ExpenseEntity) -> Unit,
    onLongPressExpense: (ExpenseEntity) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val today = LocalDate.now()
    val dateLabel = when (group.date) {
        today -> "今天 (${group.date.monthValue}月${group.date.dayOfMonth}日)"
        today.minusDays(1) -> "昨天 (${group.date.monthValue}月${group.date.dayOfMonth}日)"
        else -> group.date.format(DateTimeFormatter.ofPattern("M月d日 EEEE"))
    }
        val headerBg = MaterialTheme.colorScheme.surfaceContainerHigh
    
    AppCard(
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Day header summary strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBg)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                val summary = buildString {
                    if (group.dayExpenseCents > 0) append("支 ¥${formatCentsFixed2(group.dayExpenseCents)}  ")
                    if (group.dayIncomeCents > 0) append("入 ¥${formatCentsFixed2(group.dayIncomeCents)}")
                }
                Text(
                    text = summary.trim(),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            SubtleGradientDivider(
                
                modifier = Modifier.padding(vertical = 1.dp)
            )

            // Grouped expense rows with native vertical scroll safety & long-press action trigger
            group.items.forEachIndexed { idx, expense ->
                key(expense.id) {
                    GroupedExpenseItemRow(
                        expense = expense,
                        onClick = { onEditExpense(expense) },
                        onLongClick = { onLongPressExpense(expense) }
                    )

                    if (idx < group.items.lastIndex) {
                        SubtleGradientDivider(
                            modifier = Modifier.padding(start = 52.dp, end = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GroupedExpenseItemRow(
    expense: ExpenseEntity,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val cat = ExpenseCategories.find(expense.categoryId, expense.isExpense)
    val catColor = Color(cat.colorHex)
    val timeStr = remember(expense.timestampMillis) {
        Instant.ofEpochMilli(expense.timestampMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalTime()
            .format(DateTimeFormatter.ofPattern("HH:mm"))
    }
    val rowBg = if (pressed) {
        MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.14f else 0.08f)
    } else {
        Color.Transparent
    }
    val incomeColor = Color(0xFF16A34A)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
                onLongClick = {
                    runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                    onLongClick()
                }
            )
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(38.dp),
            shape = CircleShape,
            color = catColor.copy(alpha = 0.16f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = cat.icon,
                    contentDescription = null,
                    tint = catColor,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = cat.label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            val sub = buildString {
                append(timeStr)
                if (expense.note.isNotBlank()) append(" · ${expense.note}")
            }
            Text(
                text = sub,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = if (expense.isExpense) {
                "-¥${formatCentsFixed2(expense.amountCents)}"
            } else {
                "+¥${formatCentsFixed2(expense.amountCents)}"
            },
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = if (expense.isExpense) MaterialTheme.colorScheme.onSurface else incomeColor
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpenseLongPressActionSheet(
    expense: ExpenseEntity,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val cat = ExpenseCategories.find(expense.categoryId, expense.isExpense)
    val catColor = Color(cat.colorHex)
    val timeStr = remember(expense.timestampMillis) {
        Instant.ofEpochMilli(expense.timestampMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalTime()
            .format(DateTimeFormatter.ofPattern("HH:mm"))
    }
    val amountText = if (expense.isExpense) {
        "-¥${formatCentsFixed2(expense.amountCents)}"
    } else {
        "+¥${formatCentsFixed2(expense.amountCents)}"
    }
    val amountColor = if (expense.isExpense) MaterialTheme.colorScheme.onSurface else Color(0xFF16A34A)

    val deleteBg = MaterialTheme.colorScheme.errorContainer
    val deleteContentColor = MaterialTheme.colorScheme.onErrorContainer
    val deleteBorder: BorderStroke? = null

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SubPanelSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(38.dp),
                        shape = CircleShape,
                        color = catColor.copy(alpha = 0.16f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = cat.icon,
                                contentDescription = null,
                                tint = catColor,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = cat.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val detail = buildString {
                            append("${expense.dateIso} · $timeStr")
                            if (expense.note.isNotBlank()) append(" · ${expense.note}")
                        }
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = amountText,
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = amountColor
                    )
                }
            }

            FilledTonalButton(
                onClick = onEdit,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("编辑账目", style = MaterialTheme.typography.labelLarge)
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = deleteBg,
                contentColor = deleteContentColor,
                border = deleteBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onDelete)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "删除此条账目",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Text("取消", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpenseEditorSheet(
    initial: ExpenseEntity,
    onDismiss: () -> Unit,
    onSave: (ExpenseEntity) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val initDateTime = remember(initial) {
        val dt = Instant.ofEpochMilli(initial.timestampMillis).atZone(ZoneId.systemDefault()).toLocalDateTime()
        val parsedDate = runCatching { LocalDate.parse(initial.dateIso) }.getOrDefault(dt.toLocalDate())
        parsedDate to dt.toLocalTime()
    }

    var isExpense by remember { mutableStateOf(initial.isExpense) }
    var amountText by remember {
        mutableStateOf(
            if (initial.amountCents > 0L) formatCents(initial.amountCents) else ""
        )
    }
    var categoryId by remember { mutableStateOf(initial.categoryId) }
    var note by remember { mutableStateOf(initial.note) }
    var date by remember { mutableStateOf(initDateTime.first) }
    var time by remember { mutableStateOf(initDateTime.second) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val categories = if (isExpense) ExpenseCategories.EXPENSE else ExpenseCategories.INCOME
    if (categories.none { it.id == categoryId }) {
        categoryId = categories.first().id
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
                    val isDark = LocalIsDarkTheme.current
            SlidingSegmentedControl(
                options = listOf("消费支出", "生活费/入账"),
                selectedIndex = if (isExpense) 0 else 1,
                onSelect = { isExpense = it == 0 },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                        amountText = input
                    }
                },
                label = { Text("金额 (元)") },
                prefix = { Text("¥ ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val quickAmounts = if (isExpense) {
                    listOf("10", "15", "20", "50", "100")
                } else {
                    listOf("500", "1000", "1500", "2000")
                }
                                quickAmounts.forEach { quick ->
                    val chipSelected = amountText == quick
                    FilterChip(
                        selected = chipSelected,
                        onClick = { amountText = quick },
                        label = { Text("¥$quick") },
                                                                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.height(142.dp)
            ) {
                items(categories) { cat ->
                    val selected = categoryId == cat.id
                    val catColor = Color(cat.colorHex)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) {
                            catColor.copy(alpha = 0.22f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { categoryId = cat.id }
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = cat.icon,
                                contentDescription = null,
                                tint = if (selected) catColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = cat.label,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(if (isExpense) "备注 (如：二食堂麻辣烫)" else "备注 (如：本月生活费到账)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("消费 / 入账时间", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("${date.year}-${"%02d".format(date.monthValue)}-${"%02d".format(date.dayOfMonth)}")
                }
                OutlinedButton(
                    onClick = { showTimePicker = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(time.format(DateTimeFormatter.ofPattern("HH:mm")))
                }
            }

            val parsedCents = ((amountText.toDoubleOrNull() ?: 0.0) * 100).toLong()
            Button(
                onClick = {
                    val millis = LocalDateTime.of(date, time)
                        .atZone(ZoneId.systemDefault())
                        .toInstant()
                        .toEpochMilli()
                    onSave(
                        initial.copy(
                            type = if (isExpense) ExpenseEntity.TYPE_EXPENSE else ExpenseEntity.TYPE_INCOME,
                            amountCents = parsedCents,
                            categoryId = categoryId,
                            note = note.trim(),
                            dateIso = date.toString(),
                            timestampMillis = millis
                        )
                    )
                },
                enabled = parsedCents > 0L,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isExpense) "保存支出" else "确认入账（增加生活费）")
            }

            if (onDelete != null) {
                TextButton(
                    onClick = onDelete,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("删除此笔记录", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (showDatePicker) {
        val initMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { m ->
                        date = Instant.ofEpochMilli(m).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showDatePicker = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("取消") }
            }
        ) { DatePicker(state = pickerState) }
    }

    if (showTimePicker) {
        val tState = rememberTimePickerState(
            initialHour = time.hour,
            initialMinute = time.minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("选择消费/入账时间") },
            text = { TimePicker(state = tState) },
            confirmButton = {
                Button(onClick = {
                    time = LocalTime.of(tState.hour, tState.minute)
                    showTimePicker = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun BudgetEditDialog(
    currentBudgetCents: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    var input by remember { mutableStateOf((currentBudgetCents / 100L).toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("设置每月基础预算") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "默认为 0 元。最终可用生活费 = 基础预算 + 本月生活费/入账总额。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = { if (it.all(Char::isDigit)) input = it },
                    label = { Text("基础预算 (元)") },
                    prefix = { Text("¥ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                FilterChip(
                    selected = input == "0",
                    onClick = { input = "0" },
                    label = { Text("设为 0 元（仅按入账自动累计）") }
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val yuan = input.toLongOrNull() ?: 0L
                onConfirm(yuan * 100L)
            }) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

fun formatCents(cents: Long): String {
    val yuan = cents / 100.0
    return if (cents % 100L == 0L) {
        String.format(Locale.CHINA, "%.0f", yuan)
    } else {
        String.format(Locale.CHINA, "%.2f", yuan)
    }
}

fun formatCentsFixed2(cents: Long): String {
    return String.format(Locale.CHINA, "%.2f", cents / 100.0)
}

@Composable
private fun ExpenseTrendCard(state: ExpenseUiState) {
    val isDark = LocalIsDarkTheme.current
    var mode by remember { mutableIntStateOf(0) } // 0 = 7 days, 1 = 6 months
    var selectedPointIndex by remember(mode) { mutableStateOf<Int?>(null) }
    val points: List<Pair<String, Long>> = if (mode == 0) {
        state.last7DaysTrend.map { "${it.date.monthValue}/${it.date.dayOfMonth}" to it.expenseCents }
    } else {
        state.last6MonthsTrend.map { "${it.yearMonth.monthValue}月" to it.expenseCents }
    }
    val maxCents = (points.maxOfOrNull { it.second } ?: 0L).coerceAtLeast(100L)
    val totalInWindow = points.sumOf { it.second }

    AppCard(
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("消费趋势", style = MaterialTheme.typography.titleMedium)
                    val activeIdx = selectedPointIndex?.takeIf { it in points.indices }
                    Text(
                        text = if (activeIdx != null) {
                            "${points[activeIdx].first} 支出 ¥${formatCentsFixed2(points[activeIdx].second)} · 峰值 ¥${formatCentsFixed2(maxCents)}"
                        } else {
                            "区间总支出 ¥${formatCentsFixed2(totalInWindow)} · 峰值 ¥${formatCentsFixed2(maxCents)}"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = if (activeIdx != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                SlidingSegmentedControl(
                    options = listOf("近7天", "近6月"),
                    selectedIndex = mode,
                    onSelect = {
                        mode = it
                        selectedPointIndex = null
                    },
                    compact = true,
                    modifier = Modifier.width(124.dp)
                )
            }

            val lineColor = MaterialTheme.colorScheme.primary
            val fillTopColor = lineColor.copy(alpha = 0.22f)
            val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.36f)
            val dotBg = MaterialTheme.colorScheme.surface
            val highlightRingColor = MaterialTheme.colorScheme.tertiary

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .pointerInput(points) {
                        if (points.size < 2) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val step = w / (points.size - 1).toFloat()
                            val downIdx = (down.position.x / step).roundToInt().coerceIn(0, points.lastIndex)
                            selectedPointIndex = downIdx
                            horizontalDrag(down.id) { change ->
                                change.consume()
                                val dragIdx = (change.position.x / step).roundToInt().coerceIn(0, points.lastIndex)
                                selectedPointIndex = dragIdx
                            }
                        }
                    }
            ) {
                val n = points.size
                if (n < 2) return@Canvas
                val w = size.width
                val h = size.height
                val stepX = w / (n - 1).toFloat()

                // Horizontal grid lines
                listOf(0f, 0.5f, 1f).forEach { frac ->
                    val y = h * frac
                    drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 0.9.dp.toPx())
                }

                val coords = points.mapIndexed { idx, (_, cents) ->
                    val x = idx * stepX
                    val ratio = (cents.toFloat() / maxCents.toFloat()).coerceIn(0f, 1f)
                    val y = h - (ratio * (h - 14.dp.toPx())) - 5.dp.toPx()
                    Offset(x, y)
                }

                val areaPath = Path().apply {
                    moveTo(coords.first().x, h)
                    coords.forEach { lineTo(it.x, it.y) }
                    lineTo(coords.last().x, h)
                    close()
                }
                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(fillTopColor, Color.Transparent)
                    )
                )

                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 1 until coords.size) {
                        lineTo(coords[i].x, coords[i].y)
                    }
                }
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                val selIdx = selectedPointIndex?.takeIf { it in coords.indices }
                if (selIdx != null) {
                    val selPt = coords[selIdx]
                    drawLine(
                        brush = Brush.verticalGradient(
                            listOf(
                                highlightRingColor.copy(alpha = 0.65f),
                                lineColor.copy(alpha = 0.25f),
                                Color.Transparent
                            )
                        ),
                        start = Offset(selPt.x, 0f),
                        end = Offset(selPt.x, h),
                        strokeWidth = 1.2.dp.toPx()
                    )
                }

                coords.forEachIndexed { idx, pt ->
                    val isSel = idx == selIdx
                    drawCircle(
                        color = (if (isSel) highlightRingColor else lineColor).copy(alpha = if (isSel) 0.28f else 0.16f),
                        radius = (if (isSel) 9.dp else 6.5.dp).toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = dotBg,
                        radius = (if (isSel) 5.2.dp else 4.dp).toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = if (isSel) highlightRingColor else lineColor,
                        radius = (if (isSel) 3.4.dp else 2.6.dp).toPx(),
                        center = pt
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                points.forEachIndexed { idx, (label, cents) ->
                    val isSel = idx == selectedPointIndex
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                selectedPointIndex = if (selectedPointIndex == idx) null else idx
                            }
                            .padding(horizontal = 2.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSel) highlightRingColor else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (cents > 0L || isSel) {
                            Text(
                                text = "¥${formatCentsFixed2(cents)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSel) highlightRingColor else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpenseUndoBar(
    pending: PendingExpenseDeletion,
    actionEnabled: Boolean,
    onUndo: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val expense = pending.expense
    val cat = ExpenseCategories.find(expense.categoryId, expense.isExpense)
    val sign = if (expense.isExpense) "-" else "+"
    val amountLabel = "${sign}¥${formatCentsFixed2(expense.amountCents)}"

    var undoClicked by remember(pending.token) { mutableStateOf(false) }
    val countdown = remember(pending.token) { Animatable(1f) }
    LaunchedEffect(pending.token) {
        countdown.snapTo(1f)
        countdown.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = pending.durationMillis.toInt(), easing = LinearEasing)
        )
    }

    val shape = RoundedCornerShape(16.dp)
    val containerColor = MaterialTheme.colorScheme.inverseSurface
    val primaryTextColor = MaterialTheme.colorScheme.inverseOnSurface
    val secondaryTextColor = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.78f)
    val actionBg = MaterialTheme.colorScheme.inversePrimary
    val actionContentColor = MaterialTheme.colorScheme.onPrimaryContainer
    val actionBorder: BorderStroke? = null
    val progressColor = MaterialTheme.colorScheme.inversePrimary
    val border: BorderStroke? = null
    val shadowColor = Color.Black

    Surface(
        shape = shape,
        color = containerColor,
        border = border,
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = shadowColor.copy(alpha = if (isDark) 0.65f else 0.28f),
                spotColor = shadowColor.copy(alpha = if (isDark) 0.70f else 0.28f),
                clip = false
            )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "已删除「${cat.label}」$amountLabel",
                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                        color = primaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = if (expense.note.isNotBlank()) {
                        "${expense.note} · 点击右侧可无损恢复"
                    } else {
                        "${expense.dateIso} · 点击右侧可无损恢复原位"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = actionBg,
                    contentColor = actionContentColor,
                    border = actionBorder,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 72.dp, minHeight = 40.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(enabled = actionEnabled && !undoClicked) {
                            undoClicked = true
                            onUndo()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "撤销删除",
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "撤销",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(progressColor.copy(alpha = 0.16f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(countdown.value.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(progressColor.copy(alpha = 0.88f))
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
