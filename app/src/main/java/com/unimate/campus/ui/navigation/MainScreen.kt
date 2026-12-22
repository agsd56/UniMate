package com.unimate.campus.ui.navigation

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.unimate.campus.AppContainer
import com.unimate.campus.data.prefs.AppPreferencesState
import com.unimate.campus.ui.UniMateViewModelFactory
import com.unimate.campus.ui.alarm.AlarmScreen
import com.unimate.campus.ui.alarm.AlarmViewModel
import com.unimate.campus.ui.expense.ExpenseScreen
import com.unimate.campus.ui.expense.ExpenseViewModel
import com.unimate.campus.ui.profile.StudentProfileSheet
import com.unimate.campus.ui.settings.SettingsSheet
import com.unimate.campus.ui.timetable.TimetableScreen
import com.unimate.campus.ui.timetable.TimetableViewModel
import com.unimate.campus.ui.todo.TodoScreen
import com.unimate.campus.ui.todo.TodoViewModel
import com.unimate.campus.ui.tools.ToolsScreen
import com.unimate.campus.ui.tools.ToolsViewModel
import com.unimate.campus.widget.WidgetUpdater
import kotlinx.coroutines.launch

enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TIMETABLE("课表", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    EXPENSE("记账", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    ALARM("闹钟", Icons.Filled.Alarm, Icons.Outlined.Alarm),
    TODO("待办", Icons.Filled.CheckCircle, Icons.Outlined.CheckCircle),
    TOOLS("工具", Icons.Filled.Widgets, Icons.Outlined.Widgets)
}

@Composable
fun MainScreen(
    container: AppContainer,
    factory: UniMateViewModelFactory
) {
    val prefs by container.userPreferences.preferencesFlow.collectAsStateWithLifecycle(
        initialValue = AppPreferencesState()
    )
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentTab by rememberSaveable { mutableStateOf(AppTab.TIMETABLE) }
    var showSettings by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var prefillTodoCourse by remember { mutableStateOf<String?>(null) }

    val timetableVm: TimetableViewModel = viewModel(factory = factory)
    val expenseVm: ExpenseViewModel = viewModel(factory = factory)
    val alarmVm: AlarmViewModel = viewModel(factory = factory)
    val todoVm: TodoViewModel = viewModel(factory = factory)
    val toolsVm: ToolsViewModel = viewModel(factory = factory)

    val selectTab: (AppTab) -> Unit = { next ->
        if (currentTab == AppTab.EXPENSE && next != AppTab.EXPENSE) {
            expenseVm.flushPendingDelete()
        }
        currentTab = next
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar {
                AppTab.entries.forEach { tab ->
                    val selected = currentTab == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { selectTab(tab) },
                        icon = {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label
                            )
                        },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            when (currentTab) {
                AppTab.TIMETABLE -> TimetableScreen(
                    viewModel = timetableVm,
                    onOpenSettings = { showSettings = true },
                    onNavigateToAlarm = { currentTab = AppTab.ALARM },
                    onCreateTodoForCourse = { courseName ->
                        prefillTodoCourse = courseName
                        currentTab = AppTab.TODO
                    }
                )
                AppTab.EXPENSE -> ExpenseScreen(
                    viewModel = expenseVm,
                    onOpenSettings = { showSettings = true }
                )
                AppTab.ALARM -> AlarmScreen(
                    viewModel = alarmVm,
                    onOpenSettings = { showSettings = true }
                )
                AppTab.TODO -> TodoScreen(
                    viewModel = todoVm,
                    prefillCourseName = prefillTodoCourse,
                    onClearPrefillCourse = { prefillTodoCourse = null },
                    onOpenSettings = { showSettings = true }
                )
                AppTab.TOOLS -> ToolsScreen(
                    viewModel = toolsVm,
                    onNavigateToTimetable = { currentTab = AppTab.TIMETABLE },
                    onNavigateToExpense = { currentTab = AppTab.EXPENSE },
                    onNavigateToAlarm = { currentTab = AppTab.ALARM },
                    onNavigateToTodo = { currentTab = AppTab.TODO },
                    onOpenProfile = { showProfileSheet = true },
                    onOpenSettings = { showSettings = true }
                )
            }
        }
    }

    if (showSettings) {
        SettingsSheet(
            prefs = prefs,
            onDismiss = { showSettings = false },
            onOpenProfile = {
                showSettings = false
                showProfileSheet = true
            },
            onSelectThemeMode = { mode ->
                scope.launch {
                    container.userPreferences.setThemeMode(mode)
                    WidgetUpdater.refreshAllWidgets(context)
                }
            },
            onSelectColorSeed = { seed ->
                scope.launch {
                    container.userPreferences.setColorSeed(seed)
                    WidgetUpdater.refreshAllWidgets(context)
                }
            },
            onSelectSemesterStartDate = { date ->
                timetableVm.setSemesterStartDate(date)
            }
        )
    }

    if (showProfileSheet) {
        StudentProfileSheet(
            profile = prefs.resolvedProfile,
            onDismiss = { showProfileSheet = false },
            onSave = { updated ->
                toolsVm.saveStudentProfile(updated)
                showProfileSheet = false
            },
            onCopyText = { label, value ->
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText(label, value))
                Toast.makeText(context, "已复制$label", Toast.LENGTH_SHORT).show()
            }
        )
    }
}
