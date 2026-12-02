package app.wordlock.ui.quiz

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wordlock.domain.Question
import app.wordlock.ui.theme.Palette
import kotlinx.coroutines.delay

enum class OptionState { Idle, Correct, Wrong, Reveal, Dim }

@Composable
fun OptionCard(
    index: Int,
    text: String,
    state: OptionState,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)

    // Staggered entrance.
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(90L * index + 140); shown = true }
    val enter by animateFloatAsState(if (shown) 1f else 0f, tween(480, easing = FastOutSlowInEasing), label = "enter")

    // Press feedback.
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        if (pressed && enabled) 0.965f else 1f,
        spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "press",
    )

    val container by animateColorAsState(
        when (state) {
            OptionState.Idle -> Palette.Glass
            OptionState.Correct, OptionState.Reveal -> Palette.Green.copy(alpha = 0.20f)
            OptionState.Wrong -> Palette.Red.copy(alpha = 0.20f)
            OptionState.Dim -> Color(0x08FFFFFF)
        },
        tween(300), label = "container",
    )
    val border by animateColorAsState(
        when (state) {
            OptionState.Idle -> Palette.GlassBorder
            OptionState.Correct, OptionState.Reveal -> Palette.Green
            OptionState.Wrong -> Palette.Red
            OptionState.Dim -> Color(0x10FFFFFF)
        },
        tween(300), label = "border",
    )
    val badge by animateColorAsState(
        when (state) {
            OptionState.Idle, OptionState.Dim -> Color(0x1FFFFFFF)
            OptionState.Correct, OptionState.Reveal -> Palette.Green
            OptionState.Wrong -> Palette.Red
        },
        tween(300), label = "badge",
    )

    // Shake on wrong, pop on correct.
    val shake = remember { Animatable(0f) }
    val pop = remember { Animatable(1f) }
    LaunchedEffect(state) {
        when (state) {
            OptionState.Wrong -> for (d in floatArrayOf(-14f, 12f, -9f, 6f, -3f, 0f)) shake.animateTo(d, tween(55))
            OptionState.Correct -> {
                pop.animateTo(1.045f, tween(130))
                pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessLow))
            }
            OptionState.Reveal -> {
                delay(220)
                pop.animateTo(1.03f, tween(130))
                pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow))
            }
            else -> Unit
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = enter * (if (state == OptionState.Dim) 0.5f else 1f)
                translationY = (1f - enter) * 48.dp.toPx()
                translationX = shake.value.dp.toPx()
                val s = pressScale * pop.value
                scaleX = s
                scaleY = s
            }
            .clip(shape)
            .background(container)
            .border(1.5.dp, border, shape)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(badge), contentAlignment = Alignment.Center) {
            Text("ABCD"[index].toString(), color = Palette.TextHigh, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        Spacer(Modifier.width(14.dp))
        Text(
            text,
            modifier = Modifier.weight(1f),
            color = Palette.TextHigh,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Medium,
        )
        AnimatedVisibility(
            visible = state == OptionState.Correct || state == OptionState.Wrong || state == OptionState.Reveal,
            enter = scaleIn(spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)) + fadeIn(),
        ) {
            Icon(
                imageVector = if (state == OptionState.Wrong) Icons.Rounded.Close else Icons.Rounded.Check,
                contentDescription = null,
                tint = if (state == OptionState.Wrong) Palette.Red else Palette.Green,
                modifier = Modifier.padding(start = 10.dp).size(26.dp),
            )
        }
    }
}

@Composable
fun QuestionCard(q: Question) {
    val shape = RoundedCornerShape(26.dp)
    val text = remember(q.id) { highlightBlank(q.question) }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0x2EFFFFFF), Color(0x0AFFFFFF))))
            .border(1.dp, Brush.linearGradient(listOf(Color(0x66FFFFFF), Color(0x10FFFFFF))), shape)
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Chip(typeLabel(q.type), Palette.Cyan)
            Spacer(Modifier.weight(1f))
            DifficultyDots(q.difficulty)
        }
        Spacer(Modifier.height(16.dp))
        Text(text, color = Palette.TextHigh, fontSize = 22.sp, lineHeight = 31.sp, fontWeight = FontWeight.SemiBold)
    }
}

