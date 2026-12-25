package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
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
import com.example.ui.components.MiniBirdBadge
import com.example.ui.theme.InkBrown
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.SunGold
import com.example.ui.theme.WoodBrown
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onFinished: () -> Unit,
) {
    val logoScale = remember { Animatable(0.6f) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        logoScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow,
            ),
        )
    }

    LaunchedEffect(Unit) {
        progress.animateTo(1f, animationSpec = tween(durationMillis = 1400, easing = FastOutSlowInEasing))
        delay(220)
        onFinished()
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_home_backdrop)
    } else {
        null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished,
            ),
    ) {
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
                .background(Color(0x33002244)),
        )

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .scale(logoScale.value)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MiniBirdBadge(BirdType.BLUE, size = 34.dp)
                MiniBirdBadge(BirdType.RED, size = 46.dp)
                MiniBirdBadge(BirdType.YELLOW, size = 38.dp)
                MiniBirdBadge(BirdType.BLACK, size = 36.dp)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 58.sp,
                    color = SunGold,
                    fontWeight = FontWeight.Bold,
                    shadow = Shadow(
                        color = InkBrown,
                        offset = Offset(4f, 6f),
                        blurRadius = 2f,
                    ),
                ),
            )
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ParchmentCream.copy(alpha = 0.92f),
                border = BorderStroke(2.dp, WoodBrown),
            ) {
                Text(
                    text = stringResource(R.string.tagline),
                    style = MaterialTheme.typography.titleMedium.copy(color = InkBrown),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                )
            }
            Spacer(Modifier.height(22.dp))
            LinearProgressIndicator(
                progress = { progress.value },
                color = SunGold,
                trackColor = Color.White.copy(alpha = 0.45f),
                modifier = Modifier
                    .width(220.dp)
                    .height(10.dp)
                    .clip(RoundedCornerShape(8.dp)),
            )
        }
    }
}
