package app.wordlock.ui.quiz

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.wordlock.domain.Question
import app.wordlock.ui.theme.Palette
import kotlinx.coroutines.delay

/** Binds the ViewModel to the stateless [QuizScreen]. Used by both the lock and practice mode. */
@Composable
fun QuizRoute(
    vm: QuizViewModel,
    finishLabel: String,
    haptics: Boolean,
    onFinished: () -> Unit,
    onClose: (() -> Unit)?,
) {
    val state by vm.ui.collectAsStateWithLifecycle()
    LaunchedEffect(state.finished) { if (state.finished) onFinished() }
    QuizScreen(state, finishLabel, haptics, vm::select, vm::next, onClose)
}

@Composable
fun QuizScreen(
    state: QuizViewModel.UiState,
    finishLabel: String,
    haptics: Boolean,
    onSelect: (Int) -> Unit,
    onNext: () -> Unit,
    onClose: (() -> Unit)?,
) {
    val haptic = LocalHapticFeedback.current
    val last = state.index + 1 >= state.total

    Box(Modifier.fillMaxSize()) {
        AuroraBackground()

        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            TopBar(state, onClose)

            Box(Modifier.weight(1f).fillMaxWidth()) {
                val q = state.question
                if (q == null) {
                    LoadingSkeleton()
                } else {
                    AnimatedContent(
                        targetState = q,
                        transitionSpec = {
                            (fadeIn(tween(320, delayMillis = 90)) + slideInHorizontally(tween(380)) { it / 5 }) togetherWith
                                (fadeOut(tween(160)) + slideOutHorizontally(tween(260)) { -it / 6 })
                        },
                        label = "question",
                    ) { question ->
                        QuestionPage(
                            q = question,
                            selected = if (question == state.question) state.selected else null,
                            combo = state.combo,
                            onPick = { i ->
                                if (haptics) {
                                    haptic.performHapticFeedback(
                                        if (i == question.answerIndex) HapticFeedbackType.TextHandleMove
                                        else HapticFeedbackType.LongPress
                                    )
                                }
                                onSelect(i)
                            },
                        )
                    }
                }
            }

            BottomBar(
                answered = state.selected != null,
                label = if (last) finishLabel else "Next question  →",
                onNext = onNext,
            )
        }

        ConfettiBurst(trigger = state.celebrate)
    }
}

/** Fixed-height bottom bar so the layout never jumps between "choose" and "next". */
@Composable
private fun BottomBar(answered: Boolean, label: String, onNext: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(86.dp).padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
        AnimatedVisibility(visible = !answered, enter = fadeIn(), exit = fadeOut(tween(120))) {
            Text("Choose the best answer", color = Palette.TextLow, fontSize = 14.sp)
        }
        AnimatedVisibility(
            visible = answered,
            enter = slideInVertically(tween(420, delayMillis = 160)) { it } + fadeIn(tween(320, delayMillis = 160)),
            exit = fadeOut(tween(100)),
        ) {
            PrimaryButton(text = label, onClick = onNext)
        }
    }
}

@Composable
private fun QuestionPage(
    q: Question,
    selected: Int?,
    combo: Int,
    onPick: (Int) -> Unit,
) {
    val scroll = rememberScrollState()
    LaunchedEffect(selected) {
        if (selected != null) {
            delay(720) // wait for the explanation to expand, then bring it into view
            scroll.animateScrollTo(scroll.maxValue, tween(600))
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        QuestionCard(q)
        Spacer(Modifier.height(2.dp))
        q.options.forEachIndexed { i, text ->
            val st = when {
                selected == null -> OptionState.Idle
                i == selected && i == q.answerIndex -> OptionState.Correct
                i == selected -> OptionState.Wrong
                i == q.answerIndex -> OptionState.Reveal
                else -> OptionState.Dim
            }
            OptionCard(index = i, text = text, state = st, enabled = selected == null, onClick = { onPick(i) })
        }
        if (selected != null) {
            var visible by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { visible = true }
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(380, delayMillis = 220)) + expandVertically(tween(480, delayMillis = 180)),
            ) {
                ExplanationCard(q, selected, combo)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun TopBar(state: QuizViewModel.UiState, onClose: (() -> Unit)?) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onClose != null) {
            Box(
                Modifier.size(36.dp).clip(CircleShape).background(Color(0x1FFFFFFF)).clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Palette.TextHigh, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(14.dp))
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (i in 0 until state.total) {
                val target = when {
                    i < state.index -> 1f
                    i == state.index -> if (state.selected != null) 1f else 0.12f
                    else -> 0f
                }
                val frac by animateFloatAsState(target, tween(500), label = "seg")
                Box(Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color(0x26FFFFFF))) {
                    Box(
                        Modifier.fillMaxHeight().fillMaxWidth(frac).clip(RoundedCornerShape(3.dp))
                            .background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Palette.Cyan, Palette.Violet)))
                    )
                }
            }
        }
        Spacer(Modifier.width(14.dp))
        StreakChip(state.dayStreak)
    }
}

@Composable
private fun LoadingSkeleton() {
    val t = rememberInfiniteTransition(label = "skeleton")
    val a by t.animateFloat(0.25f, 0.6f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "alpha")
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth().height(130.dp).graphicsLayer { alpha = a }.clip(RoundedCornerShape(26.dp)).background(Color(0x22FFFFFF)))
        repeat(4) {
            Box(Modifier.fillMaxWidth().height(62.dp).graphicsLayer { alpha = a }.clip(RoundedCornerShape(20.dp)).background(Color(0x1AFFFFFF)))
        }
    }
}
