package com.example.game

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import com.example.data.BirdType
import com.example.data.EnemyType
import com.example.data.MaterialType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class ThemePalette(
    val skyTop: Color,
    val skyBottom: Color,
    val sunColor: Color,
    val farHill: Color,
    val nearHill: Color,
    val groundTop: Color,
    val groundSoil: Color,
    val cloudColor: Color = Color.White,
)

fun themePaletteFor(theme: String): ThemePalette = when (theme) {
    "sunny_valley" -> ThemePalette(
        Color(0xFF29B6F6), Color(0xFFD9F7FF), Color(0xFFFFEE58),
        Color(0xFF81C784), Color(0xFF4CAF50), Color(0xFF66BB6A), Color(0xFF6D4C41),
    )
    "sunset_hills" -> ThemePalette(
        Color(0xFFEF6C00), Color(0xFFFFE0B2), Color(0xFFFFD54F),
        Color(0xFFBA68C8), Color(0xFF8E5242), Color(0xFF8BC34A), Color(0xFF5D4037),
    )
    "canyon" -> ThemePalette(
        Color(0xFF4FC3F7), Color(0xFFFFF3E0), Color(0xFFFFCA28),
        Color(0xFFD48B62), Color(0xFFB5623A), Color(0xFF7CB342), Color(0xFF79482C),
    )
    "alpine" -> ThemePalette(
        Color(0xFF1976D2), Color(0xFFE3F2FD), Color(0xFFFFF9C4),
        Color(0xFF90A4AE), Color(0xFF607D8B), Color(0xFF80CBC4), Color(0xFF455A64),
    )
    "autumn" -> ThemePalette(
        Color(0xFF3949AB), Color(0xFFFFCCBC), Color(0xFFFFB74D),
        Color(0xFFD87C38), Color(0xFFA3501E), Color(0xFF9CCC65), Color(0xFF4E342E),
    )
    "twilight" -> ThemePalette(
        Color(0xFF283593), Color(0xFFF48FB1), Color(0xFFFFE082),
        Color(0xFF5C6BC0), Color(0xFF3949AB), Color(0xFF558B2F), Color(0xFF3E2723),
    )
    "highland" -> ThemePalette(
        Color(0xFF0288D1), Color(0xFFE0F7FA), Color(0xFFFFF59D),
        Color(0xFF548A72), Color(0xFF3A7058), Color(0xFF43A047), Color(0xFF4E342E),
    )
    "volcano_edge" -> ThemePalette(
        Color(0xFF4A148C), Color(0xFFFFAB91), Color(0xFFFF8F00),
        Color(0xFF6D4C41), Color(0xFF4E342E), Color(0xFF689F38), Color(0xFF3E2723),
    )
    "royal_sunset" -> ThemePalette(
        Color(0xFF512DA8), Color(0xFFFFE082), Color(0xFFFFCA28),
        Color(0xFF7E57C2), Color(0xFF455A64), Color(0xFF66BB6A), Color(0xFF4A2E1A),
    )
    else -> ThemePalette(
        Color(0xFF1EA1F2), Color(0xFFCFF2FF), Color(0xFFFFEA5F),
        Color(0xFF7AD078), Color(0xFF47B349), Color(0xFF52C249), Color(0xFF6D3E1E),
    )
}

object GameRenderer {

