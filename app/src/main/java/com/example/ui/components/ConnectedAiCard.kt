package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SyncLock
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AiProviderId
import com.example.model.ConnectedAiAccount
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.MistGray
import com.example.ui.theme.MutedZinc
import com.example.ui.theme.PureWhite
import java.text.NumberFormat
import java.util.Locale

@Composable
fun ConnectedAiCard(
    account: ConnectedAiAccount,
    isBackgroundSyncing: Boolean,
    onToggleActive: () -> Unit,
    onPingProvider: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formatter = NumberFormat.getNumberInstance(Locale.US)
    val provider = account.providerId

    GlassCard3D(
        modifier = modifier
            .fillMaxWidth()
            .testTag("connected_ai_card_${provider.name.lowercase()}"),
        isHighlighted = account.isActive,
        cornerRadius = 24.dp
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    // Beveled 3D Glass Icon Well
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Transparent,
                        border = BorderStroke(
                            1.dp,
                            if (account.isActive) CrimsonBright.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.16f)
                        ),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .background(
                                    Brush.linearGradient(
                                        colors = if (account.isActive) {
                                            listOf(CrimsonPrimary.copy(alpha = 0.35f), CrimsonContainer)
                                        } else {
                                            listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.03f))
                                        }
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when (provider) {
                                    AiProviderId.GEMINI -> Icons.Rounded.AutoAwesome
                                    AiProviderId.CHATGPT -> Icons.Rounded.ChatBubbleOutline
                                    AiProviderId.CLAUDE -> Icons.Rounded.Hub
                                },
                                contentDescription = provider.displayName,
                                tint = if (account.isActive) PureWhite else MistGray,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = provider.displayName,
                                style = MaterialTheme.typography.titleLarge,
                                color = PureWhite
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            GlassPillBadge(
                                label = if (account.isActive) {
                                    stringResource(R.string.status_active)
                                } else {
                                    stringResource(R.string.status_inactive)
                                },
                                isActive = account.isActive
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${provider.vendor} • ${provider.modelLineup}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MistGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Switch(
                    checked = account.isActive,
                    onCheckedChange = { onToggleActive() },
                    modifier = Modifier.testTag("toggle_active_${provider.name.lowercase()}"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = PureWhite,
                        checkedTrackColor = CrimsonPrimary,
                        uncheckedThumbColor = MistGray,
                        uncheckedTrackColor = Color.White.copy(alpha = 0.10f),
                        uncheckedBorderColor = Color.White.copy(alpha = 0.22f)
                    )
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Seamless Background OAuth Banner (No Manual Keys)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.Black.copy(alpha = 0.34f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SyncLock,
                            contentDescription = null,
                            tint = if (account.isActive) CrimsonBright else MutedZinc,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                !account.isActive -> "OAuth standby • Toggle to auto-connect"
                                isBackgroundSyncing -> "Rotating OAuth token in background..."
                                else -> "Background OAuth active • Auto-refresh on"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (account.isActive) PureWhite.copy(alpha = 0.9f) else MistGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${formatter.format(account.tokensUsed)} tokens",
                        style = MaterialTheme.typography.titleSmall,
                        color = PureWhite
                    )
                    Text(
                        text = "${account.requestsCount} pulses routed",
                        style = MaterialTheme.typography.labelSmall,
                        color = MistGray
                    )
                }

                OutlinedButton(
                    onClick = onPingProvider,
                    enabled = account.isActive,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("ping_${provider.name.lowercase()}_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (account.isActive) PureWhite.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.08f)
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = PureWhite,
                        disabledContentColor = MutedZinc,
                        containerColor = if (account.isActive) Color.White.copy(alpha = 0.08f) else Color.Transparent
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.ping_provider),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}
