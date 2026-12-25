package com.example.game

import com.example.data.BirdType
import com.example.data.EnemyType
import com.example.data.LevelConfig
import com.example.data.LevelOutcome
import com.example.data.LevelResultSummary
import com.example.data.MaterialType
import com.example.data.WorldPack
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class Vec2(var x: Float = 0f, var y: Float = 0f)

class BirdBody(
    val id: Int,
    val type: BirdType,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    val radius: Float = type.radius,
    var angle: Float = 0f,
    var angVel: Float = 0f,
    var launched: Boolean = false,
    var abilityUsed: Boolean = false,
    var hasCollided: Boolean = false,
    var fuseTimer: Float = -1f, // for black bird auto-explosion after impact
    var lifetime: Float = 0f,
    var restTimer: Float = 0f,
    var alive: Boolean = true,
    var isSplitChild: Boolean = false,
) {
    val mass: Float get() = type.mass
    val invMass: Float get() = 1f / mass
    val trail = ArrayList<Vec2>(40)
    private var trailTick = 0f

    fun recordTrail(dt: Float) {
        trailTick += dt
        if (trailTick >= 0.032f && trail.size < 45) {
            trailTick = 0f
            trail.add(Vec2(x, y))
        }
    }
}

class BlockBody(
    val id: Int,
    val material: MaterialType,
    var x: Float,
    var y: Float,
    val w: Float,
    val h: Float,
    var angle: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var angVel: Float = 0f,
    val maxHp: Float,
    var hp: Float = maxHp,
    var asleep: Boolean = true,
    var alive: Boolean = true,
) {
    val isStatic: Boolean = material == MaterialType.SOLID
    val mass: Float = if (isStatic) Float.POSITIVE_INFINITY else (w * h * material.density).coerceAtLeast(1.1f)
    val invMass: Float = if (isStatic) 0f else 1f / mass
    val inertia: Float = if (isStatic) Float.POSITIVE_INFINITY else mass * (w * w + h * h) / 12f
    val invInertia: Float = if (isStatic) 0f else 1f / inertia
    val hw: Float get() = w * 0.5f
    val hh: Float get() = h * 0.5f
    val damageRatio: Float get() = if (isStatic) 0f else (1f - (hp / maxHp)).coerceIn(0f, 1f)
}

class EnemyBody(
    val id: Int,
    val type: EnemyType,
    var x: Float,
    var y: Float,
    val radius: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var angle: Float = 0f,
    var angVel: Float = 0f,
    val maxHp: Float = type.maxHp,
    var hp: Float = type.maxHp,
    var asleep: Boolean = true,
    var alive: Boolean = true,
    var blinkTimer: Float = Random.nextFloat() * 3f + 1f,
) {
    val mass: Float = type.mass
    val invMass: Float = 1f / mass
    val damageRatio: Float get() = (1f - (hp / maxHp)).coerceIn(0f, 1f)
}

class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var size: Float,
    var colorArgb: Long,
    var alpha: Float = 1f,
    var life: Float = 0f,
    var maxLife: Float = 0.6f,
    var rotation: Float = 0f,
    var rotSpeed: Float = 0f,
    var gravityScale: Float = 0.85f,
    var shape: Int = 0, // 0=circle, 1=shard/rect, 2=star
)

class Shockwave(
    var x: Float,
    var y: Float,
    var radius: Float = 12f,
    val maxRadius: Float = 180f,
    var life: Float = 0f,
    val maxLife: Float = 0.42f,
    val colorArgb: Long = 0xFFFFB74D,
)

class FloatingPopup(
    var x: Float,
    var y: Float,
    val text: String,
    val colorArgb: Long,
    var life: Float = 0f,
    val maxLife: Float = 1.05f,
)

interface PhysicsEventListener {
    fun onSound(sfx: AudioEngine.Sfx)
    fun onImpactHaptic(strength: Float)
    fun onVictory(summary: LevelResultSummary)
    fun onGameOver()
    fun onHudDirty()
}

