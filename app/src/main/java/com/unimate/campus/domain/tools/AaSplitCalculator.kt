package com.unimate.campus.domain.tools

import java.util.Locale
import kotlin.math.min

data class AaPersonPayment(
    val name: String,
    val paidCents: Long
)

data class AaTransfer(
    val fromName: String,
    val toName: String,
    val amountCents: Long
)

data class AaSettlementResult(
    val title: String,
    val peopleCount: Int,
    val totalCents: Long,
    val perPersonCents: Long,
    val remainderCents: Int,
    val transfers: List<AaTransfer>,
    val summaryText: String
)

object AaSplitCalculator {

    fun calculateEqualSplit(
        title: String,
        totalCents: Long,
        peopleCount: Int
    ): AaSettlementResult {
        val safeCount = peopleCount.coerceAtLeast(1)
        val safeTotal = totalCents.coerceAtLeast(0L)
        val perPerson = safeTotal / safeCount
        val remainder = (safeTotal % safeCount).toInt()
        val label = title.trim().ifBlank { "宿舍 AA 分摊" }

        val summary = buildString {
            appendLine("【$label】AA 账单明细")
            appendLine("总金额：¥${formatYuan(safeTotal)}")
            appendLine("参与人数：$safeCount 人")
            append("每人应付：¥${formatYuan(perPerson)}")
            if (remainder > 0) {
                append("（另多出 ¥${formatYuan(remainder.toLong())} 零头）")
            }
        }

        return AaSettlementResult(
            title = label,
            peopleCount = safeCount,
            totalCents = safeTotal,
            perPersonCents = perPerson,
            remainderCents = remainder,
            transfers = emptyList(),
            summaryText = summary
        )
    }

    fun calculateSettlement(
        title: String,
        payers: List<AaPersonPayment>
    ): AaSettlementResult {
        val clean = payers.mapIndexed { idx, p ->
            AaPersonPayment(
                name = p.name.trim().ifBlank { "室友${idx + 1}" },
                paidCents = p.paidCents.coerceAtLeast(0L)
            )
        }
        if (clean.isEmpty()) {
            return calculateEqualSplit(title, 0L, 1)
        }

        val count = clean.size
        val total = clean.sumOf { it.paidCents }
        val baseShare = total / count
        val remainder = (total % count).toInt()
        val label = title.trim().ifBlank { "宿舍 AA 结算" }

        data class MutableBalance(val name: String, var netCents: Long)

        val creditors = mutableListOf<MutableBalance>()
        val debtors = mutableListOf<MutableBalance>()

        clean.forEachIndexed { idx, p ->
            val targetShare = baseShare + if (idx < remainder) 1L else 0L
            val net = p.paidCents - targetShare
            when {
                net > 0L -> creditors.add(MutableBalance(p.name, net))
                net < 0L -> debtors.add(MutableBalance(p.name, -net))
            }
        }

        creditors.sortByDescending { it.netCents }
        debtors.sortByDescending { it.netCents }

        val transfers = mutableListOf<AaTransfer>()
        var cIdx = 0
        var dIdx = 0
        while (cIdx < creditors.size && dIdx < debtors.size) {
            val creditor = creditors[cIdx]
            val debtor = debtors[dIdx]
            val settle = min(creditor.netCents, debtor.netCents)
            if (settle > 0L) {
                transfers.add(
                    AaTransfer(
                        fromName = debtor.name,
                        toName = creditor.name,
                        amountCents = settle
                    )
                )
            }
            creditor.netCents -= settle
            debtor.netCents -= settle
            if (creditor.netCents == 0L) cIdx++
            if (debtor.netCents == 0L) dIdx++
        }

        val summary = buildString {
            appendLine("【$label】宿舍 AA 结算")
            appendLine("总消费：¥${formatYuan(total)}（$count 人均摊 ¥${formatYuan(baseShare)}/人）")
            if (transfers.isEmpty()) {
                append("大家垫付刚好持平，无需互相转账。")
            } else {
                appendLine("转账方案：")
                transfers.forEach { t ->
                    appendLine("• ${t.fromName} → ${t.toName}：¥${formatYuan(t.amountCents)}")
                }
            }
        }.trimEnd()

        return AaSettlementResult(
            title = label,
            peopleCount = count,
            totalCents = total,
            perPersonCents = baseShare,
            remainderCents = remainder,
            transfers = transfers,
            summaryText = summary
        )
    }

    fun formatYuan(cents: Long): String {
        return if (cents % 100L == 0L) {
            String.format(Locale.CHINA, "%.0f", cents / 100.0)
        } else {
            String.format(Locale.CHINA, "%.2f", cents / 100.0)
        }
    }
}