    private val popupPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val popupStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        style = Paint.Style.STROKE
        strokeWidth = 6f
        color = android.graphics.Color.rgb(58, 31, 14)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    fun DrawScope.renderWorld(
        world: PhysicsWorld,
        showTrajectory: Boolean,
        scale: Float,
        offsetX: Float,
        offsetY: Float,
    ) {
        val palette = themePaletteFor(world.level.theme)

        // Full-bleed sky gradient across entire physical screen
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(palette.skyTop, palette.skyBottom),
            ),
            size = size,
        )

        val shakeX = if (world.screenShake > 0.2f) {
            sin(world.elapsedTime * 75f) * world.screenShake
        } else {
            0f
        }
        val shakeY = if (world.screenShake > 0.2f) {
            cos(world.elapsedTime * 68f) * world.screenShake * 0.7f
        } else {
            0f
        }

        val ctx = drawContext.canvas
        ctx.save()
        ctx.translate(offsetX + shakeX * scale, offsetY + shakeY * scale)
        ctx.scale(scale, scale)

        // Backdrop scenery in world space
        drawScenery(world, palette)

        // Back sling fork
        drawSlingshotBack(world)

        // Trajectory arc while dragging
        if (showTrajectory && world.isDragging && world.slingBird != null) {
            drawTrajectoryPreview(world)
        }

        // Next waiting birds hopping near slingshot
        drawWaitingBirds(world)

        // Destructible & solid blocks
        for (blk in world.blocks) {
            if (blk.alive) drawBlock(blk)
        }

        // Enemies
        for (en in world.enemies) {
            if (en.alive) drawEnemy(en, world.elapsedTime)
        }

        // Active flight trails + birds
        for (bird in world.activeBirds) {
            if (!bird.alive) continue
            drawTrail(bird)
            drawBird(bird.x, bird.y, bird.radius, bird.type, bird.angle, world.elapsedTime, bird.fuseTimer > 0f)
        }

        // Bird currently loaded in slingshot + elastic bands
        val loaded = world.slingBird
        if (loaded != null) {
            drawElasticBandBack(world, loaded)
            drawBird(loaded.x, loaded.y, loaded.radius, loaded.type, 0f, world.elapsedTime, false)
            drawElasticBandFront(world, loaded)
        } else {
            drawElasticIdle(world)
        }

        // Front slingshot prong
        drawSlingshotFront(world)

        // Shockwave rings
        for (sw in world.shockwaves) {
            val alpha = (1f - sw.life / sw.maxLife).coerceIn(0f, 1f)
            drawCircle(
                color = Color(sw.colorArgb).copy(alpha = alpha * 0.75f),
                radius = sw.radius,
                center = Offset(sw.x, sw.y),
                style = Stroke(width = 10f * alpha + 2f),
            )
        }

        // Particles
        for (p in world.particles) {
            rotate(degrees = p.rotation * 57.3f, pivot = Offset(p.x, p.y)) {
                val c = Color(p.colorArgb).copy(alpha = p.alpha)
                when (p.shape) {
                    1 -> drawRect(
                        color = c,
                        topLeft = Offset(p.x - p.size * 0.7f, p.y - p.size * 0.35f),
                        size = Size(p.size * 1.4f, p.size * 0.7f),
                    )
                    2 -> drawStarMini(Offset(p.x, p.y), p.size * 0.9f, c)
                    else -> drawCircle(color = c, radius = p.size * 0.55f, center = Offset(p.x, p.y))
                }
            }
        }

        // Floating score popups
        for (pop in world.popups) {
            val alpha = (1f - pop.life / pop.maxLife).coerceIn(0f, 1f)
            val textSize = if (pop.text.contains("!") || pop.text.contains("BONUS")) 32f else 24f
            popupPaint.textSize = textSize
            popupStrokePaint.textSize = textSize
            popupPaint.color = pop.colorArgb.toInt()
            popupPaint.alpha = (alpha * 255).toInt()
            popupStrokePaint.alpha = (alpha * 230).toInt()
            drawContext.canvas.nativeCanvas.drawText(pop.text, pop.x, pop.y, popupStrokePaint)
            drawContext.canvas.nativeCanvas.drawText(pop.text, pop.x, pop.y, popupPaint)
        }

        ctx.restore()
    }

    private fun DrawScope.drawScenery(world: PhysicsWorld, palette: ThemePalette) {
        val w = world.worldWidth
        val g = world.groundY

        // Glowing sun with soft halo
        val sunCenter = Offset(1320f, 132f)
        drawCircle(color = palette.sunColor.copy(alpha = 0.22f), radius = 108f, center = sunCenter)
        drawCircle(color = palette.sunColor.copy(alpha = 0.38f), radius = 78f, center = sunCenter)
        drawCircle(color = palette.sunColor, radius = 52f, center = sunCenter)

        // Drifting cartoon clouds
        val drift = (world.elapsedTime * 11f) % (w + 400f)
        drawCloud(((260f + drift * 0.55f) % (w + 300f)) - 150f, 118f, 1.0f, palette.cloudColor)
        drawCloud(((790f + drift * 0.38f) % (w + 300f)) - 150f, 92f, 1.25f, palette.cloudColor)
        drawCloud(((1260f + drift * 0.45f) % (w + 300f)) - 150f, 195f, 0.85f, palette.cloudColor)

        // Distant rolling hills
        val farPath = Path().apply {
            moveTo(-200f, g)
            quadraticTo(180f, g - 190f, 520f, g - 75f)
            quadraticTo(900f, g - 230f, 1280f, g - 85f)
            quadraticTo(1560f, g - 190f, w + 250f, g)
            close()
        }
        drawPath(farPath, color = palette.farHill.copy(alpha = 0.72f))

        // Near rolling hills
        val nearPath = Path().apply {
            moveTo(-200f, g)
            quadraticTo(220f, g - 115f, 640f, g - 24f)
            quadraticTo(1060f, g - 140f, 1480f, g - 20f)
            quadraticTo(1660f, g - 90f, w + 250f, g)
            close()
        }
        drawPath(nearPath, color = palette.nearHill)

        // Subtle rustic wooden fence behind slingshot
        val fenceColor = Color(0xFF8C5A34)
        for (i in 0..4) {
            val fx = 72f + i * 54f
            drawRoundRect(
                color = fenceColor,
                topLeft = Offset(fx, g - 48f),
                size = Size(12f, 52f),
                cornerRadius = CornerRadius(4f, 4f),
            )
        }
        drawRect(color = Color(0xFFA06A3E), topLeft = Offset(66f, g - 38f), size = Size(238f, 8f))
        drawRect(color = Color(0xFFA06A3E), topLeft = Offset(66f, g - 21f), size = Size(238f, 8f))

        // Little cartoon bushes on horizon
        drawBush(410f, g, 1.0f, Color(0xFF2E9A38))
        drawBush(730f, g, 0.85f, Color(0xFF33A33D))
        drawBush(1490f, g, 1.1f, Color(0xFF2C8F35))

        // Ground soil base + lush grass cap
        drawRect(
            color = palette.groundSoil,
            topLeft = Offset(-300f, g),
            size = Size(w + 600f, 400f),
        )
        // Subtle soil pebble dots
        for (i in 0..18) {
            val px = i * 95f - 60f
            val py = g + 42f + (i % 3) * 26f
            drawCircle(color = Color.Black.copy(alpha = 0.14f), radius = 6f + (i % 2) * 3f, center = Offset(px, py))
        }
        // Bright grass top strip
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(palette.groundTop, palette.groundTop.copy(alpha = 0.85f)),
                startY = g - 4f,
                endY = g + 22f,
            ),
            topLeft = Offset(-300f, g - 4f),
            size = Size(w + 600f, 26f),
        )
        drawLine(
            color = Color(0xFF236625),
            start = Offset(-300f, g + 22f),
            end = Offset(w + 300f, g + 22f),
            strokeWidth = 4f,
        )
        // Grass tufts & tiny flowers
        for (i in 0..22) {
            val gx = i * 82f + 18f
            drawLine(
                color = palette.groundTop,
                start = Offset(gx, g - 2f),
                end = Offset(gx - 6f, g - 12f),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = palette.groundTop,
                start = Offset(gx + 5f, g - 2f),
                end = Offset(gx + 10f, g - 11f),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round,
            )
        }
    }

    private fun DrawScope.drawCloud(cx: Float, cy: Float, scale: Float, color: Color) {
        val c = color.copy(alpha = 0.92f)
        drawCircle(c, 28f * scale, Offset(cx - 28f * scale, cy))
        drawCircle(c, 36f * scale, Offset(cx, cy - 12f * scale))
        drawCircle(c, 30f * scale, Offset(cx + 32f * scale, cy))
        drawRoundRect(
            color = c,
            topLeft = Offset(cx - 52f * scale, cy - 2f * scale),
            size = Size(106f * scale, 28f * scale),
            cornerRadius = CornerRadius(14f * scale, 14f * scale),
        )
    }

    private fun DrawScope.drawBush(cx: Float, groundY: Float, s: Float, color: Color) {
        drawCircle(color, 24f * s, Offset(cx - 22f * s, groundY - 8f * s))
        drawCircle(color, 30f * s, Offset(cx, groundY - 14f * s))
        drawCircle(color, 22f * s, Offset(cx + 24f * s, groundY - 7f * s))
    }

    private fun DrawScope.drawSlingshotBack(world: PhysicsWorld) {
        val sx = world.slingX
        val sy = world.slingY
        val g = world.groundY

        // Mound base shadow
        drawOval(
            color = Color.Black.copy(alpha = 0.18f),
            topLeft = Offset(sx - 38f, g - 10f),
            size = Size(76f, 20f),
        )
        // Trunk
        drawRoundRect(
            color = Color(0xFF7B431E),
            topLeft = Offset(sx - 12f, sy + 36f),
            size = Size(24f, g - sy - 32f),
            cornerRadius = CornerRadius(8f, 8f),
        )
        // Back fork prong (slightly darker)
        val backPath = Path().apply {
            moveTo(sx + 2f, sy + 44f)
            lineTo(sx + 20f, sy - 16f)
            lineTo(sx + 34f, sy - 12f)
            lineTo(sx + 14f, sy + 52f)
            close()
        }
        drawPath(backPath, color = Color(0xFF6B3817))
        drawPath(backPath, color = Color(0xFF3E1F0B), style = Stroke(width = 3f))
    }

    private fun DrawScope.drawSlingshotFront(world: PhysicsWorld) {
        val sx = world.slingX
        val sy = world.slingY
        // Front fork prong
        val frontPath = Path().apply {
            moveTo(sx - 14f, sy + 52f)
            lineTo(sx - 30f, sy - 12f)
            lineTo(sx - 14f, sy - 17f)
            lineTo(sx + 4f, sy + 46f)
            close()
        }
        drawPath(frontPath, color = Color(0xFF9C592B))
        drawPath(frontPath, color = Color(0xFF3E1F0B), style = Stroke(width = 3f))
        // Decorative leather wrap on base
        drawRoundRect(
            color = Color(0xFF5A2E11),
            topLeft = Offset(sx - 14f, sy + 46f),
            size = Size(28f, 16f),
            cornerRadius = CornerRadius(5f, 5f),
        )
    }

    private fun DrawScope.drawElasticBandBack(world: PhysicsWorld, bird: BirdBody) {
        val anchor = Offset(world.slingX + 24f, world.slingY - 8f)
        drawLine(
            color = Color(0xFF3D1E0B),
            start = anchor,
            end = Offset(bird.x, bird.y),
            strokeWidth = 9f,
            cap = StrokeCap.Round,
        )
    }

    private fun DrawScope.drawElasticBandFront(world: PhysicsWorld, bird: BirdBody) {
        val anchor = Offset(world.slingX - 20f, world.slingY - 10f)
        drawLine(
            color = Color(0xFF572B10),
            start = anchor,
            end = Offset(bird.x, bird.y),
            strokeWidth = 10f,
            cap = StrokeCap.Round,
        )
        // Small leather pouch behind bird when pulling
        if (world.isDragging) {
            drawCircle(
                color = Color(0xFF4A250E),
                radius = 12f,
                center = Offset(bird.x - 4f, bird.y + 4f),
            )
        }
    }

    private fun DrawScope.drawElasticIdle(world: PhysicsWorld) {
        val a = Offset(world.slingX - 20f, world.slingY - 10f)
        val b = Offset(world.slingX + 24f, world.slingY - 8f)
        drawLine(color = Color(0xFF4A250E), start = a, end = b, strokeWidth = 6f, cap = StrokeCap.Round)
    }

    private fun DrawScope.drawTrajectoryPreview(world: PhysicsWorld) {
        val bird = world.slingBird ?: return
        val vel = world.getLaunchVelocity()
        val dots = 18
        for (i in 1..dots) {
            val t = i * 0.068f
            val px = bird.x + vel.x * t
            val py = bird.y + vel.y * t + 0.5f * PhysicsWorld.GRAVITY * t * t
            if (py > world.groundY) break
            val alpha = (1f - i / (dots + 3f)).coerceIn(0.18f, 0.92f)
            val rad = (7.5f - i * 0.22f).coerceAtLeast(3.2f)
            drawCircle(
                color = Color(0xFF3E1F0B).copy(alpha = alpha * 0.4f),
                radius = rad + 1.8f,
                center = Offset(px, py),
            )
            drawCircle(
                color = Color.White.copy(alpha = alpha),
                radius = rad,
                center = Offset(px, py),
            )
        }
    }

    private fun DrawScope.drawWaitingBirds(world: PhysicsWorld) {
        val maxVisible = minOf(4, world.birdQueue.size)
        for (i in 0 until maxVisible) {
            val type = world.birdQueue[i]
            val bx = world.slingX - 66f - i * 48f
            val hop = kotlin.math.abs(sin(world.elapsedTime * 3.2f + i * 1.1f)) * 9f
            val by = world.groundY - type.radius - hop
            drawOval(
                color = Color.Black.copy(alpha = 0.16f),
                topLeft = Offset(bx - 16f, world.groundY - 6f),
                size = Size(32f, 10f),
            )
            drawBird(bx, by, type.radius * 0.88f, type, 0f, world.elapsedTime, false)
        }
    }

    private fun DrawScope.drawTrail(bird: BirdBody) {
        val count = bird.trail.size
        for (i in 0 until count) {
            val pt = bird.trail[i]
            val ratio = (i + 1).toFloat() / count.coerceAtLeast(1)
            val trailColor = if (bird.type == BirdType.YELLOW && bird.abilityUsed) {
                Color(0xFFFFEE58).copy(alpha = ratio * 0.65f)
            } else {
                Color.White.copy(alpha = ratio * 0.6f)
            }
            drawCircle(color = trailColor, radius = 3.5f + ratio * 4.5f, center = Offset(pt.x, pt.y))
        }
    }

    private fun DrawScope.drawBlock(blk: BlockBody) {
        rotate(degrees = blk.angle * 57.2958f, pivot = Offset(blk.x, blk.y)) {
            val tl = Offset(blk.x - blk.hw, blk.y - blk.hh)
            val sz = Size(blk.w, blk.h)
            val radius = CornerRadius(4f, 4f)

            when (blk.material) {
                MaterialType.WOOD -> {
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFFD68D4A), Color(0xFFAC642C)),
                            start = tl,
                            end = Offset(tl.x + sz.width, tl.y + sz.height),
                        ),
                        topLeft = tl,
                        size = sz,
                        cornerRadius = radius,
                    )
                    // Wood grain lines
                    drawLine(
                        color = Color(0xFF83481B).copy(alpha = 0.5f),
                        start = Offset(tl.x + 6f, tl.y + sz.height * 0.35f),
                        end = Offset(tl.x + sz.width - 6f, tl.y + sz.height * 0.35f),
                        strokeWidth = 2f,
                    )
                    drawLine(
                        color = Color(0xFF83481B).copy(alpha = 0.4f),
                        start = Offset(tl.x + 6f, tl.y + sz.height * 0.68f),
                        end = Offset(tl.x + sz.width - 6f, tl.y + sz.height * 0.68f),
                        strokeWidth = 2f,
                    )
                    drawRoundRect(
                        color = Color(0xFF5D3114),
                        topLeft = tl,
                        size = sz,
                        cornerRadius = radius,
                        style = Stroke(width = 3f),
                    )
                }

                MaterialType.GLASS -> {
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFFDDF8FF).copy(alpha = 0.85f),
                                Color(0xFF7AD7F5).copy(alpha = 0.78f),
                            ),
                            start = tl,
                            end = Offset(tl.x + sz.width, tl.y + sz.height),
                        ),
                        topLeft = tl,
                        size = sz,
                        cornerRadius = radius,
                    )
                    // Crisp specular diagonal shine
                    drawLine(
                        color = Color.White.copy(alpha = 0.78f),
                        start = Offset(tl.x + 6f, tl.y + 6f),
                        end = Offset(tl.x + minOf(sz.width - 6f, 24f), tl.y + minOf(sz.height - 6f, 24f)),
                        strokeWidth = 4f,
                        cap = StrokeCap.Round,
                    )
                    drawRoundRect(
                        color = Color(0xFF2887B8),
                        topLeft = tl,
                        size = sz,
                        cornerRadius = radius,
                        style = Stroke(width = 2.6f),
                    )
                }

                MaterialType.STONE -> {
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFFAAB8C2), Color(0xFF73828C)),
                            start = tl,
                            end = Offset(tl.x + sz.width, tl.y + sz.height),
                        ),
                        topLeft = tl,
                        size = sz,
                        cornerRadius = radius,
                    )
                    // Bevel highlight
                    drawLine(
                        color = Color.White.copy(alpha = 0.35f),
                        start = Offset(tl.x + 4f, tl.y + 4f),
                        end = Offset(tl.x + sz.width - 4f, tl.y + 4f),
                        strokeWidth = 3f,
                    )
                    drawRoundRect(
                        color = Color(0xFF3E4A52),
                        topLeft = tl,
                        size = sz,
                        cornerRadius = radius,
                        style = Stroke(width = 3.2f),
                    )
                }

                MaterialType.SOLID -> {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFF546E7A), Color(0xFF37474F)),
                            startY = tl.y,
                            endY = tl.y + sz.height,
                        ),
                        topLeft = tl,
                        size = sz,
                        cornerRadius = CornerRadius(6f, 6f),
                    )
                    // Grass cap on solid terrain ledge!
                    drawRoundRect(
                        color = Color(0xFF52C249),
                        topLeft = Offset(tl.x - 2f, tl.y - 2f),
                        size = Size(sz.width + 4f, 12f),
                        cornerRadius = CornerRadius(5f, 5f),
                    )
                    drawRoundRect(
                        color = Color(0xFF212C32),
                        topLeft = tl,
                        size = sz,
                        cornerRadius = CornerRadius(6f, 6f),
                        style = Stroke(width = 3.5f),
                    )
                }
            }

            // Crack overlay when damaged
            val dmg = blk.damageRatio
            if (dmg > 0.25f) {
                val crackColor = if (blk.material == MaterialType.GLASS) {
                    Color.White.copy(alpha = 0.9f)
                } else {
                    Color(0xFF2B1A10).copy(alpha = 0.78f)
                }
                val crackPath = Path().apply {
                    moveTo(blk.x - blk.hw * 0.2f, blk.y - blk.hh * 0.6f)
                    lineTo(blk.x + blk.hw * 0.1f, blk.y - blk.hh * 0.1f)
                    lineTo(blk.x - blk.hw * 0.35f, blk.y + blk.hh * 0.25f)
                    if (dmg > 0.55f) {
                        moveTo(blk.x + blk.hw * 0.1f, blk.y - blk.hh * 0.1f)
                        lineTo(blk.x + blk.hw * 0.45f, blk.y + blk.hh * 0.55f)
                    }
                }
                drawPath(crackPath, color = crackColor, style = Stroke(width = 2.6f, cap = StrokeCap.Round))
            }
        }
    }

    private fun DrawScope.drawBird(
        cx: Float,
        cy: Float,
        r: Float,
        type: BirdType,
        angle: Float,
        time: Float,
        sizzling: Boolean,
    ) {
        rotate(degrees = angle * 57.2958f, pivot = Offset(cx, cy)) {
            val bodyColor = when (type) {
                BirdType.RED -> Color(0xFFE53935)
                BirdType.YELLOW -> Color(0xFFFFCA28)
                BirdType.BLUE -> Color(0xFF29B6F6)
                BirdType.BLACK -> Color(0xFF37474F)
            }
            val bellyColor = when (type) {
                BirdType.RED -> Color(0xFFFFCDD2)
                BirdType.YELLOW -> Color(0xFFFFF8E1)
                BirdType.BLUE -> Color(0xFFE1F5FE)
                BirdType.BLACK -> Color(0xFF546E7A)
            }

            // Tail feathers
            drawLine(
                color = Color(0xFF231815),
                start = Offset(cx - r * 0.85f, cy + 2f),
                end = Offset(cx - r * 1.3f, cy - 6f),
                strokeWidth = 6f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = Color(0xFF231815),
                start = Offset(cx - r * 0.85f, cy + 4f),
                end = Offset(cx - r * 1.25f, cy + 10f),
                strokeWidth = 5f,
                cap = StrokeCap.Round,
            )

            // Black bird sizzling fuse
            if (type == BirdType.BLACK) {
                drawLine(
                    color = Color(0xFF8D6E63),
                    start = Offset(cx, cy - r * 0.9f),
                    end = Offset(cx + 6f, cy - r * 1.4f),
                    strokeWidth = 4.5f,
                    cap = StrokeCap.Round,
                )
                val sparkR = if (sizzling) 9f + sin(time * 38f) * 4f else 5.5f
                drawCircle(
                    color = if (sizzling) Color(0xFFFF3D00) else Color(0xFFFFC107),
                    radius = sparkR,
                    center = Offset(cx + 8f, cy - r * 1.44f),
                )
            }

            // Body shape: triangular dart for yellow, round plump for others!
            if (type == BirdType.YELLOW) {
                val tri = Path().apply {
                    moveTo(cx + r * 0.1f, cy - r * 1.15f)
                    lineTo(cx + r * 1.18f, cy + r * 0.85f)
                    lineTo(cx - r * 1.05f, cy + r * 0.85f)
                    close()
                }
                drawPath(tri, color = bodyColor)
                drawPath(tri, color = Color(0xFF3E1F0B), style = Stroke(width = 3.2f))
            } else {
                drawCircle(color = bodyColor, radius = r, center = Offset(cx, cy))
                // Soft belly highlight
                drawOval(
                    color = bellyColor.copy(alpha = 0.72f),
                    topLeft = Offset(cx - r * 0.55f, cy + r * 0.18f),
                    size = Size(r * 1.15f, r * 0.72f),
                )
                // Gloss spot
                drawCircle(
                    color = Color.White.copy(alpha = 0.25f),
                    radius = r * 0.26f,
                    center = Offset(cx - r * 0.35f, cy - r * 0.42f),
                )
                // Dark cartoon outline
                drawCircle(
                    color = Color(0xFF2B1810),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = 3.2f),
                )
            }

            // Crest feather
            drawOval(
                color = bodyColor,
                topLeft = Offset(cx - 5f, cy - r * 1.24f),
                size = Size(10f, r * 0.42f),
            )

            // Eyes
            val eyeY = cy - r * 0.15f
            drawCircle(Color.White, r * 0.26f, Offset(cx + r * 0.14f, eyeY))
            drawCircle(Color.White, r * 0.24f, Offset(cx + r * 0.52f, eyeY))
            drawCircle(Color(0xFF1F1612), r * 0.11f, Offset(cx + r * 0.22f, eyeY))
            drawCircle(Color(0xFF1F1612), r * 0.10f, Offset(cx + r * 0.58f, eyeY))

            // Determined eyebrows
            drawLine(
                color = Color(0xFF231815),
                start = Offset(cx - r * 0.08f, eyeY - r * 0.32f),
                end = Offset(cx + r * 0.38f, eyeY - r * 0.16f),
                strokeWidth = 4.2f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = Color(0xFF231815),
                start = Offset(cx + r * 0.72f, eyeY - r * 0.30f),
                end = Offset(cx + r * 0.34f, eyeY - r * 0.16f),
                strokeWidth = 4.2f,
                cap = StrokeCap.Round,
            )

            // Orange beak
            val beak = Path().apply {
                moveTo(cx + r * 0.32f, cy + r * 0.05f)
                lineTo(cx + r * 1.12f, cy + r * 0.24f)
                lineTo(cx + r * 0.32f, cy + r * 0.44f)
                close()
            }
            drawPath(beak, color = Color(0xFFFF9800))
            drawPath(beak, color = Color(0xFF3E1F0B), style = Stroke(width = 2.4f))
        }
    }

    private fun DrawScope.drawEnemy(en: EnemyBody, time: Float) {
        val r = en.radius
        val cx = en.x
        val cy = en.y
        val wobble = sin(time * 2.5f + en.id) * 2.2f

        rotate(degrees = en.angle * 57.2958f + wobble, pivot = Offset(cx, cy)) {
            // Little ears
            drawCircle(Color(0xFF69C741), r * 0.28f, Offset(cx - r * 0.58f, cy - r * 0.78f))
            drawCircle(Color(0xFF2C5E1A), r * 0.28f, Offset(cx - r * 0.58f, cy - r * 0.78f), style = Stroke(2.5f))
            drawCircle(Color(0xFF69C741), r * 0.28f, Offset(cx + r * 0.58f, cy - r * 0.78f))
            drawCircle(Color(0xFF2C5E1A), r * 0.28f, Offset(cx + r * 0.58f, cy - r * 0.78f), style = Stroke(2.5f))

            // Main green cartoon body
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF9DF06E), Color(0xFF5FB836)),
                    center = Offset(cx - r * 0.25f, cy - r * 0.3f),
                    radius = r * 1.4f,
                ),
                radius = r,
                center = Offset(cx, cy),
            )
            drawCircle(color = Color(0xFF2C5E1A), radius = r, center = Offset(cx, cy), style = Stroke(3.2f))

            // Cheeky snout
            drawOval(
                color = Color(0xFFBFF796),
                topLeft = Offset(cx - r * 0.34f, cy - r * 0.04f),
                size = Size(r * 0.68f, r * 0.44f),
            )
            drawOval(
                color = Color(0xFF2C5E1A),
                topLeft = Offset(cx - r * 0.34f, cy - r * 0.04f),
                size = Size(r * 0.68f, r * 0.44f),
                style = Stroke(2.2f),
            )
            drawOval(Color(0xFF2C5E1A), Offset(cx - r * 0.17f, cy + r * 0.09f), Size(r * 0.11f, r * 0.16f))
            drawOval(Color(0xFF2C5E1A), Offset(cx + r * 0.06f, cy + r * 0.09f), Size(r * 0.11f, r * 0.16f))

            // Eyes (blink or worried when hurt!)
            val blinking = en.blinkTimer < 0f
            val eyeY = cy - r * 0.24f
            if (blinking) {
                drawLine(Color(0xFF233B16), Offset(cx - r * 0.56f, eyeY), Offset(cx - r * 0.22f, eyeY), 3f)
                drawLine(Color(0xFF233B16), Offset(cx + r * 0.22f, eyeY), Offset(cx + r * 0.56f, eyeY), 3f)
            } else {
                drawCircle(Color.White, r * 0.22f, Offset(cx - r * 0.42f, eyeY))
                drawCircle(Color.White, r * 0.22f, Offset(cx + r * 0.42f, eyeY))
                drawCircle(Color(0xFF1F2B1A), r * 0.09f, Offset(cx - r * 0.38f, eyeY))
                drawCircle(Color(0xFF1F2B1A), r * 0.09f, Offset(cx + r * 0.38f, eyeY))
                if (en.damageRatio > 0.3f) {
                    // Bandage cross when hurt!
                    drawLine(Color.White, Offset(cx - r * 0.22f, cy + r * 0.5f), Offset(cx + r * 0.22f, cy + r * 0.7f), 5f)
                }
            }

            // Helmet or King Crown!
            when (en.type) {
                EnemyType.HELMET -> {
                    drawArc(
                        color = Color(0xFF78909C),
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(cx - r * 0.92f, cy - r * 1.1f),
                        size = Size(r * 1.84f, r * 1.1f),
                    )
                    drawArc(
                        color = Color(0xFF37474F),
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(cx - r * 0.92f, cy - r * 1.1f),
                        size = Size(r * 1.84f, r * 1.1f),
                        style = Stroke(3f),
                    )
                }

                EnemyType.KING -> {
                    val crown = Path().apply {
                        moveTo(cx - r * 0.62f, cy - r * 0.78f)
                        lineTo(cx - r * 0.74f, cy - r * 1.45f)
                        lineTo(cx - r * 0.28f, cy - r * 1.08f)
                        lineTo(cx, cy - r * 1.56f)
                        lineTo(cx + r * 0.28f, cy - r * 1.08f)
                        lineTo(cx + r * 0.74f, cy - r * 1.45f)
                        lineTo(cx + r * 0.62f, cy - r * 0.78f)
                        close()
                    }
                    drawPath(crown, color = Color(0xFFFFD54F))
                    drawPath(crown, color = Color(0xFF8C5800), style = Stroke(3f))
                    drawCircle(Color(0xFFE53935), 5f, Offset(cx, cy - r * 1.02f))
                }

                EnemyType.NORMAL -> Unit
            }

            // Tiny HP bar when damaged
            if (en.hp < en.maxHp) {
                val bw = r * 1.6f
                val pct = (en.hp / en.maxHp).coerceIn(0f, 1f)
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.55f),
                    topLeft = Offset(cx - bw / 2f, cy - r - 18f),
                    size = Size(bw, 7f),
                    cornerRadius = CornerRadius(3f, 3f),
                )
                drawRoundRect(
                    color = if (pct > 0.45f) Color(0xFF8BC34A) else Color(0xFFFF5252),
                    topLeft = Offset(cx - bw / 2f + 1f, cy - r - 17f),
                    size = Size((bw - 2f) * pct, 5f),
                    cornerRadius = CornerRadius(2f, 2f),
                )
            }
        }
    }

    private fun DrawScope.drawStarMini(center: Offset, radius: Float, color: Color) {
        val path = Path()
        for (i in 0 until 10) {
            val a = -PI / 2.0 + i * PI / 5.0
            val r = if (i % 2 == 0) radius else radius * 0.45f
            val px = center.x + (cos(a) * r).toFloat()
            val py = center.y + (sin(a) * r).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        drawPath(path, color = color)
    }
}