class PhysicsWorld(
    private val pack: WorldPack,
    val level: LevelConfig,
    private val listener: PhysicsEventListener,
) {
    val worldWidth: Float = pack.worldWidth
    val worldHeight: Float = pack.worldHeight
    val groundY: Float = pack.groundY
    val slingX: Float = pack.slingshotX
    val slingY: Float = pack.slingshotY

    val blocks = ArrayList<BlockBody>()
    val enemies = ArrayList<EnemyBody>()
    val activeBirds = ArrayList<BirdBody>()
    val birdQueue = ArrayList<BirdType>()
    val particles = ArrayList<Particle>()
    val shockwaves = ArrayList<Shockwave>()
    val popups = ArrayList<FloatingPopup>()

    var slingBird: BirdBody? = null
    var isDragging: Boolean = false
    var dragX: Float = slingX
    var dragY: Float = slingY

    var score: Int = 0
    var enemyScoreTotal: Int = 0
    var blockScoreTotal: Int = 0
    var birdBonusTotal: Int = 0
    val totalEnemies: Int = level.enemies.size

    var outcome: LevelOutcome = LevelOutcome.PLAYING
    var resultSummary: LevelResultSummary? = null

    var cameraX: Float = 0f // extra pan offset (0..worldWidth - viewWorldWidth)
    var userPanOffset: Float = 0f
    var screenShake: Float = 0f
    var elapsedTime: Float = 0f

    private var accumulator: Float = 0f
    private var nextBodyId = 1
    private var settleTimer = 0f
    private var soundCooldown = 0f
    private var outcomeDelay = 0f
    private var pendingOutcome: LevelOutcome? = null

    init {
        reset()
    }

    fun reset() {
        blocks.clear()
        enemies.clear()
        activeBirds.clear()
        birdQueue.clear()
        particles.clear()
        shockwaves.clear()
        popups.clear()

        nextBodyId = 1
        score = 0
        enemyScoreTotal = 0
        blockScoreTotal = 0
        birdBonusTotal = 0
        outcome = LevelOutcome.PLAYING
        resultSummary = null
        pendingOutcome = null
        outcomeDelay = 0f
        settleTimer = 0f
        screenShake = 0f
        cameraX = 0f
        userPanOffset = 0f
        isDragging = false
        dragX = slingX
        dragY = slingY

        birdQueue.addAll(level.birds)

        for (b in level.blocks) {
            val hp = if (b.material == MaterialType.SOLID) {
                Float.POSITIVE_INFINITY
            } else {
                (b.material.baseHp + b.w * b.h * b.material.maxHpPerArea)
            }
            blocks.add(
                BlockBody(
                    id = nextBodyId++,
                    material = b.material,
                    x = b.x,
                    y = b.y,
                    w = b.w,
                    h = b.h,
                    maxHp = hp,
                    hp = hp,
                    asleep = true,
                ),
            )
        }

        for (e in level.enemies) {
            enemies.add(
                EnemyBody(
                    id = nextBodyId++,
                    type = e.type,
                    x = e.x,
                    y = e.y,
                    radius = e.radius,
                    asleep = true,
                ),
            )
        }

        loadNextBirdIntoSling()
        listener.onHudDirty()
    }

    private fun loadNextBirdIntoSling() {
        if (birdQueue.isEmpty()) {
            slingBird = null
            return
        }
        val nextType = birdQueue.removeAt(0)
        slingBird = BirdBody(
            id = nextBodyId++,
            type = nextType,
            x = slingX,
            y = slingY,
        )
        dragX = slingX
        dragY = slingY
    }

    fun getPullVector(): Vec2 {
        val dx = slingX - dragX
        val dy = slingY - dragY
        return Vec2(dx, dy)
    }

    fun getLaunchVelocity(): Vec2 {
        val pull = getPullVector()
        return Vec2(pull.x * LAUNCH_SCALE, pull.y * LAUNCH_SCALE)
    }

    fun startDrag(worldX: Float, worldY: Float): Boolean {
        if (outcome != LevelOutcome.PLAYING) return false
        val b = slingBird ?: return false
        if (activeBirds.any { it.alive && !it.hasCollided && it.lifetime < 1.8f }) return false
        val dist = hypot(worldX - b.x, worldY - b.y)
        if (dist <= 115f) {
            isDragging = true
            updateDrag(worldX, worldY)
            listener.onHudDirty()
            return true
        }
        return false
    }

    fun updateDrag(worldX: Float, worldY: Float) {
        if (!isDragging || slingBird == null) return
        var dx = worldX - slingX
        var dy = worldY - slingY
        val dist = hypot(dx, dy)
        if (dist > MAX_PULL) {
            val s = MAX_PULL / dist
            dx *= s
            dy *= s
        }
        // Prevent pulling too far below ground
        val targetY = (slingY + dy).coerceAtMost(groundY - 26f)
        val targetX = (slingX + dx).coerceAtLeast(36f)
        dragX = targetX
        dragY = targetY
        slingBird?.x = targetX
        slingBird?.y = targetY
    }

    fun releaseDrag() {
        if (!isDragging) return
        isDragging = false
        val b = slingBird ?: return
        val dx = slingX - b.x
        val dy = slingY - b.y
        val pullDist = hypot(dx, dy)
        if (pullDist < 18f) {
            // Cancelled short tap: snap back to slingshot
            b.x = slingX
            b.y = slingY
            dragX = slingX
            dragY = slingY
            listener.onHudDirty()
            return
        }

        b.vx = dx * LAUNCH_SCALE
        b.vy = dy * LAUNCH_SCALE
        b.angle = atan2(b.vy, b.vx)
        b.launched = true
        b.alive = true
        activeBirds.add(b)
        slingBird = null
        settleTimer = 0f
        userPanOffset = 0f

        listener.onSound(AudioEngine.Sfx.LAUNCH)
        listener.onImpactHaptic(0.28f)
        listener.onHudDirty()
    }

    /**
     * Triggers the airborne bird's special ability if available.
     * Returns true if an ability was activated.
     */
    fun triggerActiveBirdAbility(): Boolean {
        if (outcome != LevelOutcome.PLAYING) return false
        val candidate = activeBirds.firstOrNull {
            it.alive && it.launched && !it.abilityUsed && !it.isSplitChild && !it.hasCollided && it.type != BirdType.RED
        } ?: activeBirds.firstOrNull {
            it.alive && it.launched && !it.abilityUsed && it.type == BirdType.BLACK
        } ?: return false

        candidate.abilityUsed = true
        when (candidate.type) {
            BirdType.YELLOW -> {
                val speed = hypot(candidate.vx, candidate.vy).coerceAtLeast(240f)
                val nx = candidate.vx / speed
                val ny = candidate.vy / speed
                val boosted = (speed * 1.85f).coerceIn(760f, 1280f)
                candidate.vx = nx * boosted
                candidate.vy = ny * boosted * 0.85f
                listener.onSound(AudioEngine.Sfx.BOOST)
                listener.onImpactHaptic(0.45f)
                spawnBurst(candidate.x, candidate.y, 16, 0xFFFFD54F, 1.2f, shape = 2)
                shockwaves.add(Shockwave(candidate.x, candidate.y, 10f, 75f, maxLife = 0.25f, colorArgb = 0xFFFFEB3B))
                popups.add(FloatingPopup(candidate.x, candidate.y - 34f, "BOOST!", 0xFFFFC107))
            }

            BirdType.BLUE -> {
                val baseAngle = atan2(candidate.vy, candidate.vx)
                val speed = hypot(candidate.vx, candidate.vy).coerceAtLeast(420f)
                val spread = floatArrayOf(-0.26f, 0.26f)
                for (delta in spread) {
                    val a = baseAngle + delta
                    val child = BirdBody(
                        id = nextBodyId++,
                        type = BirdType.BLUE,
                        x = candidate.x,
                        y = candidate.y + (if (delta < 0) -14f else 14f),
                        vx = cos(a) * speed * 1.06f,
                        vy = sin(a) * speed * 1.06f,
                        radius = 16.5f,
                        angle = a,
                        launched = true,
                        abilityUsed = true,
                        isSplitChild = true,
                    )
                    activeBirds.add(child)
                }
                listener.onSound(AudioEngine.Sfx.SPLIT)
                listener.onImpactHaptic(0.35f)
                spawnBurst(candidate.x, candidate.y, 18, 0xFF4FC3F7, 1.0f)
                shockwaves.add(Shockwave(candidate.x, candidate.y, 8f, 65f, maxLife = 0.24f, colorArgb = 0xFF81D4FA))
                popups.add(FloatingPopup(candidate.x, candidate.y - 34f, "SPLIT!", 0xFF29B6F6))
            }

            BirdType.BLACK -> {
                detonate(candidate)
            }

            BirdType.RED -> return false
        }
        listener.onHudDirty()
        return true
    }

    private fun detonate(bird: BirdBody) {
        if (!bird.alive) return
        bird.alive = false
        val bx = bird.x
        val by = bird.y
        val blastRadius = 210f

        screenShake = 18f
        listener.onSound(AudioEngine.Sfx.EXPLOSION)
        listener.onImpactHaptic(0.95f)
        shockwaves.add(Shockwave(bx, by, 18f, blastRadius * 1.05f, maxLife = 0.45f, colorArgb = 0xFFFF9800))
        shockwaves.add(Shockwave(bx, by, 8f, blastRadius * 0.65f, maxLife = 0.30f, colorArgb = 0xFFFFEB3B))
        spawnBurst(bx, by, 30, 0xFFFF6D00, 1.8f, gravityScale = 0.2f)
        spawnBurst(bx, by, 18, 0xFF424242, 1.4f, gravityScale = -0.15f)
        popups.add(FloatingPopup(bx, by - 42f, "BOOM!", 0xFFFF5722))

        for (blk in blocks) {
            if (!blk.alive || blk.isStatic) continue
            val dx = blk.x - bx
            val dy = blk.y - by
            val dist = hypot(dx, dy)
            if (dist < blastRadius) {
                blk.asleep = false
                val falloff = (1f - dist / blastRadius).coerceIn(0f, 1f)
                val nx = if (dist > 0.01f) dx / dist else 0f
                val ny = if (dist > 0.01f) dy / dist else -1f
                val impulse = 780f * falloff
                blk.vx += nx * impulse * blk.invMass.coerceAtMost(0.9f)
                blk.vy += (ny * impulse - 140f * falloff) * blk.invMass.coerceAtMost(0.9f)
                blk.angVel += (if (dx >= 0) 1f else -1f) * 3.8f * falloff
                damageBlock(blk, 145f * falloff)
            }
        }

        for (en in enemies) {
            if (!en.alive) continue
            val dx = en.x - bx
            val dy = en.y - by
            val dist = hypot(dx, dy)
            if (dist < blastRadius) {
                en.asleep = false
                val falloff = (1f - dist / blastRadius).coerceIn(0f, 1f)
                val nx = if (dist > 0.01f) dx / dist else 0f
                val ny = if (dist > 0.01f) dy / dist else -1f
                en.vx += nx * 560f * falloff
                en.vy += (ny * 560f - 180f) * falloff
                damageEnemy(en, 155f * falloff)
            }
        }
    }

    fun canActiveBirdUseAbility(): Boolean {
        return activeBirds.any {
            it.alive && it.launched && !it.abilityUsed && !it.isSplitChild &&
                (it.type == BirdType.BLACK || (!it.hasCollided && it.type != BirdType.RED))
        }
    }

    fun getActiveAbilityBirdType(): BirdType? {
        return activeBirds.firstOrNull {
            it.alive && it.launched && !it.abilityUsed && !it.isSplitChild &&
                (it.type == BirdType.BLACK || (!it.hasCollided && it.type != BirdType.RED))
        }?.type
    }

    fun getRemainingBirdsDisplay(): List<BirdType> {
        val list = ArrayList<BirdType>()
        slingBird?.let { list.add(it.type) }
        list.addAll(birdQueue)
        return list
    }

    fun getLiveStars(): Int {
        val t = level.starThresholds
        if (score >= t[2]) return 3
        if (score >= t[1]) return 2
        if (score >= t[0]) return 1
        return 0
    }

    fun getAliveEnemiesCount(): Int = enemies.count { it.alive }

    fun step(rawDt: Float) {
        if (outcome == LevelOutcome.PAUSED) return
        val dt = rawDt.coerceIn(0f, 0.045f)
        elapsedTime += dt
        if (soundCooldown > 0f) soundCooldown -= dt
        if (screenShake > 0f) screenShake = (screenShake - dt * 42f).coerceAtLeast(0f)

        // Update decorative effects continuously
        updateParticles(dt)
        updateEnemiesBlink(dt)

        accumulator += dt
        val fixedDt = 1f / 120f
        var steps = 0
        while (accumulator >= fixedDt && steps < 6) {
            stepPhysics(fixedDt)
            accumulator -= fixedDt
            steps++
        }

        checkOutcome(dt)
    }

    private fun updateEnemiesBlink(dt: Float) {
        for (en in enemies) {
            if (!en.alive) continue
            en.blinkTimer -= dt
            if (en.blinkTimer < -0.14f) {
                en.blinkTimer = Random.nextFloat() * 2.8f + 1.4f
            }
        }
    }

    private fun stepPhysics(dt: Float) {
        // Integrate birds
        for (bird in activeBirds) {
            if (!bird.alive) continue
            bird.lifetime += dt
            bird.vy += GRAVITY * dt
            bird.vx *= (1f - 0.05f * dt)
            bird.vy *= (1f - 0.05f * dt)
            bird.x += bird.vx * dt
            bird.y += bird.vy * dt
            if (hypot(bird.vx, bird.vy) > 40f) {
                bird.angle = atan2(bird.vy, bird.vx)
            } else {
                bird.angle += bird.angVel * dt
            }
            bird.recordTrail(dt)

            if (bird.fuseTimer > 0f) {
                bird.fuseTimer -= dt
                if (bird.fuseTimer <= 0f) {
                    detonate(bird)
                    continue
                }
            }

            // Ground collision
            if (bird.y + bird.radius > groundY) {
                bird.y = groundY - bird.radius
                if (abs(bird.vy) > 65f) {
                    bird.vy = -bird.vy * 0.34f
                    if (!bird.hasCollided) {
                        bird.hasCollided = true
                        if (bird.type == BirdType.BLACK && !bird.abilityUsed) {
                            bird.abilityUsed = true
                            bird.fuseTimer = 0.75f
                        }
                    }
                    listener.onHudDirty()
                } else {
                    bird.vy = 0f
                }
                bird.vx *= 0.88f
                bird.angVel = bird.vx / bird.radius
            }

            // Left/Right world bounds
            if (bird.x > worldWidth + 160f || bird.x < -160f || bird.lifetime > 7.5f) {
                bird.alive = false
                continue
            }

            val spd = hypot(bird.vx, bird.vy)
            if (bird.hasCollided && spd < 38f) {
                bird.restTimer += dt
                if (bird.restTimer > 1.2f && bird.fuseTimer <= 0f) {
                    spawnBurst(bird.x, bird.y, 10, 0xFFEEEEEE, 0.55f, gravityScale = -0.1f)
                    bird.alive = false
                }
            } else {
                bird.restTimer = 0f
            }
        }

        // Integrate awake blocks
        for (blk in blocks) {
            if (!blk.alive || blk.isStatic || blk.asleep) continue
            blk.vy += GRAVITY * dt
            blk.vx *= (1f - 0.18f * dt)
            blk.vy *= (1f - 0.08f * dt)
            blk.angVel *= (1f - 0.9f * dt)
            blk.x += blk.vx * dt
            blk.y += blk.vy * dt
            blk.angle += blk.angVel * dt

            // Ground collision for rotated box (approximate vertical extent)
            val extY = abs(cos(blk.angle)) * blk.hh + abs(sin(blk.angle)) * blk.hw
            if (blk.y + extY > groundY) {
                val impact = abs(blk.vy)
                blk.y = groundY - extY
                if (impact > 180f) {
                    damageBlock(blk, impact * 0.13f)
                }
                if (blk.vy > 0f) {
                    blk.vy = -blk.vy * blk.material.restitution
                    if (abs(blk.vy) < 18f) blk.vy = 0f
                }
                blk.vx *= (1f - blk.material.friction * 0.18f)
                // Gentle upright settling torque if nearly flat
                val normAngle = normalizeAngle(blk.angle)
                if (abs(normAngle) < 0.25f) {
                    blk.angVel -= normAngle * 14f * dt
                } else {
                    blk.angVel *= 0.85f
                }
            }
            if (blk.x < -120f || blk.x > worldWidth + 120f) {
                destroyBlock(blk, silent = true)
            }
        }

        // Integrate awake enemies
        for (en in enemies) {
            if (!en.alive || en.asleep) continue
            en.vy += GRAVITY * dt
            en.vx *= (1f - 0.15f * dt)
            en.x += en.vx * dt
            en.y += en.vy * dt
            en.angle += en.angVel * dt

            if (en.y + en.radius > groundY) {
                val impact = abs(en.vy)
                en.y = groundY - en.radius
                if (impact > 115f) {
                    damageEnemy(en, impact * 0.26f)
                }
                if (en.vy > 0f) {
                    en.vy = -en.vy * 0.22f
                    if (abs(en.vy) < 16f) en.vy = 0f
                }
                en.vx *= 0.84f
                en.angVel = en.vx / en.radius
            }
            if (en.x < -80f || en.x > worldWidth + 80f) {
                damageEnemy(en, 999f)
            }
        }

        // Solve collisions (3 iterations for crisp stacked stability)
        repeat(3) {
            resolveBirdBlockCollisions()
            resolveBirdEnemyCollisions()
            resolveBlockBlockCollisions()
            resolveEnemyBlockCollisions()
            resolveEnemyEnemyCollisions()
        }
    }

    private fun wakeNearby(cx: Float, cy: Float, radius: Float = 155f) {
        val r2 = radius * radius
        for (blk in blocks) {
            if (!blk.alive || blk.isStatic || !blk.asleep) continue
            val dx = blk.x - cx
            val dy = blk.y - cy
            if (dx * dx + dy * dy <= r2) {
                blk.asleep = false
            }
        }
        for (en in enemies) {
            if (!en.alive || !en.asleep) continue
            val dx = en.x - cx
            val dy = en.y - cy
            if (dx * dx + dy * dy <= r2) {
                en.asleep = false
            }
        }
    }

    private fun resolveBirdBlockCollisions() {
        for (bird in activeBirds) {
            if (!bird.alive) continue
            for (blk in blocks) {
                if (!blk.alive) continue
                val hit = circleVsObb(bird.x, bird.y, bird.radius, blk) ?: continue
                val (nx, ny, pen) = hit

                if (!blk.isStatic) {
                    blk.asleep = false
                    wakeNearby(blk.x, blk.y, 170f)
                }

                // Positional separation
                val totalInv = bird.invMass + blk.invMass
                if (totalInv > 0f) {
                    bird.x += nx * pen * (bird.invMass / totalInv)
                    bird.y += ny * pen * (bird.invMass / totalInv)
                    if (!blk.isStatic) {
                        blk.x -= nx * pen * (blk.invMass / totalInv)
                        blk.y -= ny * pen * (blk.invMass / totalInv)
                    }
                }

                val rvx = bird.vx - blk.vx
                val rvy = bird.vy - blk.vy
                val velAlongNormal = rvx * nx + rvy * ny
                if (velAlongNormal > 0f) continue

                val impactSpeed = -velAlongNormal
                val e = if (blk.isStatic) 0.35f else min(0.32f, blk.material.restitution + 0.1f)
                val j = -(1f + e) * velAlongNormal / totalInv.coerceAtLeast(0.001f)

                val ix = nx * j
                val iy = ny * j
                bird.vx += ix * bird.invMass
                bird.vy += iy * bird.invMass
                if (!blk.isStatic) {
                    blk.vx -= ix * blk.invMass
                    blk.vy -= iy * blk.invMass
                    // Add angular tip torque based on hit height offset
                    val relY = (bird.y - blk.y) / blk.hh.coerceAtLeast(10f)
                    val torqueSign = if (nx > 0f) 1f else -1f
                    blk.angVel += torqueSign * relY * (j * 0.0042f)
                }

                if (!bird.hasCollided) {
                    bird.hasCollided = true
                    if (bird.type == BirdType.BLACK && !bird.abilityUsed) {
                        bird.abilityUsed = true
                        bird.fuseTimer = 0.65f
                    }
                    listener.onHudDirty()
                }

                if (impactSpeed > 65f) {
                    val dmg = impactSpeed * bird.mass * bird.type.damageMultiplier * 0.115f
                    if (!blk.isStatic) damageBlock(blk, dmg)
                    if (impactSpeed > 180f) {
                        screenShake = max(screenShake, (impactSpeed / 140f).coerceAtMost(9f))
                        listener.onImpactHaptic((impactSpeed / 700f).coerceIn(0.18f, 0.7f))
                        playMaterialSound(blk.material)
                    }
                    // Slow down slightly less when smashing through weak glass!
                    if (!blk.alive && blk.material == MaterialType.GLASS) {
                        bird.vx *= 0.92f
                        bird.vy *= 0.92f
                    }
                }
            }
        }
    }

    private fun resolveBirdEnemyCollisions() {
        for (bird in activeBirds) {
            if (!bird.alive) continue
            for (en in enemies) {
                if (!en.alive) continue
                val dx = bird.x - en.x
                val dy = bird.y - en.y
                val minDist = bird.radius + en.radius
                val dist = hypot(dx, dy)
                if (dist >= minDist) continue

                en.asleep = false
                wakeNearby(en.x, en.y, 130f)

                val nx = if (dist > 0.001f) dx / dist else 0f
                val ny = if (dist > 0.001f) dy / dist else -1f
                val pen = minDist - dist
                val totalInv = bird.invMass + en.invMass
                bird.x += nx * pen * (bird.invMass / totalInv)
                bird.y += ny * pen * (bird.invMass / totalInv)
                en.x -= nx * pen * (en.invMass / totalInv)
                en.y -= ny * pen * (en.invMass / totalInv)

                val rvx = bird.vx - en.vx
                val rvy = bird.vy - en.vy
                val velAlongNormal = rvx * nx + rvy * ny
                if (velAlongNormal > 0f) continue

                val impact = -velAlongNormal
                val j = -(1f + 0.28f) * velAlongNormal / totalInv
                bird.vx += nx * j * bird.invMass
                bird.vy += ny * j * bird.invMass
                en.vx -= nx * j * en.invMass
                en.vy -= ny * j * en.invMass

                if (!bird.hasCollided) {
                    bird.hasCollided = true
                    if (bird.type == BirdType.BLACK && !bird.abilityUsed) {
                        bird.abilityUsed = true
                        bird.fuseTimer = 0.55f
                    }
                    listener.onHudDirty()
                }
                damageEnemy(en, impact * bird.type.damageMultiplier * 0.34f + 16f)
            }
        }
    }

    private fun resolveBlockBlockCollisions() {
        val count = blocks.size
        for (i in 0 until count) {
            val a = blocks[i]
            if (!a.alive) continue
            for (j in i + 1 until count) {
                val b = blocks[j]
                if (!b.alive) continue
                if (a.isStatic && b.isStatic) continue
                if (a.asleep && b.asleep) continue

                val hit = aabbApproxVsAabb(a, b) ?: continue
                val (nx, ny, pen) = hit

                // Wake neighbor if hit hard or moving
                val relSpd = hypot(a.vx - b.vx, a.vy - b.vy)
                if (relSpd > 38f || pen > 1.8f) {
                    if (!a.isStatic) a.asleep = false
                    if (!b.isStatic) b.asleep = false
                }

                val totalInv = a.invMass + b.invMass
                if (totalInv <= 0f) continue

                val correction = (pen - 0.35f).coerceAtLeast(0f) * 0.65f / totalInv
                if (!a.isStatic) {
                    a.x -= nx * correction * a.invMass
                    a.y -= ny * correction * a.invMass
                }
                if (!b.isStatic) {
                    b.x += nx * correction * b.invMass
                    b.y += ny * correction * b.invMass
                }

                val rvx = b.vx - a.vx
                val rvy = b.vy - a.vy
                val velAlongNormal = rvx * nx + rvy * ny
                if (velAlongNormal > 0f) continue

                val impact = -velAlongNormal
                val rest = min(a.material.restitution, b.material.restitution)
                val impulse = -(1f + rest) * velAlongNormal / totalInv
                if (!a.isStatic) {
                    a.vx -= nx * impulse * a.invMass
                    a.vy -= ny * impulse * a.invMass
                }
                if (!b.isStatic) {
                    b.vx += nx * impulse * b.invMass
                    b.vy += ny * impulse * b.invMass
                }

                // Friction impulse
                val tx = -ny
                val ty = nx
                val vt = rvx * tx + rvy * ty
                val mu = (a.material.friction + b.material.friction) * 0.5f
                val jt = (-vt / totalInv).coerceIn(-impulse * mu, impulse * mu)
                if (!a.isStatic) {
                    a.vx -= tx * jt * a.invMass
                    a.vy -= ty * jt * a.invMass
                }
                if (!b.isStatic) {
                    b.vx += tx * jt * b.invMass
                    b.vy += ty * jt * b.invMass
                }

                if (impact > 115f) {
                    val dmg = impact * 0.14f
                    if (!a.isStatic) damageBlock(a, dmg)
                    if (!b.isStatic) damageBlock(b, dmg)
                }
            }
        }
    }

    private fun resolveEnemyBlockCollisions() {
        for (en in enemies) {
            if (!en.alive) continue
            for (blk in blocks) {
                if (!blk.alive) continue
                if (en.asleep && (blk.isStatic || blk.asleep)) continue
                val hit = circleVsObb(en.x, en.y, en.radius, blk) ?: continue
                val (nx, ny, pen) = hit
                val totalInv = en.invMass + blk.invMass
                en.x += nx * pen * (en.invMass / totalInv)
                en.y += ny * pen * (en.invMass / totalInv)
                if (!blk.isStatic) {
                    blk.x -= nx * pen * (blk.invMass / totalInv)
                    blk.y -= ny * pen * (blk.invMass / totalInv)
                }

                val rvx = en.vx - blk.vx
                val rvy = en.vy - blk.vy
                val velAlongNormal = rvx * nx + rvy * ny
                if (velAlongNormal > 0f) continue

                val impact = -velAlongNormal
                if (impact > 30f) en.asleep = false
                val j = -(1f + 0.16f) * velAlongNormal / totalInv
                en.vx += nx * j * en.invMass
                en.vy += ny * j * en.invMass
                if (!blk.isStatic) {
                    blk.vx -= nx * j * blk.invMass
                    blk.vy -= ny * j * blk.invMass
                }

                if (impact > 85f) {
                    val blockWeight = if (blk.isStatic) 1.6f else blk.mass.coerceIn(0.8f, 3.8f)
                    damageEnemy(en, impact * 0.18f * (0.65f + blockWeight * 0.25f))
                }
            }
        }
    }

    private fun resolveEnemyEnemyCollisions() {
        val count = enemies.size
        for (i in 0 until count) {
            val a = enemies[i]
            if (!a.alive) continue
            for (j in i + 1 until count) {
                val b = enemies[j]
                if (!b.alive) continue
                if (a.asleep && b.asleep) continue
                val dx = b.x - a.x
                val dy = b.y - a.y
                val minDist = a.radius + b.radius
                val dist = hypot(dx, dy)
                if (dist >= minDist) continue

                a.asleep = false
                b.asleep = false
                val nx = if (dist > 0.001f) dx / dist else 1f
                val ny = if (dist > 0.001f) dy / dist else 0f
                val pen = minDist - dist
                val totalInv = a.invMass + b.invMass
                a.x -= nx * pen * (a.invMass / totalInv)
                a.y -= ny * pen * (a.invMass / totalInv)
                b.x += nx * pen * (b.invMass / totalInv)
                b.y += ny * pen * (b.invMass / totalInv)

                val rvx = b.vx - a.vx
                val rvy = b.vy - a.vy
                val velAlongNormal = rvx * nx + rvy * ny
                if (velAlongNormal > 0f) continue
                val jImp = -(1f + 0.25f) * velAlongNormal / totalInv
                a.vx -= nx * jImp * a.invMass
                a.vy -= ny * jImp * a.invMass
                b.vx += nx * jImp * b.invMass
                b.vy += ny * jImp * b.invMass
            }
        }
    }

    private fun damageBlock(blk: BlockBody, amount: Float) {
        if (!blk.alive || blk.isStatic || amount <= 3f) return
        blk.hp -= amount
        if (blk.hp <= 0f) {
            destroyBlock(blk, silent = false)
        }
    }

    private fun destroyBlock(blk: BlockBody, silent: Boolean) {
        if (!blk.alive || blk.isStatic) return
        blk.alive = false
        wakeNearby(blk.x, blk.y, 180f)

        val pts = blk.material.scoreValue
        score += pts
        blockScoreTotal += pts

        if (!silent) {
            val color = when (blk.material) {
                MaterialType.WOOD -> 0xFFC87D44
                MaterialType.GLASS -> 0xFFA8ECFF
                MaterialType.STONE -> 0xFF90A4AE
                MaterialType.SOLID -> 0xFF546E7A
            }
            spawnBurst(blk.x, blk.y, 12, color, 1.0f, shape = 1)
            popups.add(FloatingPopup(blk.x, blk.y - 10f, "+$pts", 0xFFFFF8E1))
            playMaterialSound(blk.material)
        }
        listener.onHudDirty()
    }

    private fun damageEnemy(en: EnemyBody, amount: Float) {
        if (!en.alive || amount <= 2f) return
        en.hp -= amount
        if (en.hp <= 0f) {
            en.alive = false
            val pts = en.type.scoreValue
            score += pts
            enemyScoreTotal += pts
            screenShake = max(screenShake, if (en.type == EnemyType.KING) 12f else 6f)
            listener.onSound(AudioEngine.Sfx.ENEMY_POP)
            listener.onImpactHaptic(if (en.type == EnemyType.KING) 0.8f else 0.4f)
            spawnBurst(en.x, en.y, 18, 0xFF81E059, 1.25f)
            spawnBurst(en.x, en.y, 8, 0xFFFFFFFF, 0.8f, gravityScale = -0.15f)
            popups.add(FloatingPopup(en.x, en.y - 26f, "+$pts", 0xFFFFD54F))
            listener.onHudDirty()
        }
    }

    private fun playMaterialSound(mat: MaterialType) {
        if (soundCooldown > 0f) return
        soundCooldown = 0.08f
        val sfx = when (mat) {
            MaterialType.WOOD -> AudioEngine.Sfx.WOOD_HIT
            MaterialType.GLASS -> AudioEngine.Sfx.GLASS_BREAK
            MaterialType.STONE, MaterialType.SOLID -> AudioEngine.Sfx.STONE_HIT
        }
        listener.onSound(sfx)
    }

    private fun spawnBurst(
        x: Float,
        y: Float,
        count: Int,
        colorArgb: Long,
        speedScale: Float,
        gravityScale: Float = 0.85f,
        shape: Int = 0,
    ) {
        for (i in 0 until count) {
            val a = Random.nextFloat() * (Math.PI.toFloat() * 2f)
            val sp = (Random.nextFloat() * 260f + 70f) * speedScale
            particles.add(
                Particle(
                    x = x + (Random.nextFloat() - 0.5f) * 14f,
                    y = y + (Random.nextFloat() - 0.5f) * 14f,
                    vx = cos(a) * sp,
                    vy = sin(a) * sp - 90f,
                    size = Random.nextFloat() * 9f + 4f,
                    colorArgb = colorArgb,
                    maxLife = Random.nextFloat() * 0.45f + 0.35f,
                    rotation = Random.nextFloat() * 6.28f,
                    rotSpeed = (Random.nextFloat() - 0.5f) * 10f,
                    gravityScale = gravityScale,
                    shape = shape,
                ),
            )
        }
    }

    private fun updateParticles(dt: Float) {
        val pIt = particles.iterator()
        while (pIt.hasNext()) {
            val p = pIt.next()
            p.life += dt
            if (p.life >= p.maxLife) {
                pIt.remove()
                continue
            }
            p.vy += GRAVITY * p.gravityScale * dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.rotation += p.rotSpeed * dt
            p.alpha = (1f - p.life / p.maxLife).coerceIn(0f, 1f)
        }

        val sIt = shockwaves.iterator()
        while (sIt.hasNext()) {
            val s = sIt.next()
            s.life += dt
            if (s.life >= s.maxLife) {
                sIt.remove()
                continue
            }
            val t = s.life / s.maxLife
            s.radius = s.maxRadius * (1f - (1f - t) * (1f - t))
        }

        val popIt = popups.iterator()
        while (popIt.hasNext()) {
            val pop = popIt.next()
            pop.life += dt
            pop.y -= 48f * dt
            if (pop.life >= pop.maxLife) popIt.remove()
        }
    }

    private fun checkOutcome(dt: Float) {
        if (outcome != LevelOutcome.PLAYING) return

        // If a result is pending, give explosions/popups a moment to shine
        if (pendingOutcome != null) {
            outcomeDelay -= dt
            if (outcomeDelay <= 0f) {
                if (pendingOutcome == LevelOutcome.VICTORY) {
                    finalizeVictory()
                } else {
                    outcome = LevelOutcome.GAME_OVER
                    listener.onSound(AudioEngine.Sfx.GAME_OVER)
                    listener.onGameOver()
                    listener.onHudDirty()
                }
            }
            return
        }

        // Check victory first: all enemies eliminated!
        if (enemies.none { it.alive }) {
            pendingOutcome = LevelOutcome.VICTORY
            outcomeDelay = 0.85f
            return
        }

        val anyBirdAirborne = activeBirds.any { it.alive }
        val worldMoving = isWorldMoving()

        if (!anyBirdAirborne && slingBird == null && birdQueue.isNotEmpty()) {
            settleTimer += dt
            if (!worldMoving || settleTimer > 1.35f) {
                loadNextBirdIntoSling()
                settleTimer = 0f
                listener.onHudDirty()
            }
        } else if (!anyBirdAirborne && slingBird == null && birdQueue.isEmpty()) {
            settleTimer += dt
            if ((!worldMoving && settleTimer > 0.9f) || settleTimer > 2.2f) {
                pendingOutcome = LevelOutcome.GAME_OVER
                outcomeDelay = 0.35f
            }
        } else if (anyBirdAirborne && !worldMoving) {
            settleTimer += dt
            if (settleTimer > 1.9f && activeBirds.all { it.fuseTimer <= 0f }) {
                activeBirds.forEach { it.alive = false }
                settleTimer = 0f
            }
        } else {
            settleTimer = 0f
        }
    }

    private fun isWorldMoving(): Boolean {
        if (activeBirds.any { it.alive && hypot(it.vx, it.vy) > 48f }) return true
        if (blocks.any { it.alive && !it.isStatic && !it.asleep && hypot(it.vx, it.vy) > 36f }) return true
        if (enemies.any { it.alive && !it.asleep && hypot(it.vx, it.vy) > 34f }) return true
        return false
    }

    private fun finalizeVictory() {
        val unusedBirds = (if (slingBird != null) 1 else 0) + birdQueue.size
        birdBonusTotal = unusedBirds * 10000
        if (unusedBirds > 0) {
            score += birdBonusTotal
            popups.add(FloatingPopup(slingX + 40f, slingY - 50f, "+$birdBonusTotal BONUS!", 0xFFFFD54F))
        }
        val t = level.starThresholds
        val stars = when {
            score >= t[2] -> 3
            score >= t[1] -> 2
            else -> 1
        }
        outcome = LevelOutcome.VICTORY
        val summary = LevelResultSummary(
            levelId = level.id,
            levelName = level.name,
            stars = stars,
            score = score,
            enemyBonus = enemyScoreTotal,
            blockBonus = blockScoreTotal,
            birdBonus = birdBonusTotal,
            isNewBest = false, // Updated by ViewModel after saving
            hasNextLevel = level.id < 100,
        )
        resultSummary = summary
        listener.onSound(AudioEngine.Sfx.VICTORY)
        listener.onVictory(summary)
        listener.onHudDirty()
    }

    private data class Contact(val nx: Float, val ny: Float, val pen: Float)

    private fun circleVsObb(cx: Float, cy: Float, r: Float, blk: BlockBody): Contact? {
        val cosA = cos(-blk.angle)
        val sinA = sin(-blk.angle)
        val relX = cx - blk.x
        val relY = cy - blk.y
        val localX = relX * cosA - relY * sinA
        val localY = relX * sinA + relY * cosA

        val clampedX = localX.coerceIn(-blk.hw, blk.hw)
        val clampedY = localY.coerceIn(-blk.hh, blk.hh)
        var dx = localX - clampedX
        var dy = localY - clampedY
        val distSq = dx * dx + dy * dy
        if (distSq >= r * r) return null

        val dist = kotlin.math.sqrt(distSq)
        val lnx: Float
        val lny: Float
        val pen: Float
        if (dist > 0.0001f) {
            lnx = dx / dist
            lny = dy / dist
            pen = r - dist
        } else {
            // Center inside box: push along shallowest axis
            val penX = blk.hw - abs(localX)
            val penY = blk.hh - abs(localY)
            if (penX < penY) {
                lnx = if (localX >= 0f) 1f else -1f
                lny = 0f
                pen = penX + r
            } else {
                lnx = 0f
                lny = if (localY >= 0f) 1f else -1f
                pen = penY + r
            }
        }

        // Rotate normal back to world space
        val cosW = cos(blk.angle)
        val sinW = sin(blk.angle)
        val wx = lnx * cosW - lny * sinW
        val wy = lnx * sinW + lny * cosW
        return Contact(wx, wy, pen)
    }

    private fun aabbApproxVsAabb(a: BlockBody, b: BlockBody): Contact? {
        val ahw = abs(cos(a.angle)) * a.hw + abs(sin(a.angle)) * a.hh
        val ahh = abs(sin(a.angle)) * a.hw + abs(cos(a.angle)) * a.hh
        val bhw = abs(cos(b.angle)) * b.hw + abs(sin(b.angle)) * b.hh
        val bhh = abs(sin(b.angle)) * b.hw + abs(cos(b.angle)) * b.hh

        val dx = b.x - a.x
        val px = (ahw + bhw) - abs(dx)
        if (px <= 0f) return null
        val dy = b.y - a.y
        val py = (ahh + bhh) - abs(dy)
        if (py <= 0f) return null

        return if (px < py) {
            Contact(if (dx < 0f) -1f else 1f, 0f, px)
        } else {
            Contact(0f, if (dy < 0f) -1f else 1f, py)
        }
    }

    private fun normalizeAngle(angle: Float): Float {
        var a = angle % (Math.PI.toFloat() * 2f)
        if (a > Math.PI.toFloat()) a -= Math.PI.toFloat() * 2f
        if (a < -Math.PI.toFloat()) a += Math.PI.toFloat() * 2f
        return a
    }

    companion object {
        const val GRAVITY = 880f
        const val LAUNCH_SCALE = 7.45f
        const val MAX_PULL = 132f
    }
}
