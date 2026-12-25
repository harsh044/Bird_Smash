package com.example.data

enum class BirdType(
    val id: String,
    val label: String,
    val abilityHint: String,
    val radius: Float,
    val mass: Float,
    val damageMultiplier: Float,
) {
    RED("red", "Red", "Power Punch", 22f, 2.4f, 1.05f),
    YELLOW("yellow", "Yellow", "Tap: Speed Boost!", 21f, 1.9f, 1.25f),
    BLUE("blue", "Blue", "Tap: Split x3!", 18f, 1.4f, 0.95f),
    BLACK("black", "Black", "Tap: Boom Blast!", 25f, 3.6f, 1.45f);

    companion object {
        fun fromId(id: String): BirdType = entries.firstOrNull { it.id == id } ?: RED
    }
}

enum class MaterialType(
    val id: String,
    val density: Float,
    val maxHpPerArea: Float,
    val baseHp: Float,
    val restitution: Float,
    val friction: Float,
    val scoreValue: Int,
) {
    WOOD("wood", 0.0014f, 0.012f, 52f, 0.14f, 0.56f, 350),
    GLASS("glass", 0.00085f, 0.006f, 24f, 0.12f, 0.36f, 400),
    STONE("stone", 0.0026f, 0.025f, 118f, 0.08f, 0.68f, 550),
    SOLID("solid", 999f, 999f, Float.POSITIVE_INFINITY, 0.15f, 0.72f, 0);

    companion object {
        fun fromId(id: String): MaterialType = entries.firstOrNull { it.id == id } ?: WOOD
    }
}

enum class EnemyType(
    val id: String,
    val maxHp: Float,
    val scoreValue: Int,
    val mass: Float,
) {
    NORMAL("normal", 28f, 5000, 1.3f),
    HELMET("helmet", 62f, 7000, 2.0f),
    KING("king", 120f, 10000, 3.4f);

    companion object {
        fun fromId(id: String): EnemyType = entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

data class BlockConfig(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val material: MaterialType,
)

data class EnemyConfig(
    val x: Float,
    val y: Float,
    val radius: Float,
    val type: EnemyType,
)

data class LevelConfig(
    val id: Int,
    val name: String,
    val tier: String,
    val difficulty: Int,
    val theme: String,
    val isBoss: Boolean,
    val birds: List<BirdType>,
    val starThresholds: List<Int>,
    val blocks: List<BlockConfig>,
    val enemies: List<EnemyConfig>,
)

data class WorldPack(
    val version: Int,
    val worldWidth: Float,
    val worldHeight: Float,
    val groundY: Float,
    val slingshotX: Float,
    val slingshotY: Float,
    val levels: List<LevelConfig>,
)

data class LevelProgress(
    val levelId: Int,
    val unlocked: Boolean,
    val stars: Int,
    val bestScore: Int,
)

data class GameSettings(
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val trajectoryEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
)

sealed interface AppScreen {
    data object Splash : AppScreen
    data object Home : AppScreen
    data object LevelSelect : AppScreen
    data object Settings : AppScreen
    data class Gameplay(val levelId: Int) : AppScreen
}

enum class LevelOutcome {
    PLAYING,
    PAUSED,
    VICTORY,
    GAME_OVER,
}

data class LevelResultSummary(
    val levelId: Int,
    val levelName: String,
    val stars: Int,
    val score: Int,
    val enemyBonus: Int,
    val blockBonus: Int,
    val birdBonus: Int,
    val isNewBest: Boolean,
    val hasNextLevel: Boolean,
)

data class HudSnapshot(
    val score: Int = 0,
    val remainingBirds: List<BirdType> = emptyList(),
    val activeBirdType: BirdType? = null,
    val activeBirdCanUseAbility: Boolean = false,
    val enemiesRemaining: Int = 0,
    val enemiesTotal: Int = 0,
    val liveStars: Int = 0,
    val outcome: LevelOutcome = LevelOutcome.PLAYING,
    val resultSummary: LevelResultSummary? = null,
    val isAiming: Boolean = false,
)
