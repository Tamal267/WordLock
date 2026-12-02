package app.wordlock.ui.setup

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wordlock.ui.home.PermState
import app.wordlock.ui.quiz.AuroraBackground
import app.wordlock.ui.quiz.ConfettiBurst
import app.wordlock.ui.quiz.PrimaryButton
import app.wordlock.ui.theme.Palette

private enum class StepId { Overlay, Accessibility }

private data class Step(
    val id: StepId,
    val title: String,
    val subtitle: String,
    val instructions: List<String>,
    val primary: String,
)

private val steps = listOf(
    Step(
        StepId.Overlay,
        "Show the quiz over other apps",
        "So the question can appear on top of the app you open.",
        listOf(
            "Tap “Open settings” below",
            "Switch on “Allow display over other apps” for WordLock",
            "Come back here - we'll detect it automatically",
        ),
        primary = "Open settings",
    ),
    Step(
        StepId.Accessibility,
        "Turn on WordLock",
        "This is how WordLock knows when a locked app opens. It never reads your screen.",
        listOf(
            "Tap “Open settings” below",
            "Find WordLock in the list and tap it",
            "Switch it On and tap Allow - you'll come straight back here",
        ),
        primary = "Open settings",
    ),
)

@Composable
fun SetupScreen(
    perms: PermState,
    onOpenOverlay: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onFinish: () -> Unit,
    onBack: () -> Unit,
) {
    fun done(id: StepId) = when (id) {
        StepId.Overlay -> perms.overlay
        StepId.Accessibility -> perms.accessibility
    }

    val doneCount = steps.count { done(it.id) }
    val current = steps.firstOrNull { !done(it.id) }?.id
    val allDone = current == null

    Box(Modifier.fillMaxSize()) {
        AuroraBackground()
        Column(
            Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(Color(0x1FFFFFFF)).clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Close, "Close", tint = Palette.TextHigh, modifier = Modifier.size(20.dp)) }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("Set up WordLock", color = Palette.TextHigh, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        if (allDone) "All done" else "Step ${doneCount + 1} of ${steps.size}",
                        color = Palette.TextMid, fontSize = 13.sp,
                    )
                }
            }

            ProgressBar(doneCount, steps.size)

            steps.forEachIndexed { index, step ->
                StepCard(
                    number = index + 1,
                    step = step,
                    done = done(step.id),
                    expanded = step.id == current,
                    onPrimary = when (step.id) {
                        StepId.Overlay -> onOpenOverlay
                        StepId.Accessibility -> onOpenAccessibility
                    },
                    extra = if (step.id == StepId.Accessibility) ({ RestrictedHelp(onOpenAppInfo) }) else null,
                    mock = {
                        when (step.id) {
                            StepId.Overlay -> MockToggleRow("Allow display over other apps")
                            StepId.Accessibility -> MockPath()
                        }
                    },
                )
            }

            AnimatedVisibility(allDone, enter = fadeIn(tween(400)) + expandVertically(tween(500))) {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
                        .background(Brush.verticalGradient(listOf(Palette.Green.copy(alpha = 0.2f), Color(0x0AFFFFFF))))
                        .border(1.dp, Palette.Green.copy(alpha = 0.5f), RoundedCornerShape(26.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text("You're all set 🎉", color = Palette.Green, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "Next time you open a locked app, WordLock will ask you a quick vocabulary question first.",
                        color = Palette.TextMid, fontSize = 15.sp, lineHeight = 22.sp,
                    )
                    PrimaryButton("Turn on lock", onFinish)
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        if (allDone) ConfettiBurst(trigger = 1)
    }
}

@Composable
private fun ProgressBar(done: Int, total: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        for (i in 0 until total) {
            val frac by animateFloatAsState(if (i < done) 1f else 0f, tween(500), label = "p")
            Box(Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color(0x26FFFFFF))) {
                Box(
                    Modifier.fillMaxHeight().fillMaxWidth(frac).clip(RoundedCornerShape(3.dp))
                        .background(Brush.horizontalGradient(listOf(Palette.Cyan, Palette.Violet)))
                )
            }
        }
    }
}

