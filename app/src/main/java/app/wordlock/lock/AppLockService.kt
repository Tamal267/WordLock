package app.wordlock.lock

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import app.wordlock.WordLockApp
import android.content.Intent
import app.wordlock.MainActivity

/**
 * Listens only for window-change events (never reads screen content) and does a couple of cheap
 * set lookups per event. Which apps are locked is user-configurable (Settings.lockedApps).
 */
class AppLockService : AccessibilityService() {

    private var lastLaunch = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        (application as WordLockApp).container.warmUp()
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
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return

        val settings = (application as WordLockApp).container.settings
        val s = settings.state.value
        if (!s.lockEnabled || pkg !in s.lockedApps || LockActivity.isShowing) return

        val now = System.currentTimeMillis()
        if (now < s.graceUntil) {
            settings.touchGrace(now)
            return
        }
        if (now - lastLaunch < 1_500L) return
        lastLaunch = now
        startActivity(LockActivity.intent(this))
    }

    override fun onInterrupt() = Unit
}
