package app.wordlock.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wordlock.data.Settings
import app.wordlock.ui.apps.AppIcon
import app.wordlock.ui.quiz.AuroraBackground
import app.wordlock.ui.quiz.Chip
import app.wordlock.ui.quiz.PrimaryButton
import app.wordlock.ui.theme.Palette

data class Stats(
    val total: Int = 0,
    val fresh: Int = 0,
    val learning: Int = 0,
    val mastered: Int = 0,
    val accuracy: Int = 0,
    val streakDays: Int = 0,
)

data class PermState(val accessibility: Boolean, val overlay: Boolean) {
    val ready get() = accessibility && overlay
}

@Composable
fun HomeScreen(
    stats: Stats,
    settings: Settings,
    perms: PermState,
    onToggleLock: (Boolean) -> Unit,
    onQuestionsChange: (Int) -> Unit,
    onQuietChange: (Int) -> Unit,
    onOpenSetup: () -> Unit,
    onOpenApps: () -> Unit,
    onPractice: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        AuroraBackground()
        Column(
            Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Header()
            HeroCard(stats)
            LockCard(settings, perms, onToggleLock, onOpenSetup)
            LockedAppsCard(settings.lockedApps, onOpenApps)
            SettingsCard(settings, onQuestionsChange, onQuietChange)
            PrimaryButton("Practice now  →", onPractice)
            Text(
                "Words you miss come back sooner. Words you know come back later.",
                color = Palette.TextLow, fontSize = 12.sp, lineHeight = 17.sp,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun GlassCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0x24FFFFFF), Color(0x0AFFFFFF))))
            .border(1.dp, Palette.GlassBorder, shape)
            .padding(18.dp),
    ) { content() }
}

@Composable
private fun Header() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(46.dp).clip(RoundedCornerShape(15.dp))
                .background(Brush.linearGradient(listOf(Palette.Violet, Palette.Cyan))),
            contentAlignment = Alignment.Center,
        ) { Text("🔒", fontSize = 22.sp) }
        Spacer(Modifier.width(14.dp))
        Column {
            Text("WordLock", color = Palette.TextHigh, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            Text("One word before every scroll", color = Palette.TextMid, fontSize = 13.sp)
        }
    }
}

@Composable
private fun HeroCard(stats: Stats) {
    val target = if (stats.total == 0) 0f else stats.mastered.toFloat() / stats.total
    val progress by animateFloatAsState(target, tween(900), label = "ring")
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(112.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val sw = 13.dp.toPx()
                    val inset = sw / 2
                    val arc = Size(size.width - sw, size.height - sw)
                    drawArc(Color(0x26FFFFFF), 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(sw))
                    drawArc(
                        Brush.sweepGradient(listOf(Palette.Cyan, Palette.Violet, Palette.Pink, Palette.Cyan)),
                        -90f, 360f * progress, false, Offset(inset, inset), arc,
                        style = Stroke(sw, cap = StrokeCap.Round),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${(progress * 100).toInt()}%", color = Palette.TextHigh, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                    Text("mastered", color = Palette.TextMid, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.width(20.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                StatRow("New", stats.fresh, Palette.Cyan)
                StatRow("Learning", stats.learning, Palette.Amber)
                StatRow("Mastered", stats.mastered, Palette.Green)
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Chip("🔥 ${stats.streakDays} DAY STREAK", Palette.Amber)
            Chip("${stats.accuracy}% ACCURACY", Palette.Green)
        }
    }
}

@Composable
private fun StatRow(label: String, value: Int, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(10.dp))
        Text(label, color = Palette.TextMid, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text("$value", color = Palette.TextHigh, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun LockedAppsCard(locked: Set<String>, onOpenApps: () -> Unit) {
    GlassCard(Modifier.clickable(onClick = onOpenApps)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Locked apps", color = Palette.TextHigh, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    when (locked.size) {
                        0 -> "None yet - tap to choose"
                        1 -> "1 app"
                        else -> "${locked.size} apps"
                    },
                    color = if (locked.isEmpty()) Palette.Amber else Palette.TextMid, fontSize = 13.sp,
                )
            }
            Text("Choose  ›", color = Palette.Cyan, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
        if (locked.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                locked.sorted().take(6).forEach { AppIcon(it, 40.dp) }
                if (locked.size > 6) Text("+${locked.size - 6}", color = Palette.TextMid, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun LockCard(
    settings: Settings,
    perms: PermState,
    onToggle: (Boolean) -> Unit,
    onOpenSetup: () -> Unit,
) {
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("App lock", color = Palette.TextHigh, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    when {
                        !perms.ready && settings.lockEnabled -> "NOT PROTECTING YOU - Android turned the accessibility service off"
                        !perms.ready -> "Setup needed before it can work"
                        settings.lockEnabled -> "Active - a question appears when a locked app opens"
                        else -> "Off"
                    },
                    color = if (perms.ready) Palette.TextMid else if (settings.lockEnabled) Palette.Red else Palette.Amber, fontSize = 13.sp, lineHeight = 18.sp,
                )
            }
            if (perms.ready) {
                Switch(
                    checked = settings.lockEnabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = Palette.Green, checkedThumbColor = Color.White,
                        uncheckedTrackColor = Color(0x33FFFFFF), uncheckedThumbColor = Color(0xFFCBD5E1),
                        uncheckedBorderColor = Color.Transparent,
                    ),
                )
            }
        }
        if (!perms.ready) {
            Spacer(Modifier.height(14.dp))
            PrimaryButton(if (settings.lockEnabled) "Turn it back on  →" else "Finish setup  →", onOpenSetup)
        }
    }
}

private val quietOptions = listOf(0 to "Always", 1 to "1 min", 5 to "5 min", 15 to "15 min", 30 to "30 min")

@Composable
private fun SettingsCard(settings: Settings, onQuestions: (Int) -> Unit, onQuiet: (Int) -> Unit) {
    GlassCard {
        Text("Settings", color = Palette.TextHigh, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(14.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Questions per unlock", color = Palette.TextHigh, fontSize = 15.sp)
                Text("How many to answer before the app opens", color = Palette.TextLow, fontSize = 12.sp)
            }
            Stepper(settings.questionsPerUnlock, 1, 5, onQuestions)
        }

        Spacer(Modifier.height(18.dp))
        Text("Stay unlocked for", color = Palette.TextHigh, fontSize = 15.sp)
        Text("Resets while you keep using the app", color = Palette.TextLow, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            quietOptions.forEach { (minutes, label) ->
                val selected = settings.quietMinutes == minutes
                val bg by animateColorAsState(if (selected) Palette.Violet else Color(0x1AFFFFFF), tween(250), label = "chip")
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(bg)
                        .clickable { onQuiet(minutes) }.padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label, color = if (selected) Color.White else Palette.TextMid, fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun Stepper(value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        StepperButton("−", value > min) { onChange(value - 1) }
        Text(
            "$value", color = Palette.TextHigh, fontSize = 18.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.width(34.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        StepperButton("+", value < max) { onChange(value + 1) }
    }
}

@Composable
private fun StepperButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(36.dp).clip(CircleShape).background(Color(if (enabled) 0x26FFFFFF else 0x0DFFFFFF))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = if (enabled) Palette.TextHigh else Palette.TextLow, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
}
