package com.example.data

import android.content.Context
import android.content.SharedPreferences

class ProgressManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getUnlockedLevel(): Int = prefs.getInt(KEY_UNLOCKED_LEVEL, 1).coerceIn(1, TOTAL_LEVELS)

    fun getStars(levelId: Int): Int = prefs.getInt("$KEY_STARS_PREFIX$levelId", 0).coerceIn(0, 3)

    fun getBestScore(levelId: Int): Int = prefs.getInt("$KEY_SCORE_PREFIX$levelId", 0).coerceAtLeast(0)

    fun getAllProgress(): List<LevelProgress> {
        val unlockedMax = getUnlockedLevel()
        return (1..TOTAL_LEVELS).map { id ->
            LevelProgress(
                levelId = id,
                unlocked = id <= unlockedMax,
                stars = getStars(id),
                bestScore = getBestScore(id),
            )
        }
    }

    fun getTotalStars(): Int = (1..TOTAL_LEVELS).sumOf { getStars(it) }

    fun getCompletedCount(): Int = (1..TOTAL_LEVELS).count { getStars(it) > 0 }

    /**
     * Records a completed level victory, unlocking the next level and storing best score/stars.
     * Returns true if this score beat the previous best score.
     */
    fun recordVictory(levelId: Int, score: Int, stars: Int): Boolean {
        val prevBest = getBestScore(levelId)
        val prevStars = getStars(levelId)
        val prevUnlocked = getUnlockedLevel()

        val editor = prefs.edit()
        val isNewBest = score > prevBest
        if (isNewBest) {
            editor.putInt("$KEY_SCORE_PREFIX$levelId", score)
        }
        if (stars > prevStars) {
            editor.putInt("$KEY_STARS_PREFIX$levelId", stars.coerceIn(1, 3))
        }
        if (levelId >= prevUnlocked && levelId < TOTAL_LEVELS) {
            editor.putInt(KEY_UNLOCKED_LEVEL, levelId + 1)
        }
        editor.apply()
        return isNewBest
    }

    fun getSettings(): GameSettings = GameSettings(
        soundEnabled = prefs.getBoolean(KEY_SOUND, true),
        musicEnabled = prefs.getBoolean(KEY_MUSIC, true),
        trajectoryEnabled = prefs.getBoolean(KEY_TRAJECTORY, true),
        hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
    )

    fun saveSettings(settings: GameSettings) {
        prefs.edit()
            .putBoolean(KEY_SOUND, settings.soundEnabled)
            .putBoolean(KEY_MUSIC, settings.musicEnabled)
            .putBoolean(KEY_TRAJECTORY, settings.trajectoryEnabled)
            .putBoolean(KEY_HAPTICS, settings.hapticsEnabled)
            .apply()
    }

    fun resetProgress() {
        val settings = getSettings()
        prefs.edit().clear().apply()
        saveSettings(settings)
    }

    companion object {
        private const val PREFS_NAME = "bird_smash_progress"
        private const val KEY_UNLOCKED_LEVEL = "unlocked_level"
        private const val KEY_STARS_PREFIX = "stars_"
        private const val KEY_SCORE_PREFIX = "best_score_"
        private const val KEY_SOUND = "setting_sound"
        private const val KEY_MUSIC = "setting_music"
        private const val KEY_TRAJECTORY = "setting_trajectory"
        private const val KEY_HAPTICS = "setting_haptics"
        const val TOTAL_LEVELS = 100
    }
}
