package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BirdType
import com.example.ui.theme.InkBrown
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.StarEmpty
import com.example.ui.theme.StarGold
import com.example.ui.theme.WoodBrown
import com.example.ui.theme.WoodBrownDark

@Composable
fun CartoonButton(
    text: String,
    onClick: () -> Unit,
    topColor: Color,
    bottomColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 54.dp,
    fontSize: TextUnit = 19.sp,
    textColor: Color = Color.White,
    testTag: String? = null,
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .height(height)
            .shadow(6.dp, shape)
            .clip(shape)
            .background(borderColor)
            .clickable(onClick = onClick)
            .padding(bottom = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
                .border(BorderStroke(2.5.dp, borderColor), shape),
            contentAlignment = Alignment.Center,
        ) {
            // Top glossy sheen
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(height * 0.34f)
                    .padding(horizontal = 6.dp, vertical = 3.dp)
                    .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 8.dp, bottomEnd = 8.dp))
                    .background(Color.White.copy(alpha = 0.24f)),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 18.dp),
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = textColor,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = fontSize,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun CartoonRoundButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    containerColor: Color,
    borderColor: Color = WoodBrownDark,
    iconTint: Color = Color.White,
    testTag: String? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(2.5.dp, borderColor),
        shadowElevation = 5.dp,
        modifier = modifier
            .size(48.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
fun WoodDialogCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = ParchmentCream,
        border = BorderStroke(4.dp, WoodBrown),
        shadowElevation = 14.dp,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge.copy(
                    color = InkBrown,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
fun StarRow(
    earned: Int,
    starSize: Dp = 28.dp,
    spacing: Dp = 4.dp,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 1..3) {
            val isFilled = i <= earned
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = if (isFilled) {
                    stringResource(R.string.cd_star_filled)
                } else {
                    stringResource(R.string.cd_star_empty)
                },
                tint = if (isFilled) StarGold else StarEmpty,
                modifier = Modifier.size(if (i == 2) starSize * 1.18f else starSize),
            )
        }
    }
}

@Composable
fun MiniBirdBadge(
    type: BirdType,
    size: Dp = 28.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = this.size.minDimension * 0.42f
        val bodyColor = when (type) {
            BirdType.RED -> Color(0xFFE53935)
            BirdType.YELLOW -> Color(0xFFFFCA28)
            BirdType.BLUE -> Color(0xFF29B6F6)
            BirdType.BLACK -> Color(0xFF37474F)
        }
        if (type == BirdType.YELLOW) {
            val tri = Path().apply {
                moveTo(cx, cy - r * 1.05f)
                lineTo(cx + r * 1.1f, cy + r * 0.85f)
                lineTo(cx - r * 1.0f, cy + r * 0.85f)
                close()
            }
            drawPath(tri, color = bodyColor)
            drawPath(tri, color = Color(0xFF3E1F0B), style = Stroke(2.2f))
        } else {
            drawCircle(color = bodyColor, radius = r, center = Offset(cx, cy))
            drawCircle(color = Color(0xFF2B1810), radius = r, center = Offset(cx, cy), style = Stroke(2.2f))
        }
        if (type == BirdType.BLACK) {
            drawCircle(Color(0xFFFF9800), r * 0.2f, Offset(cx + r * 0.2f, cy - r * 1.1f))
        }
        // Cute eyes & beak
        drawCircle(Color.White, r * 0.22f, Offset(cx + r * 0.14f, cy - r * 0.14f))
        drawCircle(Color.Black, r * 0.10f, Offset(cx + r * 0.20f, cy - r * 0.14f))
        drawLine(
            color = Color(0xFF2B1810),
            start = Offset(cx - r * 0.1f, cy - r * 0.35f),
            end = Offset(cx + r * 0.38f, cy - r * 0.18f),
            strokeWidth = 2.4f,
            cap = StrokeCap.Round,
        )
        drawOval(
            color = Color(0xFFFF9800),
            topLeft = Offset(cx + r * 0.3f, cy + r * 0.04f),
            size = Size(r * 0.55f, r * 0.34f),
        )
    }
}
