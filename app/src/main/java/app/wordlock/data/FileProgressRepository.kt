package app.wordlock.data

import app.wordlock.domain.Leitner
import app.wordlock.domain.Progress
import app.wordlock.domain.ProgressRepository
import app.wordlock.domain.ProgressSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.io.File
import java.util.TimeZone

@Serializable
private data class ProgressFile(
    val entries: Map<String, Progress> = emptyMap(),
    val streakDays: Int = 0,
    val lastDay: Long = 0,
)

/** Progress kept in memory, persisted atomically as a small JSON file. */
class FileProgressRepository(
    private val file: File,
    private val scope: CoroutineScope,
) : ProgressRepository {

    private val state = MutableStateFlow(ProgressSnapshot())
    override val snapshot: StateFlow<ProgressSnapshot> = state.asStateFlow()

    private val ioMutex = Mutex()
    @Volatile private var loaded = false

    override suspend fun load() {
        if (loaded) return
        val read = withContext(Dispatchers.IO) {
            runCatching {
                if (file.exists()) AppJson.decodeFromString<ProgressFile>(file.readText()) else null
            }.getOrNull()
        }
        if (!loaded && read != null) {
            // Keep anything recorded while loading (unlikely) on top of the disk state.
            state.update { cur -> ProgressSnapshot(read.entries + cur.entries, maxOf(read.streakDays, cur.streakDays), maxOf(read.lastDay, cur.lastDay)) }
        }
        loaded = true
    }

    override fun record(questionId: String, correct: Boolean, now: Long) {
        val today = (now + TimeZone.getDefault().getOffset(now)) / DAY_MS
        val next = state.updateAndGet { s ->
            val streak = when {
                s.lastDay == today -> s.streakDays.coerceAtLeast(1)
                s.lastDay == today - 1 -> s.streakDays + 1
                else -> 1
            }
            ProgressSnapshot(
                entries = s.entries + (questionId to Leitner.answer(s.entries[questionId], correct, now)),
                streakDays = streak,
                lastDay = today,
            )
        }
        scope.launch(Dispatchers.IO) { persist(next) }
    }

    private suspend fun persist(s: ProgressSnapshot) = ioMutex.withLock {
        runCatching {
            val tmp = File(file.parentFile, file.name + ".tmp")
            tmp.writeText(AppJson.encodeToString(ProgressFile.serializer(), ProgressFile(s.entries, s.streakDays, s.lastDay)))
            if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file) }
        }
    }

    private inline fun <T> MutableStateFlow<T>.updateAndGet(f: (T) -> T): T {
        while (true) {
            val prev = value
            val next = f(prev)
            if (compareAndSet(prev, next)) return next
        }
    }

    private companion object {
        const val DAY_MS = 24L * 60 * 60 * 1000
    }
}
