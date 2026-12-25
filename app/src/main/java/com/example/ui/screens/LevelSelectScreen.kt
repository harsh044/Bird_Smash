package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.LevelConfig
import com.example.data.LevelProgress
import com.example.ui.components.CartoonRoundButton
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.InkBrown
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.MeadowGreenDark
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.SkyBlueDeep
import com.example.ui.theme.SkyBlueLight
import com.example.ui.theme.SkyBluePrimary
import com.example.ui.theme.StarEmpty
import com.example.ui.theme.StarGold
import com.example.ui.theme.SunGold
import com.example.ui.theme.SunsetOrange
import com.example.ui.theme.WoodBrown
import com.example.ui.theme.WoodBrownDark

private val TIER_TABS = listOf(
    "All (100)",
    "1–10 Beginner",
    "11–20 Easy",
    "21–30 Medium",
    "31–40 Obstacles",
    "41–50 Advanced",
    "51–60 Hard",
    "61–70 Ammo",
    "71–80 Challenge",
    "81–90 Expert",
    "91–100 Master",
)

@Composable
fun LevelSelectScreen(
    levels: List<LevelConfig>,
    progress: List<LevelProgress>,
    totalStars: Int,
    onBack: () -> Unit,
    onSelectLevel: (Int) -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val progressMap = remember(progress) { progress.associateBy { it.levelId } }

    val filteredLevels = remember(levels, selectedTab) {
        if (selectedTab == 0) {
            levels
        } else {
            val start = (selectedTab - 1) * 10 + 1
            val end = selectedTab * 10
            levels.filter { it.id in start..end }
        }
    }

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
                .padding(horizontal = 18.dp, vertical = 10.dp),
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CartoonRoundButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        onClick = onBack,
                        containerColor = SunsetOrange,
                        borderColor = WoodBrownDark,
                        testTag = "levels_back_button",
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.title_levels),
                        style = MaterialTheme.typography.headlineLarge.copy(color = Color.White),
                    )
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ParchmentCream,
                    border = BorderStroke(2.5.dp, WoodBrown),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = StarGold,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "$totalStars / 300",
                            style = MaterialTheme.typography.titleMedium.copy(color = InkBrown),
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Scrollable tier tabs
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
            ) {
                itemsIndexed(TIER_TABS) { index, label ->
                    val selected = selectedTab == index
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) SunGold else ParchmentCream.copy(alpha = 0.9f),
                        border = BorderStroke(2.dp, if (selected) InkBrown else WoodBrown),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable { selectedTab = index }
                            .testTag("tier_tab_$index"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = InkBrown,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                                ),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // 100-level responsive grid
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 86.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp, top = 4.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(filteredLevels, key = { it.id }) { level ->
                    val p = progressMap[level.id]
                    val unlocked = p?.unlocked ?: (level.id == 1)
                    val stars = p?.stars ?: 0
                    LevelTile(
                        level = level,
                        unlocked = unlocked,
                        stars = stars,
                        onClick = { if (unlocked) onSelectLevel(level.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LevelTile(
    level: LevelConfig,
    unlocked: Boolean,
    stars: Int,
    onClick: () -> Unit,
) {
    val bgColor = when {
        !unlocked -> Color(0xFFD5CCB8)
        level.isBoss -> Color(0xFFFFE0B2)
        stars == 3 -> Color(0xFFE8F5E9)
        else -> ParchmentCream
    }
    val borderColor = when {
        !unlocked -> Color(0xFF8D8270)
        level.isBoss -> CrimsonRed
        stars > 0 -> MeadowGreenDark
        else -> SkyBlueDeep
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        border = BorderStroke(if (level.isBoss) 3.dp else 2.5.dp, borderColor),
        shadowElevation = if (unlocked) 4.dp else 1.dp,
        modifier = Modifier
            .aspectRatio(1.0f)
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = unlocked, onClick = onClick)
            .testTag("level_tile_${level.id}"),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (level.isBoss) {
                Surface(
                    shape = CircleShape,
                    color = CrimsonRed,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(20.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = stringResource(R.string.cd_boss_badge),
                            tint = SunGold,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Spacer(Modifier.height(2.dp))
                if (unlocked) {
                    Text(
                        text = "${level.id}",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 24.sp,
                            color = InkBrown,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    Text(
                        text = level.name,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 9.sp,
                            color = WoodBrownDark,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                        for (i in 1..3) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = if (i <= stars) StarGold else StarEmpty,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = stringResource(R.string.cd_locked_level),
                        tint = Color(0xFF6B6254),
                        modifier = Modifier.size(26.dp),
                    )
                    Text(
                        text = "${level.id}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = Color(0xFF6B6254),
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    Spacer(Modifier.height(4.dp))
                }
            }
        }
    }
}
