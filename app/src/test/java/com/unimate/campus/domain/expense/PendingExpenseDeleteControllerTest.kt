package com.unimate.campus.domain.expense

import com.unimate.campus.data.db.ExpenseEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalCoroutinesApi::class)
class PendingExpenseDeleteControllerTest {

    private fun sampleExpense(
        id: Long,
        amountCents: Long = 2500L,
        dateIso: String = "2026-12-18",
        timestampMillis: Long = 1_766_040_000_000L + id * 1_000L,
        note: String = "食堂套餐 #$id",
        type: String = ExpenseEntity.TYPE_EXPENSE,
        categoryId: String = "food"
    ) = ExpenseEntity(
        id = id,
        type = type,
        amountCents = amountCents,
        categoryId = categoryId,
        note = note,
        dateIso = dateIso,
        timestampMillis = timestampMillis
    )

    @Test
    fun singleDeleteThenUndoRestoresExactRecordAndSummaryWithoutDbMutation() = runTest {
        val dbList = mutableListOf(
            sampleExpense(id = 10L, amountCents = 1500_00L, type = ExpenseEntity.TYPE_INCOME, categoryId = "allowance", note = "12月生活费", dateIso = "2026-12-01", timestampMillis = 1_764_576_000_000L),
            sampleExpense(id = 11L, amountCents = 180_50L, dateIso = "2026-12-18", note = "聚餐"),
            sampleExpense(id = 12L, amountCents = 24_00L, dateIso = "2026-12-18", note = "咖啡")
        )
        val committed = mutableListOf<ExpenseEntity>()
        val controller = PendingExpenseDeleteController(
            scope = backgroundScope,
            onCommitDelete = { e ->
                committed += e
                dbList.removeAll { it.id == e.id }
            },
            undoWindowMillis = 4_500L
        )

        val pending = controller.scheduleDelete(dbList[1])
        assertNotNull(pending)
        assertEquals(setOf(11L), controller.hiddenExpenseIds.value)
        assertEquals(pending, controller.pendingDeletion.value)

        val visibleAfterDelete = dbList.filter { it.id !in controller.hiddenExpenseIds.value }
        val ym = YearMonth.of(2026, 12)
        val today = LocalDate.of(2026, 12, 18)
        val summaryAfterDelete = ExpenseSummaryCalculator.calculate(0L, visibleAfterDelete, ym, today)
        assertEquals(24_00L, summaryAfterDelete.totalExpenseCents)
        assertEquals(1500_00L - 24_00L, summaryAfterDelete.remainingBudgetCents)

        assertTrue(controller.undo(pending!!.token))
        assertNull(controller.pendingDeletion.value)
        assertEquals(emptySet<Long>(), controller.hiddenExpenseIds.value)
        assertEquals(1L, controller.restoreGeneration.value)

        advanceTimeBy(10_000L)
        runCurrent()
        assertTrue(committed.isEmpty())

        val visibleAfterUndo = dbList.filter { it.id !in controller.hiddenExpenseIds.value }
        assertEquals(3, visibleAfterUndo.size)
        val restored = visibleAfterUndo.first { it.id == 11L }
        assertEquals(180_50L, restored.amountCents)
        assertEquals("2026-12-18", restored.dateIso)
        assertEquals("聚餐", restored.note)

        val summaryAfterUndo = ExpenseSummaryCalculator.calculate(0L, visibleAfterUndo, ym, today)
        assertEquals(204_50L, summaryAfterUndo.totalExpenseCents)
        assertEquals(1500_00L - 204_50L, summaryAfterUndo.remainingBudgetCents)
    }

    @Test
    fun doubleTapUndoReturnsFalseOnSecondClick() = runTest {
        val committed = mutableListOf<ExpenseEntity>()
        val controller = PendingExpenseDeleteController(
            scope = backgroundScope,
            onCommitDelete = { committed += it },
            undoWindowMillis = 4_500L
        )
        val pending = controller.scheduleDelete(sampleExpense(21L))!!
        assertTrue(controller.undo(pending.token))
        assertFalse(controller.undo(pending.token))
        assertEquals(1L, controller.restoreGeneration.value)
        advanceUntilIdle()
        assertTrue(committed.isEmpty())
    }

