package app.wordlock.ui.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.wordlock.AppContainer
import app.wordlock.domain.Question
import app.wordlock.domain.QuestionPicker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class QuizViewModel(
    private val container: AppContainer,
    private val total: Int,
) : ViewModel() {

    data class UiState(
        val loading: Boolean = true,
        val question: Question? = null,
        val selected: Int? = null,
        val index: Int = 0,
        val total: Int = 1,
        /** Consecutive correct answers in this session. */
        val combo: Int = 0,
        /** Days in a row the user has practised. */
        val dayStreak: Int = 0,
        /** Incremented on every correct answer: triggers the confetti burst. */
        val celebrate: Int = 0,
        val finished: Boolean = false,
    )

    private val _ui = MutableStateFlow(UiState(total = total))
    val ui: StateFlow<UiState> = _ui.asStateFlow()

    private val picker = QuestionPicker()
    private var all: List<Question> = emptyList()
    private val recentWords = ArrayDeque<String>()

    init {
        viewModelScope.launch {
            all = container.questions.questions()
            container.progress.load()
            _ui.update { it.copy(dayStreak = container.progress.snapshot.value.streakDays) }
            showNext(0)
        }
    }

    private fun showNext(index: Int) {
        val q = picker.pick(
            all = all,
            progress = container.progress.snapshot.value.entries,
            now = System.currentTimeMillis(),
            recentWords = recentWords.toSet(),
        )
        if (q == null) {
            _ui.update { it.copy(loading = false, finished = true) }
            return
        }
        recentWords.addLast(q.word)
        if (recentWords.size > 6) recentWords.removeFirst()
        _ui.update { it.copy(loading = false, question = q, selected = null, index = index) }
    }

    fun select(option: Int) {
        val s = _ui.value
        val q = s.question ?: return
        if (s.selected != null) return
        val correct = option == q.answerIndex
        container.progress.record(q.id, correct)
        _ui.update {
            it.copy(
                selected = option,
                combo = if (correct) it.combo + 1 else 0,
                celebrate = if (correct) it.celebrate + 1 else it.celebrate,
                dayStreak = container.progress.snapshot.value.streakDays,
            )
        }
    }

    fun next() {
        val s = _ui.value
        if (s.selected == null) return
        if (s.index + 1 >= total) _ui.update { it.copy(finished = true) } else showNext(s.index + 1)
    }

    companion object {
        fun factory(container: AppContainer, total: Int): ViewModelProvider.Factory = viewModelFactory {
            initializer { QuizViewModel(container, total) }
        }
    }
}
