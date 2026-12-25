package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BirdType
import com.example.ui.components.CartoonButton
import com.example.ui.components.CartoonRoundButton
import com.example.ui.components.MiniBirdBadge
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrimsonRedDark
import com.example.ui.theme.InkBrown
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.MeadowGreenDark
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.SkyBlueDeep
import com.example.ui.theme.SkyBluePrimary
import com.example.ui.theme.StarGold
import com.example.ui.theme.SunGold
import com.example.ui.theme.SunsetOrange
import com.example.ui.theme.SunsetOrangeDark
import com.example.ui.theme.WoodBrown
import com.example.ui.theme.WoodBrownDark

@Composable
fun HomeScreen(
    unlockedLevel: Int,
    totalStars: Int,
    completedCount: Int,
    onPlayClick: () -> Unit,
    onLevelsClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onExitClick: () -> Unit,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "home_bob")
    val bobOffset by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "bob",
    )

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_home_backdrop)
    } else {
        null
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AsyncImage(
            model = R.drawable.img_home_backdrop,
            contentDescription = stringResource(R.string.cd_backdrop),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x1E002233)),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar: progress pill + settings/exit round icon buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ParchmentCream.copy(alpha = 0.94f),
                    border = BorderStroke(2.5.dp, WoodBrown),
                    shadowElevation = 4.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = StarGold,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = "$totalStars / 300",
                            style = MaterialTheme.typography.titleMedium.copy(color = InkBrown),
                        )
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(16.dp)
                                .background(WoodBrown.copy(alpha = 0.4f)),
                        )
                        Text(
                            text = "$completedCount / 100 cleared",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = WoodBrownDark,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CartoonRoundButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.btn_settings),
                        onClick = onSettingsClick,
                        containerColor = SunsetOrange,
                        borderColor = SunsetOrangeDark,
                        testTag = "home_settings_icon_button",
                    )
                    CartoonRoundButton(
                        icon = Icons.AutoMirrored.Rounded.ExitToApp,
                        contentDescription = stringResource(R.string.btn_exit),
                        onClick = onExitClick,
                        containerColor = CrimsonRed,
                        borderColor = CrimsonRedDark,
                        testTag = "home_exit_icon_button",
                    )
                }
            }

            // Center title hero
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = bobOffset.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MiniBirdBadge(BirdType.BLUE, size = 34.dp)
                    MiniBirdBadge(BirdType.RED, size = 48.dp)
                    MiniBirdBadge(BirdType.YELLOW, size = 38.dp)
                    MiniBirdBadge(BirdType.BLACK, size = 36.dp)
                }
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 62.sp,
                        color = SunGold,
                        fontWeight = FontWeight.Bold,
                        shadow = Shadow(
                            color = InkBrown,
                            offset = Offset(4f, 6f),
                            blurRadius = 3f,
                        ),
                    ),
                )
            }

            // Bottom primary action strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CartoonButton(
                    text = "${stringResource(R.string.btn_play)}  Lv.$unlockedLevel",
                    icon = Icons.Rounded.PlayArrow,
                    onClick = onPlayClick,
                    topColor = Color(0xFF66E064),
                    bottomColor = MeadowGreen,
                    borderColor = MeadowGreenDark,
                    height = 60.dp,
                    fontSize = 22.sp,
                    modifier = Modifier.width(210.dp),
                    testTag = "home_play_button",
                )
                Spacer(Modifier.width(14.dp))
                CartoonButton(
                    text = stringResource(R.string.btn_levels),
                    icon = Icons.Rounded.GridView,
                    onClick = onLevelsClick,
                    topColor = Color(0xFF4CC3FF),
                    bottomColor = SkyBluePrimary,
                    borderColor = SkyBlueDeep,
                    height = 56.dp,
                    fontSize = 19.sp,
                    modifier = Modifier.width(155.dp),
                    testTag = "home_levels_button",
                )
                Spacer(Modifier.width(14.dp))
                CartoonButton(
                    text = stringResource(R.string.btn_settings),
                    icon = Icons.Rounded.Settings,
                    onClick = onSettingsClick,
                    topColor = Color(0xFFFFA040),
                    bottomColor = SunsetOrange,
                    borderColor = SunsetOrangeDark,
                    height = 56.dp,
                    fontSize = 19.sp,
                    modifier = Modifier.width(160.dp),
                    testTag = "home_settings_button",
                )
            }
        }
    }
}
