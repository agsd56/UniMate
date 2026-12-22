package com.unimate.campus.ui.settings

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.unimate.campus.BuildConfig
import com.unimate.campus.data.prefs.AppPreferencesState
import com.unimate.campus.data.prefs.ColorSeed
import com.unimate.campus.data.prefs.ThemeMode
import com.unimate.campus.ui.theme.SlidingSegmentedControl
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    prefs: AppPreferencesState,
    onDismiss: () -> Unit,
    onOpenProfile: () -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectColorSeed: (ColorSeed) -> Unit,
    onSelectSemesterStartDate: (LocalDate) -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("外观与学期设置", style = MaterialTheme.typography.titleLarge)

            val resolvedProfile = prefs.resolvedProfile
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenProfile)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Badge,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "个人信息与学籍",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val infoLine = buildString {
                            append(resolvedProfile.name.ifBlank { "未填写姓名" })
                            if (resolvedProfile.studentId.isNotBlank()) {
                                append(" · 学号 ${resolvedProfile.studentId}")
                            } else {
                                append(" · 点击填写学号与班级")
                            }
                        }
                        Text(
                            text = infoLine,
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FilledTonalButton(
                        onClick = onOpenProfile,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text("查看/修改", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            Text("主题模式", style = MaterialTheme.typography.labelLarge)
            val themeModes = ThemeMode.entries
            SlidingSegmentedControl(
                options = themeModes.map { it.label },
                selectedIndex = themeModes.indexOf(prefs.themeMode).coerceAtLeast(0),
                onSelect = { idx -> onSelectThemeMode(themeModes[idx]) },
                modifier = Modifier.fillMaxWidth()
            )

            Text("Material Design 主题色", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ColorSeed.entries.forEach { seed ->
                    if (seed == ColorSeed.DYNAMIC && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                        return@forEach
                    }
                    FilterChip(
                        selected = prefs.colorSeed == seed,
                        onClick = { onSelectColorSeed(seed) },
                        label = { Text(seed.label) }
                    )
                }
            }

            Text("第一周周一（开学日期校准）", style = MaterialTheme.typography.labelLarge)
            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("当前设置：${prefs.semesterStartDate}（点击修改）")
            }

            Text(
                text = "校园助手 UniMate v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE}) · 适配 Android 8.0 及以上系统 · 数据全部本地离线存储",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (showDatePicker) {
        val initMillis = prefs.semesterStartDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { m ->
                        val date = Instant.ofEpochMilli(m).atZone(ZoneOffset.UTC).toLocalDate()
                        onSelectSemesterStartDate(date)
                    }
                    showDatePicker = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("取消") }
            }
        ) { DatePicker(state = pickerState) }
    }
}
