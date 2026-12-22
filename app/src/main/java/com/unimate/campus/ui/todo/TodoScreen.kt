package com.unimate.campus.ui.todo

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.unimate.campus.data.db.TodoEntity
import com.unimate.campus.domain.todo.TodoReminderCalculator
import com.unimate.campus.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import com.unimate.campus.ui.theme.SectionHeader

private val NORMAL_YELLOW = Color(0xFFF59E0B)
private val NORMAL_YELLOW_DARK_TEXT = Color(0xFFB45309)
private val URGENT_RED = Color(0xFFDC2626)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoScreen(
    viewModel: TodoViewModel,
    prefillCourseName: String?,
    onClearPrefillCourse: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val isDark = LocalIsDarkTheme.current

    var editingTodo by remember { mutableStateOf<TodoEntity?>(null) }

    LaunchedEffect(prefillCourseName) {
        if (!prefillCourseName.isNullOrBlank()) {
            editingTodo = TodoEntity(
                title = "",
                category = "作业",
                priority = 1,
                linkedCourseName = prefillCourseName,
                dueDateTimeMillis = LocalDateTime.of(LocalDate.now().plusDays(1), LocalTime.of(20, 0))
                    .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                reminderEnabled = true
            )
            onClearPrefillCourse()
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
                                text = "校园待办与提醒",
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
            },
            floatingActionButton = {
                FloatingActionButton(onClick = {
                        editingTodo = TodoEntity(
                            title = "",
                            category = "作业",
                            priority = 1,
                            dueDateTimeMillis = LocalDateTime.of(LocalDate.now(), LocalTime.of(20, 0))
                                .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                            reminderEnabled = true
                        )
                    }) { Icon(Icons.Filled.Add, contentDescription = "新建待办") }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {

                                Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TodoFilter.entries.forEach { f ->
                    val selected = state.filter == f
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.setFilter(f) },
                        label = { Text(f.label) },
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TodoCategories.ALL.forEach { cat ->
                    val selected = state.selectedCategory == cat
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.setCategory(cat) },
                        label = { Text(cat) },
                    )
                }
            }

            val isEmpty = state.overdueTodos.isEmpty() &&
                state.activeTodos.isEmpty() &&
                state.completedTodos.isEmpty()

            if (isEmpty) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                            imageVector = Icons.Filled.TaskAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(56.dp)
                        )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "当前没有待办事项",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "设为「普通(黄)」或「紧急(红)」的待办将自动常驻通知栏；紧急待办还可设置高频提醒（如 2 小时 3 次）。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 108.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (state.overdueTodos.isNotEmpty()) {
                        item {
                            Text(
                                text = "已逾期 (${state.overdueTodos.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = URGENT_RED
                            )
                        }
                        items(state.overdueTodos, key = { "ov_${it.id}" }) { todo ->
                            TodoCard(
                                todo = todo,
                                isOverdue = true,
                                onToggleComplete = { viewModel.toggleComplete(todo) },
                                onClick = { editingTodo = todo },
                                onDelete = {
                                    viewModel.deleteTodo(todo)
                                    scope.launch {
                                        val res = snackbarHostState.showSnackbar("已删除「${todo.title}」", "撤销", duration = SnackbarDuration.Short)
                                        if (res == SnackbarResult.ActionPerformed) viewModel.saveTodo(todo)
                                    }
                                }
                            )
                        }
                    }

                    if (state.activeTodos.isNotEmpty()) {
                        item {
                            SectionHeader(title = "待完成 (${state.activeTodos.size})")
                        }
                        items(state.activeTodos, key = { "ac_${it.id}" }) { todo ->
                            TodoCard(
                                todo = todo,
                                isOverdue = false,
                                onToggleComplete = { viewModel.toggleComplete(todo) },
                                onClick = { editingTodo = todo },
                                onDelete = {
                                    viewModel.deleteTodo(todo)
                                    scope.launch {
                                        val res = snackbarHostState.showSnackbar("已删除「${todo.title}」", "撤销", duration = SnackbarDuration.Short)
                                        if (res == SnackbarResult.ActionPerformed) viewModel.saveTodo(todo)
                                    }
                                }
                            )
                        }
                    }

                    if (state.completedTodos.isNotEmpty()) {
                        item {
                            Text(
                                text = "已完成 (${state.completedTodos.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        items(state.completedTodos, key = { "dn_${it.id}" }) { todo ->
                            TodoCard(
                                todo = todo,
                                isOverdue = false,
                                onToggleComplete = { viewModel.toggleComplete(todo) },
                                onClick = { editingTodo = todo },
                                onDelete = {
                                    viewModel.deleteTodo(todo)
                                    scope.launch {
                                        val res = snackbarHostState.showSnackbar("已删除「${todo.title}」", "撤销", duration = SnackbarDuration.Short)
                                        if (res == SnackbarResult.ActionPerformed) viewModel.saveTodo(todo)
                                    }
                                }
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
        }
        }
    }

    val toEdit = editingTodo
    if (toEdit != null) {
        TodoEditorSheet(
            initial = toEdit,
            courseNames = state.courseNames,
            onDismiss = { editingTodo = null },
            onSave = { saved ->
                viewModel.saveTodo(saved)
                editingTodo = null
            }
        )
    }
}

