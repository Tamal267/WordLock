package app.wordlock

import android.app.Application
import app.wordlock.data.AppSettings
import app.wordlock.data.FileProgressRepository
import app.wordlock.data.HttpQuestionRemoteSource
import app.wordlock.data.QuestionRepositoryImpl
import app.wordlock.domain.ProgressRepository
import app.wordlock.domain.QuestionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

/** Manual DI container: one place that decides which implementations the app uses. */
class AppContainer(app: Application) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val settings = AppSettings(app)

    val progress: ProgressRepository =
        FileProgressRepository(File(app.filesDir, "progress.json"), appScope)

    val questions: QuestionRepository = QuestionRepositoryImpl(
        context = app,
        cacheFile = File(app.filesDir, "questions_remote.json"),
        // Plug the server in by setting API_BASE_URL in app/build.gradle.kts.
        remote = BuildConfig.API_BASE_URL.takeIf { it.isNotBlank() }?.let(::HttpQuestionRemoteSource),
    )

    /** Drops locked apps that are no longer installed (e.g. the default Facebook Lite entry). */
    fun pruneLockedApps(app: Application) {
        val pm = app.packageManager
        settings.update { st ->
            st.copy(lockedApps = st.lockedApps.filter { pkg -> runCatching { pm.getPackageInfo(pkg, 0) }.isSuccess }.toSet())
        }
    }

    /** Pre-parse the question bank so the lock screen appears instantly. */
    fun warmUp() {
        appScope.launch {
            questions.questions()
            progress.load()
        }
    }
}

class WordLockApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.pruneLockedApps(this)
        container.warmUp()
    }
}
