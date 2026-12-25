package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameSettings
import com.example.ui.components.CartoonButton
import com.example.ui.components.CartoonRoundButton
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrimsonRedDark
import com.example.ui.theme.InkBrown
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.ParchmentWarm
import com.example.ui.theme.SkyBlueLight
import com.example.ui.theme.SkyBluePrimary
import com.example.ui.theme.SunsetOrange
import com.example.ui.theme.WoodBrown
import com.example.ui.theme.WoodBrownDark

@Composable
fun SettingsScreen(
    settings: GameSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onResetProgress: () -> Unit,
) {
    var showResetDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(SkyBluePrimary, SkyBlueLight, Color(0xFFB5EFA8)),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                CartoonRoundButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = onBack,
                    containerColor = SunsetOrange,
                    borderColor = WoodBrownDark,
                    testTag = "settings_back_button",
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.title_settings),
                    style = MaterialTheme.typography.headlineLarge.copy(color = Color.White),
                )
            }

            Spacer(Modifier.height(12.dp))

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = ParchmentCream,
                    border = BorderStroke(3.5.dp, WoodBrown),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SettingToggleCard(
                                icon = Icons.Rounded.VolumeUp,
                                title = "Sound Effects",
                                subtitle = "Hits, pops & blasts",
                                checked = settings.soundEnabled,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(soundEnabled = v) } },
                                modifier = Modifier.weight(1f),
                                testTag = "settings_sound_switch",
                            )
                            SettingToggleCard(
                                icon = Icons.Rounded.MusicNote,
                                title = "Background Music",
                                subtitle = "Sunny meadow tune",
                                checked = settings.musicEnabled,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(musicEnabled = v) } },
                                modifier = Modifier.weight(1f),
                                testTag = "settings_music_switch",
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SettingToggleCard(
                                icon = Icons.Rounded.Gesture,
                                title = "Aim Guide",
                                subtitle = "Dotted trajectory arc",
                                checked = settings.trajectoryEnabled,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(trajectoryEnabled = v) } },
                                modifier = Modifier.weight(1f),
                                testTag = "settings_trajectory_switch",
                            )
                            SettingToggleCard(
                                icon = Icons.Rounded.Vibration,
                                title = "Haptics",
                                subtitle = "Launch & blast rumble",
                                checked = settings.hapticsEnabled,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(hapticsEnabled = v) } },
                                modifier = Modifier.weight(1f),
                                testTag = "settings_haptics_switch",
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Bird Smash • 100 Local Levels",
                                style = MaterialTheme.typography.bodyMedium.copy(color = WoodBrownDark),
                            )
                            CartoonButton(
                                text = stringResource(R.string.btn_reset_progress),
                                icon = Icons.Rounded.DeleteForever,
                                onClick = { showResetDialog = true },
                                topColor = Color(0xFFFF6B57),
                                bottomColor = CrimsonRed,
                                borderColor = CrimsonRedDark,
                                height = 48.dp,
                                fontSize = 14.sp,
                                testTag = "settings_reset_button",
                            )
                        }
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = ParchmentCream,
            title = {
                Text(
                    text = "Reset All Progress?",
                    style = MaterialTheme.typography.headlineMedium.copy(color = InkBrown),
                )
            },
            text = {
                Text(
                    text = "This clears all unlocked levels, earned stars, and high scores saved on this device.",
                    style = MaterialTheme.typography.bodyLarge.copy(color = WoodBrownDark),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetProgress()
                    },
                ) {
                    Text(
                        text = stringResource(R.string.btn_confirm),
                        color = CrimsonRed,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(text = stringResource(R.string.btn_cancel), color = InkBrown)
                }
            },
        )
    }
}

@Composable
private fun SettingToggleCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ParchmentWarm,
        border = BorderStroke(1.5.dp, WoodBrown.copy(alpha = 0.5f)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = InkBrown,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(color = InkBrown),
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(color = WoodBrownDark),
                    )
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = MeadowGreen,
                ),
                modifier = Modifier.testTag(testTag),
            )
        }
    }
}