@Composable
private fun StepCard(
    number: Int,
    step: Step,
    done: Boolean,
    expanded: Boolean,
    onPrimary: () -> Unit,
    extra: (@Composable () -> Unit)?,
    mock: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    val tone by animateColorAsState(
        when {
            done -> Palette.Green
            expanded -> Palette.Violet
            else -> Color(0x66FFFFFF)
        },
        tween(300), label = "tone",
    )
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (expanded) Brush.linearGradient(listOf(Color(0x30FFFFFF), Color(0x0FFFFFFF))) else Brush.linearGradient(listOf(Color(0x14FFFFFF), Color(0x0AFFFFFF))))
            .border(if (expanded) 1.5.dp else 1.dp, if (expanded) Palette.Violet.copy(alpha = 0.8f) else Palette.GlassBorder, shape)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(34.dp).clip(CircleShape).background(tone.copy(alpha = if (done) 1f else 0.25f)), contentAlignment = Alignment.Center) {
                if (done) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(20.dp))
                else Text("$number", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            Spacer(Modifier.width(14.dp))
            Text(
                step.title,
                color = if (done || expanded) Palette.TextHigh else Palette.TextMid,
                fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f),
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(420)) + fadeIn(tween(420)),
            exit = shrinkVertically(tween(300)) + fadeOut(tween(200)),
        ) {
            Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(step.subtitle, color = Palette.TextMid, fontSize = 14.sp, lineHeight = 20.sp)
                mock()
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    step.instructions.forEachIndexed { i, text ->
                        Row(verticalAlignment = Alignment.Top) {
                            Box(Modifier.size(22.dp).clip(CircleShape).background(Palette.Cyan.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                                Text("${i + 1}", color = Palette.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(text, color = Palette.TextHigh, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.weight(1f))
                        }
                    }
                }
                PrimaryButton(step.primary, onPrimary)
                extra?.invoke()
            }
        }
    }
}

/** Only needed if Android shows a "Restricted setting" pop-up when switching the service on. */
@Composable
private fun RestrictedHelp(onOpenAppInfo: () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
            Text(
                if (open) "Hide help" else "Seeing a “Restricted setting” pop-up?",
                color = Palette.Cyan, fontSize = 14.sp, fontWeight = FontWeight.Bold,
            )
        }
        AnimatedVisibility(open, enter = expandVertically(tween(350)) + fadeIn(tween(350)), exit = shrinkVertically(tween(250)) + fadeOut(tween(200))) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0x14FFFFFF)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    "Android blocks this switch for apps installed outside the Play Store. Unblock it once:",
                    color = Palette.TextMid, fontSize = 14.sp, lineHeight = 20.sp,
                )
                MockMenu()
                listOf(
                    "Tap “Open App info” below",
                    "Tap the ⋮ menu in the top-right corner (it appears after the pop-up)",
                    "Tap “Allow restricted settings” and confirm with your PIN or fingerprint",
                    "Go back, tap “Open settings” above and switch WordLock On",
                ).forEachIndexed { i, text ->
                    Row(verticalAlignment = Alignment.Top) {
                        Box(Modifier.size(22.dp).clip(CircleShape).background(Palette.Amber.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                            Text("${i + 1}", color = Palette.Amber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(text, color = Palette.TextHigh, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.weight(1f))
                    }
                }
                Box(
                    Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(16.dp))
                        .border(1.5.dp, Palette.Amber.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenAppInfo),
                    contentAlignment = Alignment.Center,
                ) { Text("Open App info", color = Palette.Amber, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

// ---- Little mock-ups of what the user will see in Settings, so they know what to look for. ----

@Composable
private fun MockFrame(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFF1C1C1E)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

@Composable
private fun MockToggleRow(label: String) {
    MockFrame {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
            MockSwitch()
        }
    }
}

@Composable
private fun MockSwitch() {
    Box(Modifier.width(42.dp).height(24.dp).clip(RoundedCornerShape(12.dp)).background(Palette.Green), contentAlignment = Alignment.CenterEnd) {
        Box(Modifier.padding(end = 3.dp).size(18.dp).clip(CircleShape).background(Color.White))
    }
}

@Composable
private fun MockMenu() {
    MockFrame {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("App info", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("⋮", color = Palette.Amber, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                .background(Palette.Amber.copy(alpha = 0.18f))
                .border(1.dp, Palette.Amber.copy(alpha = 0.7f), RoundedCornerShape(10.dp)).padding(10.dp),
        ) { Text("Allow restricted settings", color = Palette.Amber, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun MockPath() {
    MockFrame {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            PathChip("Installed apps")
            Text("›", color = Palette.TextLow, fontSize = 18.sp)
            PathChip("WordLock")
            Text("›", color = Palette.TextLow, fontSize = 18.sp)
            MockSwitch()
        }
    }
}

@Composable
private fun PathChip(text: String) {
    Box(Modifier.clip(RoundedCornerShape(10.dp)).background(Color(0x26FFFFFF)).padding(horizontal = 10.dp, vertical = 6.dp)) {
        Text(text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}
