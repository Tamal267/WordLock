package app.wordlock.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class Settings(
    val lockEnabled: Boolean = false,
    val questionsPerUnlock: Int = 1,
    /** Minutes Facebook stays unlocked after answering (sliding while you keep using it). */
    val quietMinutes: Int = 5,
    val graceUntil: Long = 0L,
    val haptics: Boolean = true,
    /** Package names of the apps that trigger the quiz. */
    val lockedApps: Set<String> = DEFAULT_LOCKED_APPS,
    /** The setup guide has been shown once (it opens automatically only the first time). */
    val setupSeen: Boolean = false,
)

/** Pre-selected on first run; the user can change the list in the app. */
val DEFAULT_LOCKED_APPS = setOf("com.facebook.katana", "com.facebook.lite")

class AppSettings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(read())
    val state: StateFlow<Settings> = _state.asStateFlow()

    private fun read() = Settings(
        lockEnabled = prefs.getBoolean("lockEnabled", false),
        questionsPerUnlock = prefs.getInt("questionsPerUnlock", 1).coerceIn(1, 5),
        quietMinutes = prefs.getInt("quietMinutes", 5),
        graceUntil = prefs.getLong("graceUntil", 0L),
        haptics = prefs.getBoolean("haptics", true),
        lockedApps = prefs.getStringSet("lockedApps", null)?.toSet() ?: DEFAULT_LOCKED_APPS,
        setupSeen = prefs.getBoolean("setupSeen", false),
    )

    @Synchronized
    fun update(block: (Settings) -> Settings) {
        val s = block(_state.value)
        _state.value = s
        prefs.edit {
            putBoolean("lockEnabled", s.lockEnabled)
            putInt("questionsPerUnlock", s.questionsPerUnlock)
            putInt("quietMinutes", s.quietMinutes)
            putLong("graceUntil", s.graceUntil)
            putBoolean("haptics", s.haptics)
            putStringSet("lockedApps", s.lockedApps)
            putBoolean("setupSeen", s.setupSeen)
        }
    }

    /** Called when the user finishes the quiz. A 3 s shield stops an instant re-lock even for "always". */
    fun startGrace(now: Long = System.currentTimeMillis()) =
        update { it.copy(graceUntil = now + it.quietMinutes * 60_000L + 3_000L) }

    /** Called while Facebook is in use inside the grace window: keeps sliding it forward. */
    fun touchGrace(now: Long = System.currentTimeMillis()) {
        val s = _state.value
        if (s.quietMinutes <= 0) return
        val target = now + s.quietMinutes * 60_000L
        if (target - s.graceUntil > 10_000L) update { it.copy(graceUntil = target) }
    }
}
