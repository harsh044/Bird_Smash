package com.example.data

import android.content.Context
import org.json.JSONObject

class LevelRepository(private val context: Context) {

    @Volatile
    private var cachedPack: WorldPack? = null

    fun loadWorldPack(): WorldPack {
        cachedPack?.let { return it }
        val jsonText = context.assets.open("levels.json").bufferedReader().use { it.readText() }
        val root = JSONObject(jsonText)
        val levelsArray = root.getJSONArray("levels")
        val levels = ArrayList<LevelConfig>(levelsArray.length())

        for (i in 0 until levelsArray.length()) {
            val obj = levelsArray.getJSONObject(i)
            val birdsJson = obj.getJSONArray("birds")
            val birds = ArrayList<BirdType>(birdsJson.length())
            for (j in 0 until birdsJson.length()) {
                birds.add(BirdType.fromId(birdsJson.getString(j)))
            }

            val starsJson = obj.getJSONArray("starThresholds")
            val starThresholds = listOf(
                starsJson.getInt(0),
                starsJson.getInt(1),
                starsJson.getInt(2),
            )

            val blocksJson = obj.getJSONArray("blocks")
            val blocks = ArrayList<BlockConfig>(blocksJson.length())
            for (j in 0 until blocksJson.length()) {
                val b = blocksJson.getJSONObject(j)
                blocks.add(
                    BlockConfig(
                        x = b.getDouble("x").toFloat(),
                        y = b.getDouble("y").toFloat(),
                        w = b.getDouble("w").toFloat(),
                        h = b.getDouble("h").toFloat(),
                        material = MaterialType.fromId(b.getString("material")),
                    ),
                )
            }

            val enemiesJson = obj.getJSONArray("enemies")
            val enemies = ArrayList<EnemyConfig>(enemiesJson.length())
            for (j in 0 until enemiesJson.length()) {
                val e = enemiesJson.getJSONObject(j)
                enemies.add(
                    EnemyConfig(
                        x = e.getDouble("x").toFloat(),
                        y = e.getDouble("y").toFloat(),
                        radius = e.getDouble("radius").toFloat(),
                        type = EnemyType.fromId(e.getString("type")),
                    ),
                )
            }

            levels.add(
                LevelConfig(
                    id = obj.getInt("id"),
                    name = obj.getString("name"),
                    tier = obj.getString("tier"),
                    difficulty = obj.getInt("difficulty"),
                    theme = obj.getString("theme"),
                    isBoss = obj.getBoolean("isBoss"),
                    birds = birds,
                    starThresholds = starThresholds,
                    blocks = blocks,
                    enemies = enemies,
                ),
            )
        }

        val pack = WorldPack(
            version = root.getInt("version"),
            worldWidth = root.getDouble("worldWidth").toFloat(),
            worldHeight = root.getDouble("worldHeight").toFloat(),
            groundY = root.getDouble("groundY").toFloat(),
            slingshotX = root.getDouble("slingshotX").toFloat(),
            slingshotY = root.getDouble("slingshotY").toFloat(),
            levels = levels,
        )
        cachedPack = pack
        return pack
    }

    fun getLevel(id: Int): LevelConfig {
        val pack = loadWorldPack()
        return pack.levels.firstOrNull { it.id == id } ?: pack.levels.first()
    }
}
