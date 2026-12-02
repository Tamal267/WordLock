package app.wordlock

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.wordlock.domain.Leitner
import app.wordlock.lock.Permissions
import app.wordlock.lock.SetupFlow
import app.wordlock.ui.apps.AppPickerScreen
import app.wordlock.ui.apps.AppsViewModel
import app.wordlock.ui.home.HomeScreen
import app.wordlock.ui.home.PermState
import app.wordlock.ui.home.Stats
import app.wordlock.ui.quiz.QuizRoute
import app.wordlock.ui.quiz.QuizViewModel
import app.wordlock.ui.setup.SetupScreen
import app.wordlock.ui.theme.WordLockTheme
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(private val c: AppContainer) : ViewModel() {
    private val total = MutableStateFlow(0)

    val stats: StateFlow<Stats> = combine(total, c.progress.snapshot) { t, s ->
        val seen = s.entries.values.filter { it.seen > 0 }
        val mastered = seen.count { it.box >= Leitner.MASTERED_BOX }
        val answered = seen.sumOf { it.seen }
        val right = seen.sumOf { it.correct }
        Stats(
            total = t,
            fresh = (t - seen.size).coerceAtLeast(0),
            learning = seen.size - mastered,
            mastered = mastered,
            accuracy = if (answered == 0) 0 else right * 100 / answered,
            streakDays = s.streakDays,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Stats())

    init {
        viewModelScope.launch {
            total.value = c.questions.questions().size
            c.progress.load()
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val container = (application as WordLockApp).container
        setContent { WordLockTheme { AppRoot(container) } }
    }
}

@Composable
private fun AppRoot(container: AppContainer) {
    val ctx = LocalContext.current
    val settings by container.settings.state.collectAsStateWithLifecycle()
    val home: HomeViewModel = viewModel(factory = viewModelFactory { initializer { HomeViewModel(container) } })
    val stats by home.stats.collectAsStateWithLifecycle()

    var perms by remember { mutableStateOf(PermState(Permissions.accessibilityEnabled(ctx), Permissions.overlayGranted(ctx))) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        SetupFlow.awaitingService = false
        perms = PermState(Permissions.accessibilityEnabled(ctx), Permissions.overlayGranted(ctx))
    }

    var practicing by rememberSaveable { mutableStateOf(false) }
    var practiceRun by rememberSaveable { mutableIntStateOf(0) }
    // The guide opens by itself the first time (if setup isn't finished); afterwards from the home card.
    var showApps by rememberSaveable { mutableStateOf(false) }
    var showSetup by rememberSaveable { mutableStateOf(!perms.ready && (!settings.setupSeen || settings.lockEnabled)) }
    LaunchedEffect(showSetup) {
        if (showSetup) container.settings.update { it.copy(setupSeen = true) }
    }

    when {
        practicing -> {
            BackHandler { practicing = false }
            val vm: QuizViewModel = viewModel(
                key = "practice-$practiceRun",
                factory = QuizViewModel.factory(container, PRACTICE_QUESTIONS),
            )
            QuizRoute(
                vm = vm,
                finishLabel = "Finish",
                haptics = settings.haptics,
                onFinished = { practicing = false },
                onClose = { practicing = false },
            )
        }

        showSetup -> {
            BackHandler { showSetup = false }
            SetupScreen(
                perms = perms,
                onOpenOverlay = { Permissions.openOverlaySettings(ctx) },
                onOpenAppInfo = { Permissions.openAppInfo(ctx) },
                onOpenAccessibility = {
                    SetupFlow.awaitingService = true
                    Toast.makeText(ctx, "Tap WordLock, switch it On, then tap Allow", Toast.LENGTH_LONG).show()
                    Permissions.openAccessibilitySettings(ctx)
                },
                onFinish = {
                    container.settings.update { it.copy(lockEnabled = true) }
                    showSetup = false
                },
                onBack = { showSetup = false },
            )
        }

        showApps -> {
            BackHandler { showApps = false }
            val appsVm: AppsViewModel = viewModel()
            AppPickerScreen(
                vm = appsVm,
                locked = settings.lockedApps,
                onToggle = { pkg, on ->
                    container.settings.update { it.copy(lockedApps = if (on) it.lockedApps + pkg else it.lockedApps - pkg) }
                },
                onBack = { showApps = false },
            )
        }

        else -> HomeScreen(
            stats = stats,
            settings = settings,
            perms = perms,
            onToggleLock = { on -> container.settings.update { it.copy(lockEnabled = on) } },
            onQuestionsChange = { n -> container.settings.update { it.copy(questionsPerUnlock = n) } },
            onQuietChange = { m -> container.settings.update { it.copy(quietMinutes = m) } },
            onOpenSetup = { showSetup = true },
            onOpenApps = { showApps = true },
            onPractice = { practiceRun++; practicing = true },
        )
    }
}

private const val PRACTICE_QUESTIONS = 10
