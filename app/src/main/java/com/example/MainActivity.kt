package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppScreen
import com.example.data.LevelOutcome
import com.example.ui.GameViewModel
import com.example.ui.screens.GameplayScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LevelSelectScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.BirdSmashTheme

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemBars()

        setContent {
            BirdSmashTheme {
                BirdSmashApp(
                    viewModel = viewModel,
                    onExit = { finish() },
                )
            }
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.onAppPaused()
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
        viewModel.onAppResumed()
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.navigationBars())
    }
}

@Composable
private fun BirdSmashApp(
    viewModel: GameViewModel,
    onExit: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    when (val screen = state.screen) {
        AppScreen.Splash -> {
            SplashScreen(onFinished = viewModel::onSplashComplete)
        }

        AppScreen.Home -> {
            HomeScreen(
                unlockedLevel = state.unlockedLevel,
                totalStars = state.totalStars,
                completedCount = state.completedCount,
                onPlayClick = viewModel::startLatestUnlocked,
                onLevelsClick = { viewModel.navigateTo(AppScreen.LevelSelect) },
                onSettingsClick = { viewModel.navigateTo(AppScreen.Settings) },
                onExitClick = onExit,
            )
        }

        AppScreen.LevelSelect -> {
            BackHandler { viewModel.navigateTo(AppScreen.Home) }
            LevelSelectScreen(
                levels = state.levels,
                progress = state.progress,
                totalStars = state.totalStars,
                onBack = { viewModel.navigateTo(AppScreen.Home) },
                onSelectLevel = { levelId -> viewModel.startLevel(levelId) },
            )
        }

        AppScreen.Settings -> {
            BackHandler { viewModel.navigateTo(AppScreen.Home) }
            SettingsScreen(
                settings = state.settings,
                onBack = { viewModel.navigateTo(AppScreen.Home) },
                onUpdateSettings = viewModel::updateSettings,
                onResetProgress = viewModel::resetProgress,
            )
        }

        is AppScreen.Gameplay -> {
            val world = viewModel.activeWorld
            val level = state.activeLevel
            BackHandler {
                if (world != null && world.outcome == LevelOutcome.PLAYING) {
                    viewModel.pauseGame()
                } else {
                    viewModel.navigateTo(AppScreen.LevelSelect)
                }
            }
            if (world != null && level != null) {
                GameplayScreen(
                    world = world,
                    level = level,
                    hud = state.hud,
                    settings = state.settings,
                    onPause = viewModel::pauseGame,
                    onResume = viewModel::resumeGame,
                    onRestart = viewModel::restartLevel,
                    onNextLevel = viewModel::nextLevel,
                    onLevels = { viewModel.navigateTo(AppScreen.LevelSelect) },
                    onHome = { viewModel.navigateTo(AppScreen.Home) },
                    onToggleSound = {
                        viewModel.updateSettings { it.copy(soundEnabled = !it.soundEnabled) }
                    },
                    onToggleMusic = {
                        viewModel.updateSettings { it.copy(musicEnabled = !it.musicEnabled) }
                    },
                    onHudSync = viewModel::syncHud,
                )
            }
        }
    }
}