@Composable
private fun TodoCard(
    todo: TodoEntity,
    isOverdue: Boolean,
    onToggleComplete: () -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    var prevCompleted by remember(todo.id) { mutableStateOf(todo.isCompleted) }
    val slashProgress = remember(todo.id) { Animatable(0f) }

    LaunchedEffect(todo.isCompleted) {
        if (false) {
            slashProgress.snapTo(0f)
            slashProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)
            )
        } else {
            slashProgress.snapTo(0f)
        }
        prevCompleted = todo.isCompleted
    }

    val cardAlpha = 1f
    val containerColor = when {
        todo.isCompleted -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = cardAlpha)
        todo.priority == 2 || isOverdue -> (if (isDark) Color(0xFF3E1818) else Color(0xFFFEF2F2)).copy(alpha = cardAlpha)
        todo.priority == 1 -> (if (isDark) Color(0xFF362A0F) else Color(0xFFFFFBEB)).copy(alpha = cardAlpha)
        else -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = cardAlpha)
    }

    val stripeBrush = when {
        todo.isCompleted -> SolidColor(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        todo.priority == 2 || isOverdue -> SolidColor(URGENT_RED)
        todo.priority == 1 -> SolidColor(NORMAL_YELLOW)
        else -> SolidColor(MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
    }

    val priorityLabel = when (todo.priority) {
        2 -> "紧急"
        1 -> "普通"
        else -> "低优"
    }
    val priorityTextColor = when (todo.priority) {
        2 -> if (isDark) Color(0xFFFCA5A5) else URGENT_RED
        1 -> if (isDark) Color(0xFFFCD34D) else NORMAL_YELLOW_DARK_TEXT
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val cardBorder: BorderStroke? = null

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = cardBorder,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (todo.isCompleted) 0.65f else 1f)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(stripeBrush)
            )

            Checkbox(
                checked = todo.isCompleted,
                onCheckedChange = { onToggleComplete() },
                modifier = Modifier.padding(start = 4.dp)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 10.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = todo.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            textDecoration = if (todo.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (todo.description.isNotBlank()) {
                    Text(
                        text = todo.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BadgeChip(text = priorityLabel, color = priorityTextColor)
                    BadgeChip(text = todo.category, color = MaterialTheme.colorScheme.secondary)

                    if (!todo.isCompleted && todo.priority >= 1) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .background(
                                    priorityTextColor.copy(alpha = 0.12f),
                                    RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PushPin,
                                contentDescription = null,
                                tint = priorityTextColor,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "常驻",
                                style = MaterialTheme.typography.labelSmall,
                                color = priorityTextColor
                            )
                        }
                    }

                    if (!todo.isCompleted && todo.priority == 2 && todo.reminderEnabled) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .background(
                                    URGENT_RED.copy(alpha = 0.14f),
                                    RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Repeat,
                                contentDescription = null,
                                tint = priorityTextColor,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "每${todo.urgentIntervalHours}小时${todo.urgentRepeatCount}次",
                                style = MaterialTheme.typography.labelSmall,
                                color = priorityTextColor
                            )
                        }
                    }

                    if (todo.linkedCourseName.isNotBlank()) {
                        BadgeChip(text = todo.linkedCourseName, color = MaterialTheme.colorScheme.tertiary)
                    }

                    todo.dueDateTimeMillis?.let { millis ->
                        val dt = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDateTime()
                        val str = dt.format(DateTimeFormatter.ofPattern("M/d HH:mm"))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (todo.reminderEnabled && !todo.isCompleted) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsActive,
                                    contentDescription = null,
                                    tint = if (isOverdue) URGENT_RED else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                            }
                            Text(
                                text = str,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isOverdue) URGENT_RED else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = "删除")
            }

        }
    }
}

