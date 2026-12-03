package app.wordlock.lock

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import app.wordlock.MainActivity
import app.wordlock.WordLockApp

/**
 * Locks the apps the user chose, based on inactivity:
 *
 *  - Every tap / scroll / screen change inside a locked app restarts a countdown ("Stay unlocked for").
 *  - When the countdown runs out the quiz appears, even if the user is just looking at the screen.
 *  - Entering a locked app (or unlocking the phone with one on screen) while the countdown has run out
 *    shows the quiz immediately. Android sends no window event on unlock, so that case is handled
 *    explicitly.
 *  - "Always" (0 min) means: ask every time the app is opened.
 *
 * Only event types are used; screen content is never read.
 */
class AppLockService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private val idleCheck = object : Runnable { override fun run() { onIdleCheck() } }

    private var lastLaunch = 0L

    /** App the user is in (ignores system UI, keyboards and ourselves). */
    private var currentPkg: String? = null
    private var pkgAtScreenOff: String? = null
    private var ignored: Set<String> = emptySet()

    private val settings get() = (application as WordLockApp).container.settings

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    pkgAtScreenOff = currentPkg
                    handler.removeCallbacks(idleCheck)
                }
                Intent.ACTION_USER_PRESENT -> {
                    val pkg = pkgAtScreenOff
                    pkgAtScreenOff = null
                    // Time with the screen off counts as inactivity; being back within the window is not activity.
                    if (pkg != null) evaluate(pkg, touch = false, entered = true, isWindow = true)
                }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        (application as WordLockApp).container.warmUp()

        val imes = (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
            .enabledInputMethodList.map { it.packageName }
        ignored = imes.toSet() + setOf("com.android.systemui", "android", packageName)

        registerReceiver(
            screenReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_USER_PRESENT)
            },
        )

        // The user just switched us on from the setup guide: bring the app back to the front.
        if (SetupFlow.awaitingService) {
            SetupFlow.awaitingService = false
            startActivity(
                Intent(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            )
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val type = event?.eventType ?: return
        val pkg = event.packageName?.toString() ?: return
        if (pkg in ignored) return

        val entered = pkg != currentPkg
        currentPkg = pkg
        evaluate(pkg, touch = true, entered = entered, isWindow = type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED)
    }

    /**
     * @param touch    this is user activity: restart the countdown if still unlocked
     * @param entered  the app just came to the front
     * @param isWindow the trigger was a window change (not a tap/scroll)
     */
    private fun evaluate(pkg: String, touch: Boolean, entered: Boolean, isWindow: Boolean) {
        val s = settings.state.value
        if (!s.lockEnabled || pkg !in s.lockedApps) return
        scheduleIdleCheck()
        if (LockActivity.isShowing) return

        val now = System.currentTimeMillis()
        if (now < settings.graceUntil) {
            if (touch) settings.touchGrace(now)
            return
        }
        // Countdown over. "Always" only asks when the app is entered, never mid-use.
        if (s.quietMinutes <= 0 && !(isWindow && entered)) return
        launchLock(now)
    }

    /** Cheap 5 s heartbeat that only runs while a locked app is on screen with the display on. */
    private fun scheduleIdleCheck() {
        handler.removeCallbacks(idleCheck)
        handler.postDelayed(idleCheck, TICK_MS)
    }

    private fun onIdleCheck() {
        val s = settings.state.value
        val pkg = currentPkg
        if (pkg == null || !s.lockEnabled || pkg !in s.lockedApps) return // nothing to watch: ticker stops
        if (!(getSystemService(Context.POWER_SERVICE) as PowerManager).isInteractive) return

        // Watching a video / listening counts as being active even without taps or scrolls.
        if ((getSystemService(Context.AUDIO_SERVICE) as AudioManager).isMusicActive) {
            settings.touchGrace()
        }

        if (s.quietMinutes > 0 && !LockActivity.isShowing && System.currentTimeMillis() >= settings.graceUntil) {
            launchLock(System.currentTimeMillis())
        }
        scheduleIdleCheck() // keep watching (also covers the quiz being open right now)
    }

    private fun launchLock(now: Long) {
        if (now - lastLaunch < 1_500L) return
        lastLaunch = now
        startActivity(LockActivity.intent(this))
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        handler.removeCallbacks(idleCheck)
        runCatching { unregisterReceiver(screenReceiver) }
        super.onDestroy()
    }

    private companion object {
        const val TICK_MS = 5_000L
    }
}
