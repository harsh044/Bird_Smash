package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.data.AppScreen
import com.example.data.GameSettings
import com.example.data.HudSnapshot
import com.example.data.LevelConfig
import com.example.data.LevelOutcome
import com.example.data.LevelProgress
import com.example.data.LevelRepository
import com.example.data.LevelResultSummary
import com.example.data.ProgressManager
import com.example.data.WorldPack
import com.example.game.AudioEngine
import com.example.game.PhysicsEventListener
import com.example.game.PhysicsWorld
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class GameUiState(
    val screen: AppScreen = AppScreen.Splash,
    val levels: List<LevelConfig> = emptyList(),
    val progress: List<LevelProgress> = emptyList(),
    val unlockedLevel: Int = 1,
    val totalStars: Int = 0,
    val completedCount: Int = 0,
    val settings: GameSettings = GameSettings(),
    val hud: HudSnapshot = HudSnapshot(),
    val activeLevel: LevelConfig? = null,
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = LevelRepository(application)
    private val progressManager = ProgressManager(application)
    val audioEngine = AudioEngine(application)
    val worldPack: WorldPack = repository.loadWorldPack()

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    var activeWorld: PhysicsWorld? = null
        private set

    init {
        val settings = progressManager.getSettings()
        audioEngine.soundEnabled = settings.soundEnabled
        audioEngine.musicEnabled = settings.musicEnabled
        audioEngine.hapticsEnabled = settings.hapticsEnabled
        refreshState(screen = AppScreen.Splash, settings = settings)
    }

    private fun refreshState(
        screen: AppScreen = _uiState.value.screen,
        settings: GameSettings = _uiState.value.settings,
    ) {
        _uiState.update {
            it.copy(
                screen = screen,
                levels = worldPack.levels,
                progress = progressManager.getAllProgress(),
                unlockedLevel = progressManager.getUnlockedLevel(),
                totalStars = progressManager.getTotalStars(),
                completedCount = progressManager.getCompletedCount(),
                settings = settings,
            )
        }
    }

    fun navigateTo(screen: AppScreen) {
        if (screen != AppScreen.Splash) {
            audioEngine.play(AudioEngine.Sfx.CLICK)
        }
        if (screen is AppScreen.Gameplay) {
            startLevel(screen.levelId)
        } else {
            activeWorld?.outcome = LevelOutcome.PAUSED
            refreshState(screen = screen)
        }
    }

    fun onSplashComplete() {
        if (_uiState.value.screen == AppScreen.Splash) {
            refreshState(screen = AppScreen.Home)
            if (_uiState.value.settings.musicEnabled) {
                audioEngine.startMusic()
            }
        }
    }

    fun startLatestUnlocked() {
        val target = progressManager.getUnlockedLevel()
        startLevel(target)
    }

    fun startLevel(levelId: Int) {
        val level = repository.getLevel(levelId)
        val listener = object : PhysicsEventListener {
            override fun onSound(sfx: AudioEngine.Sfx) {
                audioEngine.play(sfx)
            }

            override fun onImpactHaptic(strength: Float) {
                val ms = (14 + strength * 42).toLong()
                val amp = (55 + strength * 190).toInt().coerceIn(20, 255)
                audioEngine.vibrate(ms, amp)
            }

            override fun onVictory(summary: LevelResultSummary) {
                val isNewBest = progressManager.recordVictory(summary.levelId, summary.score, summary.stars)
                val enriched = summary.copy(isNewBest = isNewBest)
                activeWorld?.resultSummary = enriched
                refreshState(screen = AppScreen.Gameplay(level.id))
                syncHud()
            }

            override fun onGameOver() {
                syncHud()
            }

            override fun onHudDirty() {
                syncHud()
            }
        }

        val world = PhysicsWorld(worldPack, level, listener)
        activeWorld = world
        _uiState.update {
            it.copy(
                screen = AppScreen.Gameplay(level.id),
                activeLevel = level,
                hud = buildHudSnapshot(world),
            )
        }
    }

    fun restartLevel() {
        audioEngine.play(AudioEngine.Sfx.CLICK)
        val world = activeWorld ?: return
        world.reset()
        syncHud()
    }

    fun pauseGame() {
        val world = activeWorld ?: return
        if (world.outcome == LevelOutcome.PLAYING) {
            audioEngine.play(AudioEngine.Sfx.CLICK)
            world.outcome = LevelOutcome.PAUSED
            syncHud()
        }
    }

    fun resumeGame() {
        val world = activeWorld ?: return
        if (world.outcome == LevelOutcome.PAUSED) {
            audioEngine.play(AudioEngine.Sfx.CLICK)
            world.outcome = LevelOutcome.PLAYING
            syncHud()
        }
    }

    fun nextLevel() {
        val currentId = _uiState.value.activeLevel?.id ?: 1
        if (currentId < worldPack.levels.size) {
            audioEngine.play(AudioEngine.Sfx.CLICK)
            startLevel(currentId + 1)
        } else {
            navigateTo(AppScreen.LevelSelect)
        }
    }

    fun syncHud() {
        val world = activeWorld ?: return
        _uiState.update { it.copy(hud = buildHudSnapshot(world)) }
    }

    private fun buildHudSnapshot(world: PhysicsWorld): HudSnapshot = HudSnapshot(
        score = world.score,
        remainingBirds = world.getRemainingBirdsDisplay(),
        activeBirdType = world.getActiveAbilityBirdType(),
        activeBirdCanUseAbility = world.canActiveBirdUseAbility(),
        enemiesRemaining = world.getAliveEnemiesCount(),
        enemiesTotal = world.totalEnemies,
        liveStars = world.getLiveStars(),
        outcome = world.outcome,
        resultSummary = world.resultSummary,
        isAiming = world.isDragging,
    )

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        val updated = transform(_uiState.value.settings)
        progressManager.saveSettings(updated)
        audioEngine.soundEnabled = updated.soundEnabled
        audioEngine.musicEnabled = updated.musicEnabled
        audioEngine.hapticsEnabled = updated.hapticsEnabled
        audioEngine.play(AudioEngine.Sfx.CLICK)
        _uiState.update { it.copy(settings = updated) }
    }

    fun resetProgress() {
        audioEngine.play(AudioEngine.Sfx.CLICK)
        progressManager.resetProgress()
        refreshState()
    }

    fun onAppPaused() {
        audioEngine.pause()
        val world = activeWorld
        if (world != null && _uiState.value.screen is AppScreen.Gameplay && world.outcome == LevelOutcome.PLAYING) {
            world.outcome = LevelOutcome.PAUSED
            syncHud()
        }
    }

    fun onAppResumed() {
        if (_uiState.value.settings.musicEnabled && _uiState.value.screen != AppScreen.Splash) {
            audioEngine.resume()
        }
    }

    override fun onCleared() {
        audioEngine.release()
        super.onCleared()
    }
}
