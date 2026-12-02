package app.wordlock.lock

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.addCallback
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import app.wordlock.WordLockApp
import app.wordlock.ui.quiz.QuizRoute
import app.wordlock.ui.quiz.QuizViewModel
import app.wordlock.ui.theme.WordLockTheme

/** Full-screen quiz shown on top of Facebook. Finishing it reveals Facebook underneath. */
class LockActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)

        val container = (application as WordLockApp).container
        // Back must not skip the quiz: it sends the user home instead of into Facebook.
        onBackPressedDispatcher.addCallback(this) { goHome() }

        setContent {
            WordLockTheme {
                val settings by container.settings.state.collectAsState()
                val vm: QuizViewModel = viewModel(
                    factory = QuizViewModel.factory(container, settings.questionsPerUnlock)
                )
                QuizRoute(
                    vm = vm,
                    finishLabel = "Got it – continue",
                    haptics = settings.haptics,
                    onFinished = {
                        container.settings.startGrace()
                        finishAndRemoveTask()
                    },
                    onClose = null,
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        isShowing = true
    }

    override fun onStop() {
        super.onStop()
        isShowing = false
        // The user left (home / recents / screen off): drop the lock so the next Facebook open re-triggers it.
        if (!isChangingConfigurations) finishAndRemoveTask()
    }

    private fun goHome() {
        startActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        finishAndRemoveTask()
    }

    companion object {
        @Volatile var isShowing = false
            private set

        fun intent(ctx: Context) = Intent(ctx, LockActivity::class.java).addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_NO_ANIMATION or
                Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
        )
    }
}
