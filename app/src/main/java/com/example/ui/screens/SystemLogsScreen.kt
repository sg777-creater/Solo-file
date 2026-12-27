package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.SystemNotificationEvent
import com.example.data.model.VaultFormatters
import com.example.data.model.VideoFormat
import com.example.data.model.VideoItem
import com.example.data.model.VideoRank
import com.example.ui.components.LightningBorderCard
import com.example.ui.components.RankBadge
import com.example.ui.components.accentColor
import com.example.ui.components.secondaryGlow
import com.example.ui.theme.CyanBright
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HairlineGlow
import com.example.ui.theme.HoloMuted
import com.example.ui.theme.HoloSilver
import com.example.ui.theme.HoloWhite
import com.example.ui.theme.MidnightVault
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ShadowViolet

@Composable
fun SystemLogsScreen(
    videos: List<VideoItem>,
    logs: List<SystemNotificationEvent>,
    lightningFxEnabled: Boolean,
    onTriggerTestAlert: () -> Unit,
    onSimulateDownload: () -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val maxRankCount = VideoRank.entries.maxOf { rank -> videos.count { it.rank == rank } }.coerceAtLeast(1)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Column {
                Text("[DIAGNOSTICS & TELEMETRY]", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                Text("SYSTEM DASHBOARD", style = MaterialTheme.typography.displaySmall, color = HoloWhite)
            }
        }

        // Rank Distribution chart card
        item(key = "rank_matrix") {
            LightningBorderCard(
                modifier = Modifier.fillMaxWidth(),
                primaryColor = ElectricCyan,
                secondaryColor = ShadowViolet,
                animateLightning = lightningFxEnabled,
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "AURA RANK DISTRIBUTION",
                        style = MaterialTheme.typography.labelLarge,
                        color = ElectricCyan,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    VideoRank.entries.forEach { rank ->
                        val count = videos.count { it.rank == rank }
                        val fraction = count.toFloat() / maxRankCount.toFloat()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RankBadge(rank = rank, compact = true, modifier = Modifier.width(66.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(ObsidianVoid.copy(alpha = 0.7f))
                                    .border(0.5.dp, HairlineGlow, RoundedCornerShape(5.dp)),
                            ) {
                                if (count > 0) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(fraction.coerceAtLeast(0.08f))
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(rank.accentColor(), rank.secondaryGlow()),
                                                ),
                                            ),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = count.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = HoloWhite,
                                modifier = Modifier.width(24.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        VideoFormat.entries.forEach { format ->
                            val count = videos.count { it.format == format }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MidnightVault.copy(alpha = 0.85f))
                                    .border(0.75.dp, HairlineGlow, RoundedCornerShape(6.dp))
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(format.ext, style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                                    Text(count.toString(), style = MaterialTheme.typography.titleSmall, color = HoloWhite)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Interactive Alert Controls
        item(key = "alert_controls") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onTriggerTestAlert,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("test_alert_button"),
                ) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("TEST ALERT", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onSimulateDownload,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("logs_simulate_download_button"),
                ) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, tint = ShadowViolet, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("NEW DROP", style = MaterialTheme.typography.labelMedium, color = HoloWhite)
                }
            }
        }

        item(key = "logs_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "EVENT LOG (${logs.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = HoloSilver,
                )
                if (logs.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onClearLogs,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = HoloSilver, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("CLEAR", style = MaterialTheme.typography.labelSmall, color = HoloSilver)
                    }
                }
            }
        }

        if (logs.isEmpty()) {
            item(key = "empty_logs") {
                Text(
                    text = "No system notifications recorded yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HoloMuted,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            }
        } else {
            items(logs, key = { it.id }) { event ->
                val accent = event.rank?.accentColor() ?: ElectricCyan
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MidnightVault.copy(alpha = 0.88f))
                        .border(0.75.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .padding(top = 4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(accent),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = event.type.prefix,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = VaultFormatters.formatRelativeTime(event.timestampMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = HoloMuted,
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = event.headline,
                            style = MaterialTheme.typography.titleMedium,
                            color = HoloWhite,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = event.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = CyanBright.copy(alpha = 0.8f),
                        )
                    }
                }
            }
        }
    }
}
