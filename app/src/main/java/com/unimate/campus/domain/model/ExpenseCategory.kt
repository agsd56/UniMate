package com.unimate.campus.domain.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.ui.graphics.vector.ImageVector

data class ExpenseCategoryInfo(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val colorHex: Long,
    val isExpense: Boolean
)

object ExpenseCategoryLabels {
    val LABELS: Map<String, String> = mapOf(
        "food" to "餐饮美食",
        "snacks" to "零食饮品",
        "daily" to "日用百货",
        "transport" to "交通出行",
        "study" to "学习资料",
        "social" to "娱乐社交",
        "clothing" to "服饰美妆",
        "network" to "通讯网费",
        "medical" to "医疗健康",
        "other_exp" to "其他支出",
        "allowance" to "生活费",
        "part_time" to "兼职收入",
        "scholarship" to "奖助学金",
        "secondhand" to "二手闲置",
        "gift" to "红包转账",
        "other_inc" to "其他收入"
    )

    fun labelFor(id: String, isExpense: Boolean): String {
        return LABELS[id] ?: if (isExpense) "其他支出" else "其他收入"
    }
}

object ExpenseCategories {
    val EXPENSE: List<ExpenseCategoryInfo> = listOf(
        ExpenseCategoryInfo("food", "餐饮美食", Icons.Outlined.Restaurant, 0xFFEF6C00, true),
        ExpenseCategoryInfo("snacks", "零食饮品", Icons.Outlined.Coffee, 0xFFF59E0B, true),
        ExpenseCategoryInfo("daily", "日用百货", Icons.Outlined.ShoppingBag, 0xFF0EA5E9, true),
        ExpenseCategoryInfo("transport", "交通出行", Icons.Outlined.DirectionsBus, 0xFF10B981, true),
        ExpenseCategoryInfo("study", "学习资料", Icons.Outlined.AutoStories, 0xFF6366F1, true),
        ExpenseCategoryInfo("social", "娱乐社交", Icons.Outlined.SportsEsports, 0xFFEC4899, true),
        ExpenseCategoryInfo("clothing", "服饰美妆", Icons.Outlined.Checkroom, 0xFF8B5CF6, true),
        ExpenseCategoryInfo("network", "通讯网费", Icons.Outlined.Wifi, 0xFF14B8A6, true),
        ExpenseCategoryInfo("medical", "医疗健康", Icons.Outlined.LocalHospital, 0xFFEF4444, true),
        ExpenseCategoryInfo("other_exp", "其他支出", Icons.Outlined.MoreHoriz, 0xFF64748B, true)
    )

    val INCOME: List<ExpenseCategoryInfo> = listOf(
        ExpenseCategoryInfo("allowance", "生活费", Icons.Outlined.AccountBalanceWallet, 0xFF16A34A, false),
        ExpenseCategoryInfo("part_time", "兼职收入", Icons.Outlined.WorkOutline, 0xFF0284C7, false),
        ExpenseCategoryInfo("scholarship", "奖助学金", Icons.Outlined.School, 0xFF7C3AED, false),
        ExpenseCategoryInfo("secondhand", "二手闲置", Icons.Outlined.Storefront, 0xFFD97706, false),
        ExpenseCategoryInfo("gift", "红包转账", Icons.Outlined.CardGiftcard, 0xFFE11D48, false),
        ExpenseCategoryInfo("other_inc", "其他收入", Icons.Outlined.MoreHoriz, 0xFF64748B, false)
    )

    val ALL: Map<String, ExpenseCategoryInfo> = (EXPENSE + INCOME).associateBy { it.id }

    fun find(id: String, isExpense: Boolean): ExpenseCategoryInfo {
        return ALL[id] ?: if (isExpense) EXPENSE.last() else INCOME.last()
    }
}
