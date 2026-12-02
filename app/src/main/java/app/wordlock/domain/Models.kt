package app.wordlock.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Explanation(
    @SerialName("meaning_bn") val meaningBn: String = "",
    val example: String = "",
    @SerialName("why_correct") val whyCorrect: String = "",
    /** One line per WRONG option, in display order, skipping the correct one. */
    @SerialName("why_wrong") val whyWrong: List<String> = emptyList(),
)

@Serializable
data class Question(
    val id: String,
    val word: String,
    val type: String = "meaning",
    val difficulty: Int = 2,
    val question: String,
    val options: List<String>,
    val answerIndex: Int,
    val explanation: Explanation = Explanation(),
    val note: String? = null,
    /** Bumped by the server when a question is corrected; higher version wins on merge. */
    val version: Int = 1,
) {
    fun whyWrongFor(optionIndex: Int): String? {
        if (optionIndex == answerIndex) return null
        val i = if (optionIndex > answerIndex) optionIndex - 1 else optionIndex
        return explanation.whyWrong.getOrNull(i)
    }
}

/** Wire format shared by the bundled asset and the (future) server response. */
@Serializable
data class QuestionBundle(
    val version: Int = 1,
    val questions: List<Question> = emptyList(),
)

/** Spaced-repetition state for one question (Leitner box). */
@Serializable
data class Progress(
    val box: Int = 0,
    val dueAt: Long = 0,
    val seen: Int = 0,
    val correct: Int = 0,
    val lastAt: Long = 0,
)

data class ProgressSnapshot(
    val entries: Map<String, Progress> = emptyMap(),
    val streakDays: Int = 0,
    val lastDay: Long = 0,
)
