package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AiProviderId
import com.example.model.ConnectedAiAccount
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.MistGray
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import java.text.NumberFormat
import java.util.Locale

@Composable
fun GlobalQuotaCard(
    accounts: List<ConnectedAiAccount>,
    totalTokensUsed: Int,
    globalQuotaCap: Int,
    totalRequests: Int,
    activeCount: Int,
    onSimulateBatch: () -> Unit,
    onResetMeter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formatter = NumberFormat.getNumberInstance(Locale.US)
    val rawProgress = if (globalQuotaCap > 0) {
        (totalTokensUsed.toFloat() / globalQuotaCap.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = spring(stiffness = 200f),
        label = "glass_quota_arc"
    )
    val remaining = (globalQuotaCap - totalTokensUsed).coerceAtLeast(0)
    val percentInt = (rawProgress * 100).toInt()

    val geminiUsed = accounts.firstOrNull { it.providerId == AiProviderId.GEMINI }?.tokensUsed ?: 0
    val chatGptUsed = accounts.firstOrNull { it.providerId == AiProviderId.CHATGPT }?.tokensUsed ?: 0
    val claudeUsed = accounts.firstOrNull { it.providerId == AiProviderId.CLAUDE }?.tokensUsed ?: 0

    GlassCard3D(
        modifier = modifier
            .fillMaxWidth()
            .testTag("global_quota_card"),
        isHighlighted = true,
        cornerRadius = 26.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    GlassPillBadge(
                        label = stringResource(R.string.quota_card_title).uppercase(),
                        isActive = activeCount > 0
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${formatter.format(totalTokensUsed)} tok",
                        style = MaterialTheme.typography.displaySmall,
                        color = PureWhite,
                        modifier = Modifier.testTag("quota_used_value")
                    )
                    Text(
                        text = stringResource(R.string.quota_card_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MistGray
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // 3D Layered Glass Radial Gauge
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(92.dp)
                ) {
                    Canvas(modifier = Modifier.size(92.dp)) {
                        val strokeWidth = 9.dp.toPx()
                        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                        val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

                        // Outer glass bezel
                        drawCircle(
                            color = Color.White.copy(alpha = 0.08f),
                            radius = size.minDimension / 2f - 1.dp.toPx(),
                            style = Stroke(width = 1.dp.toPx())
                        )

                        // Smoked glass track
                        drawArc(
                            color = Color.White.copy(alpha = 0.10f),
                            startAngle = -220f,
                            sweepAngle = 260f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )

                        // Crimson volumetric glow arc
                        if (animatedProgress > 0f) {
                            drawArc(
                                color = CrimsonPrimary.copy(alpha = 0.35f),
                                startAngle = -220f,
                                sweepAngle = 260f * animatedProgress,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth + 6.dp.toPx(), cap = StrokeCap.Round)
                            )

                            drawArc(
                                brush = Brush.sweepGradient(
                                    colors = listOf(CrimsonPrimary, CrimsonBright, PureWhite)
                                ),
                                startAngle = -220f,
                                sweepAngle = 260f * animatedProgress,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$percentInt%",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite
                        )
                        Text(
                            text = "$totalRequests calls",
                            style = MaterialTheme.typography.labelSmall,
                            color = MistGray
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Frosted segmented glass quota bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.08f))
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    val gemFrac = if (globalQuotaCap > 0) (geminiUsed.toFloat() / globalQuotaCap).coerceIn(0f, 1f) else 0f
                    val gptFrac = if (globalQuotaCap > 0) (chatGptUsed.toFloat() / globalQuotaCap).coerceIn(0f, (1f - gemFrac).coerceAtLeast(0f)) else 0f
                    val cldFrac = if (globalQuotaCap > 0) (claudeUsed.toFloat() / globalQuotaCap).coerceIn(0f, (1f - gemFrac - gptFrac).coerceAtLeast(0f)) else 0f

                    if (gemFrac > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(gemFrac)
                                .height(10.dp)
                                .background(PureWhite)
                        )
                    }
                    if (gptFrac > 0f) {
                        val rel = if (gemFrac < 1f) (gptFrac / (1f - gemFrac)).coerceIn(0f, 1f) else 0f
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(rel)
                                .height(10.dp)
                                .background(CrimsonPrimary)
                        )
                    }
                    if (cldFrac > 0f) {
                        val used = gemFrac + gptFrac
                        val rel = if (used < 1f) (cldFrac / (1f - used)).coerceIn(0f, 1f) else 0f
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(rel)
                                .height(10.dp)
                                .background(MistGray)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassQuotaLegend(color = PureWhite, label = "Gemini")
                    GlassQuotaLegend(color = CrimsonPrimary, label = "ChatGPT")
                    GlassQuotaLegend(color = MistGray, label = "Claude")
                }
                Text(
                    text = "${formatter.format(remaining)} left",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (rawProgress >= 0.85f) CrimsonBright else PureWhite.copy(alpha = 0.8f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onSimulateBatch,
                    enabled = activeCount > 0,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("simulate_batch_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonPrimary,
                        contentColor = PureWhite,
                        disabledContainerColor = Color.White.copy(alpha = 0.08f),
                        disabledContentColor = MistGray
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.quota_simulate_all),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = onResetMeter,
                    enabled = totalTokensUsed > 0,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("reset_quota_button"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.dp,
                        if (totalTokensUsed > 0) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.08f)
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = PureWhite,
                        disabledContentColor = MistGray.copy(alpha = 0.45f),
                        containerColor = Color.White.copy(alpha = 0.05f)
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = stringResource(R.string.quota_reset_action),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.quota_reset_action),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassQuotaLegend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MistGray
        )
    }
}
