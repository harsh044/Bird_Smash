package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BirdType
import com.example.data.GameSettings
import com.example.data.HudSnapshot
import com.example.data.LevelConfig
import com.example.data.LevelOutcome
import com.example.game.GameRenderer.renderWorld
import com.example.game.PhysicsWorld
import com.example.ui.components.CartoonButton
import com.example.ui.components.CartoonRoundButton
import com.example.ui.components.MiniBirdBadge
import com.example.ui.components.StarRow
import com.example.ui.components.WoodDialogCard
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrimsonRedDark
import com.example.ui.theme.InkBrown
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.MeadowGreenDark
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.ParchmentWarm
import com.example.ui.theme.SkyBlueDeep
import com.example.ui.theme.SkyBluePrimary
import com.example.ui.theme.StarEmpty
import com.example.ui.theme.StarGold
import com.example.ui.theme.SunGold
import com.example.ui.theme.SunsetOrange
import com.example.ui.theme.SunsetOrangeDark
import com.example.ui.theme.WoodBrown
import com.example.ui.theme.WoodBrownDark

@Composable
fun GameplayScreen(
    world: PhysicsWorld,
    level: LevelConfig,
    hud: HudSnapshot,
    settings: GameSettings,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onNextLevel: () -> Unit,
    onLevels: () -> Unit,
    onHome: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onHudSync: () -> Unit,
) {
    // 60fps frame tick driving the real physics world
    var frameTick by remember(world) { mutableLongStateOf(0L) }
    LaunchedEffect(world) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.045f)
                    world.step(dt)
                }
                lastNanos = now
                frameTick = now
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val pxW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val pxH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        // Uniform fit-world transform so the entire arena (slingshot + towers) stays framed!
        val scaleX = pxW / world.worldWidth
        val scaleY = pxH / world.worldHeight
        val worldScale = minOf(scaleX, scaleY).coerceAtLeast(0.1f)
        val offsetX = (pxW - world.worldWidth * worldScale) * 0.5f
        // Align ground nicely near bottom of screen on tall or wide devices
        val offsetY = (pxH - world.worldHeight * worldScale) * 0.62f

        // Playable 2D Canvas with slingshot drag + mid-flight ability tap
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("gameplay_canvas")
                .pointerInput(world, worldScale, offsetX, offsetY) {
                    detectTapGestures(
                        onTap = {
                            if (world.outcome == LevelOutcome.PLAYING) {
                                world.triggerActiveBirdAbility()
                                onHudSync()
                            }
                        },
                    )
                }
                .pointerInput(world, worldScale, offsetX, offsetY) {
                    detectDragGestures(
                        onDragStart = { start ->
                            val wx = (start.x - offsetX) / worldScale
                            val wy = (start.y - offsetY) / worldScale
                            val grabbed = world.startDrag(wx, wy)
                            if (!grabbed && world.outcome == LevelOutcome.PLAYING) {
                                world.triggerActiveBirdAbility()
                                onHudSync()
                            }
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val wx = (change.position.x - offsetX) / worldScale
                            val wy = (change.position.y - offsetY) / worldScale
                            world.updateDrag(wx, wy)
                        },
                        onDragEnd = {
                            world.releaseDrag()
                            onHudSync()
                        },
                        onDragCancel = {
                            world.releaseDrag()
                            onHudSync()
                        },
                    )
                },
        ) {
            // Reading frameTick forces Canvas redraw each animation frame without recomposing HUD
            if (frameTick >= 0L) {
                renderWorld(
                    world = world,
                    showTrajectory = settings.trajectoryEnabled,
                    scale = worldScale,
                    offsetX = offsetX,
                    offsetY = offsetY,
                )
            }
        }

        // Top HUD overlay
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            // Left: Pause + Restart + Level pill + Bird queue
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CartoonRoundButton(
                    icon = Icons.Rounded.Pause,
                    contentDescription = stringResource(R.string.cd_pause),
                    onClick = onPause,
                    containerColor = SunsetOrange,
                    borderColor = SunsetOrangeDark,
                    testTag = "gameplay_pause_button",
                )
                CartoonRoundButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.cd_restart),
                    onClick = onRestart,
                    containerColor = SkyBluePrimary,
                    borderColor = SkyBlueDeep,
                    testTag = "gameplay_restart_button",
                )
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ParchmentCream.copy(alpha = 0.92f),
                    border = BorderStroke(2.5.dp, WoodBrown),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = "LV ${level.id} • ${level.tier}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = WoodBrownDark,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            hud.remainingBirds.take(5).forEach { bType ->
                                MiniBirdBadge(bType, size = 20.dp)
                            }
                            if (hud.remainingBirds.isEmpty()) {
                                Text(
                                    text = "0 birds",
                                    style = MaterialTheme.typography.labelMedium.copy(color = CrimsonRed),
                                )
                            }
                        }
                    }
                }
            }

            // Right: Live Score + Star progress + Enemies count
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ParchmentCream.copy(alpha = 0.92f),
                border = BorderStroke(2.5.dp, WoodBrown),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "SCORE",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 10.sp,
                                color = WoodBrownDark,
                            ),
                        )
                        Text(
                            text = "%,d".format(hud.score),
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = InkBrown,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                        for (i in 1..3) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = if (i <= hud.liveStars) StarGold else StarEmpty,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MeadowGreen.copy(alpha = 0.18f),
                    ) {
                        Text(
                            text = "${hud.enemiesRemaining}/${hud.enemiesTotal} left",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = MeadowGreenDark,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }

        // Ability tap hint pill when a special bird is flying!
        AnimatedVisibility(
            visible = hud.outcome == LevelOutcome.PLAYING && hud.activeBirdCanUseAbility && hud.activeBirdType != null,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 14.dp),
        ) {
            val bType = hud.activeBirdType ?: BirdType.RED
            Surface(
                onClick = {
                    world.triggerActiveBirdAbility()
                    onHudSync()
                },
                shape = RoundedCornerShape(22.dp),
                color = SunGold,
                border = BorderStroke(2.5.dp, InkBrown),
                shadowElevation = 6.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = InkBrown, modifier = Modifier.size(20.dp))
                    Text(
                        text = bType.abilityHint,
                        style = MaterialTheme.typography.labelLarge.copy(color = InkBrown),
                    )
                }
            }
        }

        // Gentle first-shot drag hint on Level 1
        AnimatedVisibility(
            visible = level.id == 1 && hud.outcome == LevelOutcome.PLAYING && !hud.isAiming &&
                hud.score == 0 && hud.remainingBirds.size == level.birds.size,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 14.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ParchmentCream.copy(alpha = 0.9f),
                border = BorderStroke(2.dp, WoodBrown),
            ) {
                Text(
                    text = "Drag the bird backward on the slingshot and release!",
                    style = MaterialTheme.typography.bodyLarge.copy(color = InkBrown),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                )
            }
        }

        // PAUSE OVERLAY
        if (hud.outcome == LevelOutcome.PAUSED) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x88000000)),
                contentAlignment = Alignment.Center,
            ) {
                WoodDialogCard(
                    title = stringResource(R.string.title_paused),
                    modifier = Modifier.width(340.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CartoonRoundButton(
                            icon = if (settings.soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = stringResource(R.string.cd_sound_toggle),
                            onClick = onToggleSound,
                            containerColor = if (settings.soundEnabled) MeadowGreen else Color(0xFF90A4AE),
                            borderColor = WoodBrownDark,
                            testTag = "pause_sound_toggle",
                        )
                        CartoonRoundButton(
                            icon = if (settings.musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                            contentDescription = stringResource(R.string.cd_music_toggle),
                            onClick = onToggleMusic,
                            containerColor = if (settings.musicEnabled) SkyBluePrimary else Color(0xFF90A4AE),
                            borderColor = WoodBrownDark,
                            testTag = "pause_music_toggle",
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    CartoonButton(
                        text = stringResource(R.string.btn_resume),
                        icon = Icons.Rounded.PlayArrow,
                        onClick = onResume,
                        topColor = Color(0xFF66E064),
                        bottomColor = MeadowGreen,
                        borderColor = MeadowGreenDark,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "pause_resume_button",
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CartoonButton(
                            text = stringResource(R.string.btn_restart),
                            icon = Icons.Rounded.Refresh,
                            onClick = onRestart,
                            topColor = Color(0xFF4CC3FF),
                            bottomColor = SkyBluePrimary,
                            borderColor = SkyBlueDeep,
                            height = 48.dp,
                            fontSize = 15.sp,
                            modifier = Modifier.weight(1f),
                            testTag = "pause_restart_button",
                        )
                        CartoonButton(
                            text = stringResource(R.string.btn_home),
                            icon = Icons.Rounded.Home,
                            onClick = onHome,
                            topColor = Color(0xFFFFA040),
                            bottomColor = SunsetOrange,
                            borderColor = SunsetOrangeDark,
                            height = 48.dp,
                            fontSize = 15.sp,
                            modifier = Modifier.weight(1f),
                            testTag = "pause_home_button",
                        )
                    }
                }
            }
        }

        // VICTORY OVERLAY
        if (hud.outcome == LevelOutcome.VICTORY) {
            val summary = hud.resultSummary
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x88000000)),
                contentAlignment = Alignment.Center,
            ) {
                WoodDialogCard(
                    title = "Level ${level.id} Clear!",
                    modifier = Modifier.width(380.dp),
                ) {
                    StarRow(earned = summary?.stars ?: 1, starSize = 38.dp, spacing = 8.dp)
                    if (summary?.isNewBest == true) {
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SunGold,
                        ) {
                            Text(
                                text = "NEW HIGH SCORE!",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = InkBrown,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ParchmentWarm,
                        border = BorderStroke(1.5.dp, WoodBrown.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            ScoreRow("Enemies Defeated", summary?.enemyBonus ?: 0)
                            ScoreRow("Structures Smashed", summary?.blockBonus ?: 0)
                            ScoreRow("Unused Birds Bonus", summary?.birdBonus ?: 0)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .height(1.5.dp)
                                    .background(WoodBrown.copy(alpha = 0.35f)),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "TOTAL",
                                    style = MaterialTheme.typography.titleMedium.copy(color = InkBrown),
                                )
                                Text(
                                    text = "%,d".format(summary?.score ?: hud.score),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        color = MeadowGreenDark,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (summary?.hasNextLevel != false) {
                        CartoonButton(
                            text = stringResource(R.string.btn_next_level),
                            icon = Icons.Rounded.PlayArrow,
                            onClick = onNextLevel,
                            topColor = Color(0xFF66E064),
                            bottomColor = MeadowGreen,
                            borderColor = MeadowGreenDark,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "victory_next_button",
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CartoonButton(
                            text = stringResource(R.string.btn_retry),
                            icon = Icons.Rounded.Refresh,
                            onClick = onRestart,
                            topColor = Color(0xFF4CC3FF),
                            bottomColor = SkyBluePrimary,
                            borderColor = SkyBlueDeep,
                            height = 48.dp,
                            fontSize = 15.sp,
                            modifier = Modifier.weight(1f),
                            testTag = "victory_retry_button",
                        )
                        CartoonButton(
                            text = stringResource(R.string.btn_levels),
                            icon = Icons.Rounded.GridView,
                            onClick = onLevels,
                            topColor = Color(0xFFFFA040),
                            bottomColor = SunsetOrange,
                            borderColor = SunsetOrangeDark,
                            height = 48.dp,
                            fontSize = 15.sp,
                            modifier = Modifier.weight(1f),
                            testTag = "victory_levels_button",
                        )
                    }
                }
            }
        }

        // GAME OVER OVERLAY
        if (hud.outcome == LevelOutcome.GAME_OVER) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x88000000)),
                contentAlignment = Alignment.Center,
            ) {
                WoodDialogCard(
                    title = stringResource(R.string.title_game_over),
                    modifier = Modifier.width(340.dp),
                ) {
                    Text(
                        text = "${hud.enemiesRemaining} enemy remaining — try a new angle or bird ability!",
                        style = MaterialTheme.typography.bodyLarge.copy(color = WoodBrownDark),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Score: %,d".format(hud.score),
                        style = MaterialTheme.typography.headlineMedium.copy(color = InkBrown),
                    )
                    Spacer(Modifier.height(14.dp))
                    CartoonButton(
                        text = stringResource(R.string.btn_retry),
                        icon = Icons.Rounded.Refresh,
                        onClick = onRestart,
                        topColor = Color(0xFFFF6B57),
                        bottomColor = CrimsonRed,
                        borderColor = CrimsonRedDark,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "gameover_retry_button",
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CartoonButton(
                            text = stringResource(R.string.btn_levels),
                            icon = Icons.Rounded.GridView,
                            onClick = onLevels,
                            topColor = Color(0xFF4CC3FF),
                            bottomColor = SkyBluePrimary,
                            borderColor = SkyBlueDeep,
                            height = 48.dp,
                            fontSize = 15.sp,
                            modifier = Modifier.weight(1f),
                            testTag = "gameover_levels_button",
                        )
                        CartoonButton(
                            text = stringResource(R.string.btn_home),
                            icon = Icons.Rounded.Home,
                            onClick = onHome,
                            topColor = Color(0xFFFFA040),
                            bottomColor = SunsetOrange,
                            borderColor = SunsetOrangeDark,
                            height = 48.dp,
                            fontSize = 15.sp,
                            modifier = Modifier.weight(1f),
                            testTag = "gameover_home_button",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreRow(label: String, value: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(color = WoodBrownDark),
        )
        Text(
            text = "%,d".format(value),
            style = MaterialTheme.typography.bodyMedium.copy(
                color = InkBrown,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}