private fun typeLabel(type: String) = when (type) {
    "meaning" -> "MEANING"
    "fill_blank" -> "FILL IN THE BLANK"
    "synonym" -> "SYNONYM"
    "antonym" -> "ANTONYM"
    "context" -> "IN CONTEXT"
    "collocation" -> "WORD PAIR"
    "tone" -> "TONE"
    else -> type.uppercase()
}

private val blankRegex = Regex("_{3,}")

private fun highlightBlank(s: String): AnnotatedString = buildAnnotatedString {
    var last = 0
    for (m in blankRegex.findAll(s)) {
        append(s.substring(last, m.range.first))
        withStyle(SpanStyle(color = Palette.Cyan, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline)) {
            append("    ")
        }
        last = m.range.last + 1
    }
    append(s.substring(last))
}

@Composable
fun Chip(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 5.dp),
    ) {
        Text(text, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}

@Composable
private fun DifficultyDots(level: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        for (i in 1..3) {
            Box(
                Modifier.size(8.dp).clip(CircleShape)
                    .background(if (i <= level) Palette.Amber else Color(0x26FFFFFF))
            )
        }
    }
}

@Composable
fun ExplanationCard(q: Question, selected: Int, combo: Int) {
    val correct = selected == q.answerIndex
    val tone = if (correct) Palette.Green else Palette.Red
    val shape = RoundedCornerShape(24.dp)
    val e = q.explanation

    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(tone.copy(alpha = 0.17f), Color(0x0AFFFFFF))))
            .border(1.dp, tone.copy(alpha = 0.5f), shape)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (correct) "Correct!" else "Not quite",
                color = tone, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold,
            )
            Spacer(Modifier.weight(1f))
            if (correct && combo >= 2) Chip("COMBO ×$combo", Palette.Amber)
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Chip(q.word.uppercase(), Palette.Violet)
            Spacer(Modifier.width(12.dp))
            if (e.meaningBn.isNotBlank()) {
                Text(e.meaningBn, color = Palette.TextHigh, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            }
        }

        if (e.whyCorrect.isNotBlank()) {
            Text(e.whyCorrect, color = Palette.TextMid, fontSize = 15.sp, lineHeight = 22.sp)
        }

        if (!correct) {
            q.whyWrongFor(selected)?.let { reason ->
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Palette.Red.copy(alpha = 0.10f)).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("Your pick: ${q.options[selected]}", color = Palette.Red, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(reason, color = Palette.TextMid, fontSize = 14.sp, lineHeight = 20.sp)
                }
            }
        }

        if (e.example.isNotBlank()) {
            Row(Modifier.height(IntrinsicSize.Min)) {
                Box(Modifier.width(3.dp).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(Palette.Cyan))
                Spacer(Modifier.width(12.dp))
                Text(
                    "“${e.example}”",
                    color = Palette.TextHigh.copy(alpha = 0.9f),
                    fontSize = 15.sp, lineHeight = 22.sp, fontStyle = FontStyle.Italic,
                )
            }
        }
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.96f else 1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium), label = "btn",
    )
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier
            .fillMaxWidth()
            .height(58.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(14.dp, shape, ambientColor = Palette.Violet, spotColor = Palette.Violet)
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(Palette.Cyan, Palette.Violet)))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}

/** Animated number/label swap used by the streak chip. */
@Composable
fun StreakChip(days: Int) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Palette.Amber.copy(alpha = 0.14f))
            .border(1.dp, Palette.Amber.copy(alpha = 0.4f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("🔥", fontSize = 14.sp)
        Spacer(Modifier.width(5.dp))
        AnimatedContent(
            targetState = days,
            transitionSpec = {
                (slideInVertically(tween(300)) { it } + fadeIn(tween(300))) togetherWith
                    (slideOutVertically(tween(300)) { -it } + fadeOut(tween(200)))
            },
            label = "streak",
        ) { d ->
            Text("$d", color = Palette.Amber, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}
