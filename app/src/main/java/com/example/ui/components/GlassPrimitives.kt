package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonDeep
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.GlassCrimsonEdge
import com.example.ui.theme.GlassCrimsonTint
import com.example.ui.theme.GlassFillBase
import com.example.ui.theme.GlassFillElevated
import com.example.ui.theme.GlassHighlightEdge
import com.example.ui.theme.GlassShadowDepth
import com.example.ui.theme.MutedZinc
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite

@Composable
fun AtmosphericGlassBackdrop(
    modifier: Modifier = Modifier,
    prismAlpha: Float = 0.24f,
    content: @Composable BoxScope.() -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "ambient_orbs")
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_drift"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_glass_prism_bg_1796235812828),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = prismAlpha,
            modifier = Modifier.fillMaxSize()
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            // Top-left crimson refraction orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        CrimsonPrimary.copy(alpha = 0.26f),
                        CrimsonDeep.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(
                        x = size.width * (0.18f + 0.12f * drift),
                        y = size.height * (0.16f + 0.05f * drift)
                    ),
                    radius = size.maxDimension * 0.48f
                ),
                radius = size.maxDimension * 0.48f,
                center = Offset(
                    x = size.width * (0.18f + 0.12f * drift),
                    y = size.height * (0.16f + 0.05f * drift)
                )
            )

            // Bottom-right crisp white/silver glass caustic orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        PureWhite.copy(alpha = 0.11f),
                        CrimsonBright.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = Offset(
                        x = size.width * (0.85f - 0.1f * drift),
                        y = size.height * (0.78f - 0.06f * drift)
                    ),
                    radius = size.maxDimension * 0.42f
                ),
                radius = size.maxDimension * 0.42f,
                center = Offset(
                    x = size.width * (0.85f - 0.1f * drift),
                    y = size.height * (0.78f - 0.06f * drift)
                )
            )
        }

        // Subtle obsidian vignette so foreground 3D glass text pops cleanly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianBlack.copy(alpha = 0.55f),
                            ObsidianBlack.copy(alpha = 0.35f),
                            ObsidianBlack.copy(alpha = 0.85f)
                        )
                    )
                )
        )

        content()
    }
}

@Composable
fun GlassCard3D(
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false,
    cornerRadius: Dp = 24.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = spring(stiffness = 500f),
        label = "glass_press_scale"
    )
    val tiltX by animateFloatAsState(
        targetValue = if (isPressed) 2.5f else 0f,
        animationSpec = spring(stiffness = 450f),
        label = "glass_tilt_x"
    )

    val shape: Shape = RoundedCornerShape(cornerRadius)
    val rimBrush = Brush.linearGradient(
        colors = if (isHighlighted) {
            listOf(
                GlassHighlightEdge,
                GlassCrimsonEdge,
                Color.White.copy(alpha = 0.10f)
            )
        } else {
            listOf(
                GlassHighlightEdge.copy(alpha = 0.34f),
                Color.White.copy(alpha = 0.12f),
                CrimsonPrimary.copy(alpha = 0.22f)
            )
        }
    )

    val bodyBrush = Brush.linearGradient(
        colors = if (isHighlighted) {
            listOf(
                GlassFillElevated,
                GlassCrimsonTint,
                GlassFillBase
            )
        } else {
            listOf(
                GlassFillElevated.copy(alpha = 0.11f),
                GlassFillBase,
                Color(0x0D0A0A10)
            )
        }
    )

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationX = tiltX
                cameraDistance = 16f * density
            }
            .drawBehind {
                val radiusPx = cornerRadius.toPx()
                // 3D Floating Drop Shadow Layer
                drawRoundRect(
                    color = GlassShadowDepth,
                    topLeft = Offset(0f, 10.dp.toPx()),
                    size = size,
                    cornerRadius = CornerRadius(radiusPx, radiusPx)
                )
                if (isHighlighted) {
                    drawRoundRect(
                        color = CrimsonPrimary.copy(alpha = 0.16f),
                        topLeft = Offset(0f, 4.dp.toPx()),
                        size = size,
                        cornerRadius = CornerRadius(radiusPx, radiusPx)
                    )
                }
            },
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, rimBrush),
        onClick = onClick ?: {},
        enabled = onClick != null,
        interactionSource = interactionSource
    ) {
        Box(
            modifier = Modifier
                .background(bodyBrush)
                .drawBehind {
                    // Top inner specular sheen line
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                PureWhite.copy(alpha = 0.35f),
                                CrimsonBright.copy(alpha = 0.25f),
                                Color.Transparent
                            )
                        ),
                        start = Offset(24.dp.toPx(), 1.dp.toPx()),
                        end = Offset(size.width - 24.dp.toPx(), 1.dp.toPx()),
                        strokeWidth = 1.5.dp.toPx()
                    )
                }
        ) {
            content()
        }
    }
}

@Composable
fun GlassPillBadge(
    label: String,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = if (isActive) CrimsonPrimary.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.07f),
        border = BorderStroke(
            1.dp,
            if (isActive) CrimsonBright.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.16f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (isActive) CrimsonBright else MutedZinc)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isActive) PureWhite else PureWhite.copy(alpha = 0.7f)
            )
        }
    }
}
