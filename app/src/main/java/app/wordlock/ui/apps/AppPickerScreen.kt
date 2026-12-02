package app.wordlock.ui.apps

import android.app.Application
import android.content.Intent
import android.util.LruCache
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.wordlock.ui.quiz.AuroraBackground
import app.wordlock.ui.theme.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AppItem(val pkg: String, val label: String)

/** Lists launchable apps once, off the main thread. */
class AppsViewModel(app: Application) : AndroidViewModel(app) {
    private val _apps = MutableStateFlow<List<AppItem>?>(null)
    val apps: StateFlow<List<AppItem>?> = _apps

    init {
        viewModelScope.launch(Dispatchers.Default) {
            val pm = app.packageManager
            val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            _apps.value = pm.queryIntentActivities(launcher, 0)
                .map { AppItem(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
                .filter { it.pkg != app.packageName }
                .distinctBy { it.pkg }
                .sortedBy { it.label.lowercase() }
        }
    }
}

private object IconCache {
    private val cache = LruCache<String, ImageBitmap>(80)
    fun get(pkg: String): ImageBitmap? = cache.get(pkg)
    fun put(pkg: String, bmp: ImageBitmap) { cache.put(pkg, bmp) }
}

/** App icon loaded off the main thread and cached. */
@Composable
fun AppIcon(pkg: String, size: Dp, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val bmp by produceState(IconCache.get(pkg), pkg) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                runCatching { ctx.packageManager.getApplicationIcon(pkg).toBitmap(120, 120).asImageBitmap() }.getOrNull()
            }?.also { IconCache.put(pkg, it) }
        }
    }
    Box(modifier.size(size).clip(RoundedCornerShape(size / 4)).background(Color(0x1FFFFFFF))) {
        bmp?.let { Image(it, contentDescription = null, modifier = Modifier.fillMaxSize()) }
    }
}

@Composable
fun AppPickerScreen(
    vm: AppsViewModel,
    locked: Set<String>,
    onToggle: (String, Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val apps by vm.apps.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    // Selected apps float to the top when the screen opens; rows don't jump while toggling.
    val initiallyLocked = remember { locked }

    val shown = remember(apps, query) {
        val all = apps.orEmpty()
        val filtered = if (query.isBlank()) all else all.filter { it.label.contains(query.trim(), ignoreCase = true) }
        filtered.sortedWith(compareBy({ it.pkg !in initiallyLocked }, { it.label.lowercase() }))
    }

    Box(Modifier.fillMaxSize()) {
        AuroraBackground()
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(Color(0x1FFFFFFF)).clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Close, "Close", tint = Palette.TextHigh, modifier = Modifier.size(20.dp)) }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Apps to lock", color = Palette.TextHigh, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        if (locked.isEmpty()) "None selected" else "${locked.size} selected",
                        color = Palette.TextMid, fontSize = 13.sp,
                    )
                }
            }

            SearchField(query, { query = it })
            Spacer(Modifier.height(10.dp))

            if (apps == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Loading apps…", color = Palette.TextMid, fontSize = 15.sp)
                }
            } else if (shown.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No app found", color = Palette.TextMid, fontSize = 15.sp)
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize().padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(shown, key = { it.pkg }) { item ->
                        val on = item.pkg in locked
                        AppRow(item, on) { onToggle(item.pkg, !on) }
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(shape).background(Color(0x14FFFFFF))
            .border(1.dp, Palette.GlassBorder, shape).padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        if (value.isEmpty()) Text("Search apps", color = Palette.TextLow, fontSize = 16.sp)
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = TextStyle(color = Palette.TextHigh, fontSize = 16.sp),
            cursorBrush = SolidColor(Palette.Cyan),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun AppRow(item: AppItem, on: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (on) Brush.horizontalGradient(listOf(Palette.Violet.copy(alpha = 0.25f), Color(0x0FFFFFFF))) else Brush.horizontalGradient(listOf(Color(0x12FFFFFF), Color(0x0AFFFFFF))))
            .border(1.dp, if (on) Palette.Violet.copy(alpha = 0.6f) else Palette.GlassBorder, shape)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(item.pkg, 42.dp)
        Spacer(Modifier.width(14.dp))
        Text(item.label, color = Palette.TextHigh, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1, modifier = Modifier.weight(1f))
        Switch(
            checked = on,
            onCheckedChange = { onClick() },
            colors = SwitchDefaults.colors(
                checkedTrackColor = Palette.Green, checkedThumbColor = Color.White,
                uncheckedTrackColor = Color(0x33FFFFFF), uncheckedThumbColor = Color(0xFFCBD5E1),
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}
