package com.example.reliability

import android.content.Context
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

enum class JobPriority(val label: String) {
    HIGH("High"),
    NORMAL("Normal"),
    LOW("Low"),
}

data class PoolMetrics(
    val highRunning: Int = 0,
    val normalRunning: Int = 0,
    val lowRunning: Int = 0,
    val completedJobs: Int = 0,
    val coalescedCacheHits: Int = 0,
    val lastJobLabel: String = "Idle",
    val lastJobPriority: JobPriority = JobPriority.NORMAL,
)

data class WorkspaceEvent(
    val id: Long = System.nanoTime(),
    val category: String,
    val message: String,
    val priority: JobPriority = JobPriority.NORMAL,
    val timestampMs: Long = System.currentTimeMillis(),
)

/**
 * Real-time in-app event stream backed by a buffered SharedFlow.
 */
object EventStreamHub {
    private val _events = MutableSharedFlow<WorkspaceEvent>(
        replay = 25,
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val events: SharedFlow<WorkspaceEvent> = _events.asSharedFlow()

    fun emit(category: String, message: String, priority: JobPriority = JobPriority.NORMAL) {
        _events.tryEmit(
            WorkspaceEvent(
                category = category,
                message = message,
                priority = priority,
            )
        )
    }
}

/**
 * Isolated bounded thread pools keyed by priority so slow background work
 * (auto-archive, summary rebuild) can never starve urgent user saves.
 */
class PriorityTaskScheduler {
    private val highCounter = AtomicInteger(0)
    private val normalCounter = AtomicInteger(0)
    private val lowCounter = AtomicInteger(0)

    private val highExecutor = Executors.newFixedThreadPool(2) { r ->
        Thread(r, "roomcraft-high-${highCounter.incrementAndGet()}").apply { isDaemon = true }
    }
    private val normalExecutor = Executors.newFixedThreadPool(2) { r ->
        Thread(r, "roomcraft-normal-${normalCounter.incrementAndGet()}").apply { isDaemon = true }
    }
    private val lowExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "roomcraft-low-${lowCounter.incrementAndGet()}").apply { isDaemon = true }
    }

    private val highDispatcher: CoroutineDispatcher = highExecutor.asCoroutineDispatcher()
    private val normalDispatcher: CoroutineDispatcher = normalExecutor.asCoroutineDispatcher()
    private val lowDispatcher: CoroutineDispatcher = lowExecutor.asCoroutineDispatcher()

    private val _metrics = MutableStateFlow(PoolMetrics())
    val metrics: StateFlow<PoolMetrics> = _metrics.asStateFlow()

    suspend fun <T> run(
        priority: JobPriority,
        label: String,
        block: suspend () -> T,
    ): T {
        val dispatcher = when (priority) {
            JobPriority.HIGH -> highDispatcher
            JobPriority.NORMAL -> normalDispatcher
            JobPriority.LOW -> lowDispatcher
        }
        updateRunning(priority, +1, label)
        return try {
            withContext(dispatcher) { block() }
        } finally {
            updateRunning(priority, -1, label, completedDelta = 1)
            EventStreamHub.emit("Pool · ${priority.label}", label, priority)
        }
    }

    fun recordCacheCoalesce() {
        _metrics.update { it.copy(coalescedCacheHits = it.coalescedCacheHits + 1) }
    }

    private fun updateRunning(
        priority: JobPriority,
        delta: Int,
        label: String,
        completedDelta: Int = 0,
    ) {
        _metrics.update { cur ->
            cur.copy(
                highRunning = (cur.highRunning + if (priority == JobPriority.HIGH) delta else 0).coerceAtLeast(0),
                normalRunning = (cur.normalRunning + if (priority == JobPriority.NORMAL) delta else 0).coerceAtLeast(0),
                lowRunning = (cur.lowRunning + if (priority == JobPriority.LOW) delta else 0).coerceAtLeast(0),
                completedJobs = cur.completedJobs + completedDelta,
                lastJobLabel = label,
                lastJobPriority = priority,
            )
        }
    }

    fun shutdown() {
        highExecutor.shutdown()
        normalExecutor.shutdown()
        lowExecutor.shutdown()
    }
}

/**
 * Single-flight cache that coalesces concurrent reads for the same key into
 * a single upstream call and serves fresh TTL entries immediately.
 */
class SingleFlightCache<K, V>(
    private val ttlMs: Long = 30_000L,
    private val onCoalesced: () -> Unit = {},
) {
    private data class Entry<V>(val value: V, val expiresAtMs: Long)

    private val mutex = Mutex()
    private val entries = mutableMapOf<K, Entry<V>>()
    private val inFlight = mutableMapOf<K, Deferred<V>>()

    suspend fun getOrLoad(key: K, forceRefresh: Boolean = false, loader: suspend () -> V): V = coroutineScope {
        val now = System.currentTimeMillis()
        var existingDeferred: Deferred<V>? = null
        var createdDeferred: Deferred<V>? = null

        mutex.withLock {
            if (!forceRefresh) {
                val cached = entries[key]
                if (cached != null && cached.expiresAtMs > now) {
                    return@coroutineScope cached.value
                }
            }
            val running = inFlight[key]
            if (running != null && running.isActive) {
                existingDeferred = running
                onCoalesced()
            } else {
                val deferred = async {
                    try {
                        val loaded = loader()
                        mutex.withLock {
                            entries[key] = Entry(loaded, System.currentTimeMillis() + ttlMs)
                        }
                        loaded
                    } finally {
                        mutex.withLock { inFlight.remove(key) }
                    }
                }
                inFlight[key] = deferred
                createdDeferred = deferred
            }
        }

        (existingDeferred ?: createdDeferred!!).await()
    }

    suspend fun invalidate(key: K? = null) {
        mutex.withLock {
            if (key == null) entries.clear() else entries.remove(key)
        }
    }
}

object QuotaLimits {
    const val MAX_PROJECTS_PER_USER = 50
    const val MAX_SAVED_IDEAS_PER_USER = 100
    const val MAX_FURNITURE_PER_ROOM = 40
    const val DAILY_WRITE_LIMIT = 150
    const val ARCHIVE_AFTER_DAYS = 90L
}

data class QuotaStatus(
    val usedProjects: Int = 0,
    val maxProjects: Int = QuotaLimits.MAX_PROJECTS_PER_USER,
    val usedIdeas: Int = 0,
    val maxIdeas: Int = QuotaLimits.MAX_SAVED_IDEAS_PER_USER,
    val dailyWritesUsed: Int = 0,
    val dailyWritesLimit: Int = QuotaLimits.DAILY_WRITE_LIMIT,
) {
    val canCreateProject: Boolean get() = usedProjects < maxProjects && dailyWritesUsed < dailyWritesLimit
    val canSaveIdea: Boolean get() = usedIdeas < maxIdeas && dailyWritesUsed < dailyWritesLimit
}

class QuotaTracker(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private fun todayKey(userId: String): String = "writes_${userId}_${dateFmt.format(Date())}"

    fun getDailyWrites(userId: String): Int = prefs.getInt(todayKey(userId), 0)

    fun canWrite(userId: String): Boolean = getDailyWrites(userId) < QuotaLimits.DAILY_WRITE_LIMIT

    fun recordWrite(userId: String): Int {
        val key = todayKey(userId)
        val next = prefs.getInt(key, 0) + 1
        prefs.edit().putInt(key, next).apply()
        return next
    }

    private companion object {
        const val PREFS_NAME = "roomcraft_quota_tracker"
    }
}
