package app.wordlock.domain

import kotlinx.coroutines.flow.StateFlow

/**
 * The UI depends ONLY on these interfaces. To move to a server, provide different
 * implementations (see data/ for the remote hooks) - no UI changes needed.
 */
interface QuestionRepository {
    suspend fun questions(): List<Question>

    /** Pull newer questions from the server. Returns true if anything changed. */
    suspend fun sync(): Boolean
}

interface ProgressRepository {
    val snapshot: StateFlow<ProgressSnapshot>
    suspend fun load()
    fun record(questionId: String, correct: Boolean, now: Long = System.currentTimeMillis())
}
