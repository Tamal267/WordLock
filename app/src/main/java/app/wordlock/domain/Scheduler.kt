package app.wordlock.domain

import kotlin.random.Random

/** Leitner-style spaced repetition. A wrong answer drops the card back to box 0 (due in minutes). */
object Leitner {
    private const val MIN = 60_000L
    private const val DAY = 24 * 60 * MIN
    private val intervals = longArrayOf(10 * MIN, 1 * DAY, 3 * DAY, 7 * DAY, 14 * DAY, 30 * DAY)
    const val MASTERED_BOX = 4

    fun answer(old: Progress?, correct: Boolean, now: Long): Progress {
        val p = old ?: Progress()
        val box = if (correct) minOf(p.box + 1, intervals.size - 1) else 0
        return Progress(
            box = box,
            dueAt = now + intervals[box],
            seen = p.seen + 1,
            correct = p.correct + if (correct) 1 else 0,
            lastAt = now,
        )
    }
}

/**
 * Chooses the next question: overdue/weak cards first (lowest box), mixed with unseen ones,
 * never repeating a recently shown word.
 */
class QuestionPicker(private val random: Random = Random.Default) {

    fun pick(
        all: List<Question>,
        progress: Map<String, Progress>,
        now: Long,
        recentWords: Set<String>,
    ): Question? {
        if (all.isEmpty()) return null
        val pool = all.filter { it.word !in recentWords }.ifEmpty { all }

        val due = ArrayList<Question>()
        val fresh = ArrayList<Question>()
        var soonest: Question? = null
        var soonestAt = Long.MAX_VALUE
        for (q in pool) {
            val p = progress[q.id]
            when {
                p == null || p.seen == 0 -> fresh += q
                p.dueAt <= now -> due += q
                p.dueAt < soonestAt -> { soonestAt = p.dueAt; soonest = q }
            }
        }

        val useDue = due.isNotEmpty() && (fresh.isEmpty() || random.nextFloat() < 0.65f)
        return when {
            useDue -> {
                val minBox = due.minOf { progress.getValue(it.id).box }
                due.filter { progress.getValue(it.id).box == minBox }.random(random)
            }
            fresh.isNotEmpty() -> fresh.random(random)
            else -> soonest ?: pool.random(random)
        }
    }
}