    @Test
    fun timeoutCommitsDeletePermanentlyAndPrunesHiddenIdsOnDbSync() = runTest {
        val dbList = mutableListOf(sampleExpense(31L), sampleExpense(32L))
        val committed = mutableListOf<ExpenseEntity>()
        val controller = PendingExpenseDeleteController(
            scope = backgroundScope,
            onCommitDelete = { e ->
                committed += e
                dbList.removeAll { it.id == e.id }
            },
            undoWindowMillis = 4_500L
        )

        val pending = controller.scheduleDelete(dbList[0])!!
        assertEquals(setOf(31L), controller.hiddenExpenseIds.value)

        advanceTimeBy(4_499L)
        runCurrent()
        assertTrue(committed.isEmpty())
        assertEquals(pending, controller.pendingDeletion.value)

        advanceTimeBy(2L)
        runCurrent()
        assertEquals(listOf(31L), committed.map { it.id })
        assertNull(controller.pendingDeletion.value)
        assertEquals(setOf(31L), controller.hiddenExpenseIds.value)

        controller.pruneSyncedCommittedIds(dbList.mapTo(HashSet()) { it.id })
        assertEquals(emptySet<Long>(), controller.hiddenExpenseIds.value)
    }

    @Test
    fun consecutiveDeletesCommitPreviousImmediatelyAndUndoRestoresOnlyLatest() = runTest {
        val dbList = mutableListOf(sampleExpense(41L), sampleExpense(42L), sampleExpense(43L))
        val committed = mutableListOf<ExpenseEntity>()
        val controller = PendingExpenseDeleteController(
            scope = backgroundScope,
            onCommitDelete = { e ->
                committed += e
                dbList.removeAll { it.id == e.id }
            },
            undoWindowMillis = 4_500L
        )

        val pendingA = controller.scheduleDelete(dbList[0])!!
        advanceTimeBy(1_000L)
        runCurrent()

        val pendingB = controller.scheduleDelete(dbList[1])!!
        runCurrent()

        assertEquals(listOf(41L), committed.map { it.id })
        assertEquals(pendingB, controller.pendingDeletion.value)
        assertEquals(setOf(41L, 42L), controller.hiddenExpenseIds.value)
        assertFalse(controller.undo(pendingA.token))

        assertTrue(controller.undo(pendingB.token))
        assertNull(controller.pendingDeletion.value)
        controller.pruneSyncedCommittedIds(dbList.mapTo(HashSet()) { it.id })
        assertEquals(listOf(42L, 43L), dbList.map { it.id })
        assertEquals(emptySet<Long>(), controller.hiddenExpenseIds.value)
    }

    @Test
    fun flushPendingDeletesAndAwaitCommitsImmediatelyBeforeTabSwitchOrRestart() = runTest {
        val dbList = mutableListOf(sampleExpense(51L), sampleExpense(52L))
        val committed = mutableListOf<ExpenseEntity>()
        val controller = PendingExpenseDeleteController(
            scope = backgroundScope,
            onCommitDelete = { e ->
                committed += e
                dbList.removeAll { it.id == e.id }
            },
            undoWindowMillis = 4_500L
        )

        controller.scheduleDelete(dbList[0])
        advanceTimeBy(300L)
        controller.flushPendingDeletesAndAwait()

        assertEquals(listOf(51L), committed.map { it.id })
        assertNull(controller.pendingDeletion.value)
        assertEquals(listOf(52L), dbList.map { it.id })
    }

    @Test
    fun duplicateScheduleForSameExpenseIsIdempotent() = runTest {
        val committed = mutableListOf<ExpenseEntity>()
        val controller = PendingExpenseDeleteController(
            scope = backgroundScope,
            onCommitDelete = { committed += it },
            undoWindowMillis = 4_500L
        )

        val item = sampleExpense(61L)
        val first = controller.scheduleDelete(item)
        val second = controller.scheduleDelete(item)
        assertEquals(first, second)
        runCurrent()
        assertTrue(committed.isEmpty())
    }

    @Test
    fun commitFailureUnhidesRecordSoUiRemainsTruthful() = runTest {
        val controller = PendingExpenseDeleteController(
            scope = backgroundScope,
            onCommitDelete = { throw IllegalStateException("disk full") },
            undoWindowMillis = 4_500L
        )

        controller.scheduleDelete(sampleExpense(71L))
        assertEquals(setOf(71L), controller.hiddenExpenseIds.value)

        controller.flushPendingDeletesAndAwait()
        assertNull(controller.pendingDeletion.value)
        assertEquals(emptySet<Long>(), controller.hiddenExpenseIds.value)
    }
}
