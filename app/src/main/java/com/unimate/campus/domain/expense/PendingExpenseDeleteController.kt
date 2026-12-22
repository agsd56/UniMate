package com.unimate.campus.domain.expense

import com.unimate.campus.data.db.ExpenseEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong

data class PendingExpenseDeletion(
    val expense: ExpenseEntity,
    val token: Long,
    val durationMillis: Long = DEFAULT_UNDO_WINDOW_MS
) {
    companion object {
        const val DEFAULT_UNDO_WINDOW_MS = 4_500L
    }
}

/**
 * Coordinates delayed hard-deletes for expense rows so Undo restores the exact original
 * record losslessly in place, while consecutive deletes, tab switches, or app backgrounding
 * flush prior pending deletions cleanly to persistence.
 */
class PendingExpenseDeleteController(
    private val scope: CoroutineScope,
    private val onCommitDelete: suspend (ExpenseEntity) -> Unit,
    private val undoWindowMillis: Long = PendingExpenseDeletion.DEFAULT_UNDO_WINDOW_MS
) {
    private val lock = Any()
    private val nextToken = AtomicLong(1L)

    private val _pendingDeletion = MutableStateFlow<PendingExpenseDeletion?>(null)
    val pendingDeletion: StateFlow<PendingExpenseDeletion?> = _pendingDeletion.asStateFlow()

    private val _hiddenExpenseIds = MutableStateFlow<Set<Long>>(emptySet())
    val hiddenExpenseIds: StateFlow<Set<Long>> = _hiddenExpenseIds.asStateFlow()

    private val _restoreGeneration = MutableStateFlow(0L)
    val restoreGeneration: StateFlow<Long> = _restoreGeneration.asStateFlow()

    private var activeTimerJob: Job? = null
    private val inFlightCommitIds = mutableSetOf<Long>()
    private val committedAwaitingSyncIds = mutableSetOf<Long>()
    private val committingJobs = mutableMapOf<Long, Job>()

    fun scheduleDelete(expense: ExpenseEntity): PendingExpenseDeletion? {
        if (expense.id == 0L) return null

        var previousToCommit: ExpenseEntity? = null
        val created: PendingExpenseDeletion

        synchronized(lock) {
            val existing = _pendingDeletion.value
            if (existing?.expense?.id == expense.id) {
                return existing
            }
            if (expense.id in inFlightCommitIds || expense.id in committedAwaitingSyncIds) {
                return null
            }

            if (existing != null) {
                activeTimerJob?.cancel()
                activeTimerJob = null
                inFlightCommitIds.add(existing.expense.id)
                previousToCommit = existing.expense
            }

            val token = nextToken.getAndIncrement()
            created = PendingExpenseDeletion(
                expense = expense.copy(),
                token = token,
                durationMillis = undoWindowMillis
            )
            _pendingDeletion.value = created
            recomputeHiddenIdsLocked()
            activeTimerJob = scope.launch {
                delay(undoWindowMillis)
                commitIfTokenMatches(token)
            }
        }

        previousToCommit?.let { launchCommit(it) }
        return created
    }

    fun undo(token: Long): Boolean {
        synchronized(lock) {
            val current = _pendingDeletion.value ?: return false
            if (current.token != token) return false
            activeTimerJob?.cancel()
            activeTimerJob = null
            _pendingDeletion.value = null
            recomputeHiddenIdsLocked()
        }
        _restoreGeneration.update { it + 1L }
        return true
    }

    fun flushPendingDeletes(): Job? {
        val toCommit: ExpenseEntity
        synchronized(lock) {
            val current = _pendingDeletion.value ?: return null
            activeTimerJob?.cancel()
            activeTimerJob = null
            _pendingDeletion.value = null
            inFlightCommitIds.add(current.expense.id)
            recomputeHiddenIdsLocked()
            toCommit = current.expense
        }
        return launchCommit(toCommit)
    }

    suspend fun flushPendingDeletesAndAwait() {
        flushPendingDeletes()
        val jobs = synchronized(lock) { committingJobs.values.toList() }
        jobs.forEach { it.join() }
    }

    fun pruneSyncedCommittedIds(observedDbIds: Set<Long>) {
        synchronized(lock) {
            val removed = committedAwaitingSyncIds.removeAll { it !in observedDbIds }
            if (removed) {
                recomputeHiddenIdsLocked()
            }
        }
    }

    fun onExpenseRestoredOrSaved(expenseId: Long) {
        if (expenseId == 0L) return
        synchronized(lock) {
            if (committedAwaitingSyncIds.remove(expenseId)) {
                recomputeHiddenIdsLocked()
            }
        }
    }

    fun cancelAll() {
        synchronized(lock) {
            activeTimerJob?.cancel()
            activeTimerJob = null
            _pendingDeletion.value = null
            committedAwaitingSyncIds.clear()
            recomputeHiddenIdsLocked()
        }
    }

    private fun commitIfTokenMatches(token: Long) {
        val toCommit: ExpenseEntity
        synchronized(lock) {
            val current = _pendingDeletion.value ?: return
            if (current.token != token) return
            activeTimerJob = null
            _pendingDeletion.value = null
            inFlightCommitIds.add(current.expense.id)
            recomputeHiddenIdsLocked()
            toCommit = current.expense
        }
        launchCommit(toCommit)
    }

    private fun launchCommit(expense: ExpenseEntity): Job {
        val job = scope.launch {
            withContext(NonCancellable) {
                val result = runCatching { onCommitDelete(expense) }
                synchronized(lock) {
                    inFlightCommitIds.remove(expense.id)
                    if (result.isSuccess) {
                        committedAwaitingSyncIds.add(expense.id)
                    }
                    committingJobs.remove(expense.id)
                    recomputeHiddenIdsLocked()
                }
            }
        }
        synchronized(lock) {
            if (job.isActive) {
                committingJobs[expense.id] = job
            }
        }
        return job
    }

    private fun recomputeHiddenIdsLocked() {
        val pendingId = _pendingDeletion.value?.expense?.id?.takeIf { it != 0L }
        val next = HashSet<Long>(inFlightCommitIds.size + committedAwaitingSyncIds.size + 1)
        next.addAll(inFlightCommitIds)
        next.addAll(committedAwaitingSyncIds)
        if (pendingId != null) {
            next.add(pendingId)
        }
        _hiddenExpenseIds.value = next
    }
}