@Composable
private fun BadgeChip(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.14f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TodoEditorSheet(
    initial: TodoEntity,
    courseNames: List<String>,
    onDismiss: () -> Unit,
    onSave: (TodoEntity) -> Unit
) {
    val initDt = initial.dueDateTimeMillis?.let {
        Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDateTime()
    } ?: LocalDateTime.of(LocalDate.now(), LocalTime.of(20, 0))

    var title by remember { mutableStateOf(initial.title) }
    var description by remember { mutableStateOf(initial.description) }
    var category by remember { mutableStateOf(initial.category) }
    var priority by remember { mutableIntStateOf(initial.priority) }
    var linkedCourse by remember { mutableStateOf(initial.linkedCourseName) }
    var hasDue by remember { mutableStateOf(initial.dueDateTimeMillis != null) }
    var dueDate by remember { mutableStateOf(initDt.toLocalDate()) }
    var dueTime by remember { mutableStateOf(initDt.toLocalTime()) }
    var reminderEnabled by remember { mutableStateOf(initial.reminderEnabled) }
    var urgentIntervalHours by remember { mutableIntStateOf(initial.urgentIntervalHours.coerceIn(1, 24)) }
    var urgentRepeatCount by remember { mutableIntStateOf(initial.urgentRepeatCount.coerceIn(1, 12)) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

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
                text = if (initial.id == 0L) "新建待办事项" else "编辑待办事项",
                style = MaterialTheme.typography.titleLarge
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("待办内容 *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("备注 / 实验要求 / 提交平台") },
                modifier = Modifier.fillMaxWidth()
            )

            Text("分类", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TodoCategories.EDITABLE.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) }
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("优先级与通知栏常驻", style = MaterialTheme.typography.labelLarge)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val items = listOf(
                        Triple(0, "低优", Color(0xFF64748B)),
                        Triple(1, "普通(黄)", NORMAL_YELLOW),
                        Triple(2, "紧急(红)", URGENT_RED)
                    )
                    items.forEachIndexed { idx, (pVal, pLabel, dotColor) ->
                        SegmentedButton(
                            selected = priority == pVal,
                            onClick = { priority = pVal },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3),
                                                        icon = {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .background(dotColor, CircleShape)
                                )
                            }
                        ) { Text(pLabel) }
                    }
                }
                Text(
                    text = when (priority) {
                        1 -> "「普通」待办将以黄色常驻显示在通知栏，直到标记完成。"
                        2 -> "「紧急」待办将以红色常驻通知栏，并可开启高频循环提醒。"
                        else -> "「低优」待办仅在列表展示（若设置截止提醒则到点通知）。"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (priority == 2) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = URGENT_RED.copy(alpha = 0.08f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "紧急高频循环提醒",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = URGENT_RED
                                )
                                Text(
                                    text = TodoReminderCalculator.formatUrgentFrequency(
                                        urgentIntervalHours,
                                        urgentRepeatCount
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                        }

                        if (reminderEnabled) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    1 to 1,
                                    1 to 2,
                                    2 to 3,
                                    3 to 1
                                ).forEach { (h, c) ->
                                    FilterChip(
                                        selected = urgentIntervalHours == h && urgentRepeatCount == c,
                                        onClick = {
                                            urgentIntervalHours = h
                                            urgentRepeatCount = c
                                        },
                                        label = { Text("${h}小时${c}次") }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                StepperBox(
                                    label = "周期(小时)",
                                    value = urgentIntervalHours,
                                    onDecrement = { urgentIntervalHours = (urgentIntervalHours - 1).coerceAtLeast(1) },
                                    onIncrement = { urgentIntervalHours = (urgentIntervalHours + 1).coerceAtMost(24) },
                                    modifier = Modifier.weight(1f)
                                )
                                StepperBox(
                                    label = "提醒次数",
                                    value = urgentRepeatCount,
                                    onDecrement = { urgentRepeatCount = (urgentRepeatCount - 1).coerceAtLeast(1) },
                                    onIncrement = { urgentRepeatCount = (urgentRepeatCount + 1).coerceAtMost(12) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            if (courseNames.isNotEmpty()) {
                Text("关联课程", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = linkedCourse.isBlank(),
                        onClick = { linkedCourse = "" },
                        label = { Text("无") }
                    )
                    courseNames.forEach { name ->
                        FilterChip(
                            selected = linkedCourse == name,
                            onClick = { linkedCourse = name },
                            label = { Text(name) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("设置截止时间", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = hasDue, onCheckedChange = { hasDue = it })
            }

            if (hasDue) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("${dueDate.monthValue}月${dueDate.dayOfMonth}日")
                    }
                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(dueTime.format(DateTimeFormatter.ofPattern("HH:mm")))
                    }
                }

                if (priority != 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("到点通知提醒", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                    }
                }
            }

            Button(
                onClick = {
                    val dueMillis = if (hasDue) {
                        LocalDateTime.of(dueDate, dueTime)
                            .atZone(ZoneId.systemDefault())
                            .toInstant()
                            .toEpochMilli()
                    } else {
                        null
                    }
                    val finalReminderEnabled = when {
                        priority == 2 -> reminderEnabled
                        else -> hasDue && reminderEnabled
                    }
                    onSave(
                        initial.copy(
                            title = title.trim(),
                            description = description.trim(),
                            category = category,
                            priority = priority,
                            linkedCourseName = linkedCourse,
                            dueDateTimeMillis = dueMillis,
                            reminderEnabled = finalReminderEnabled,
                            urgentIntervalHours = urgentIntervalHours,
                            urgentRepeatCount = urgentRepeatCount
                        )
                    )
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("保存待办")
            }
        }
    }

    if (showDatePicker) {
        val initMillis = dueDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { m ->
                        dueDate = Instant.ofEpochMilli(m).atZone(ZoneOffset.UTC).toLocalDate()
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
        val tState = rememberTimePickerState(initialHour = dueTime.hour, initialMinute = dueTime.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("选择提醒时间") },
            text = { TimePicker(state = tState) },
            confirmButton = {
                Button(onClick = {
                    dueTime = LocalTime.of(tState.hour, tState.minute)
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
private fun StepperBox(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedIconButton(onClick = onDecrement, modifier = Modifier.size(32.dp)) {
                Text("-", fontWeight = FontWeight.Bold)
            }
            Text("$value", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            OutlinedIconButton(onClick = onIncrement, modifier = Modifier.size(32.dp)) {
                Text("+", fontWeight = FontWeight.Bold)
            }
        }
    }
}
