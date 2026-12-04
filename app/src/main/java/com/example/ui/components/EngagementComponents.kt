package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StarRate
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.analytics.AutoSuggestionType
import com.example.data.analytics.EngagementStatsSnapshot
import com.example.data.analytics.LoggedAppEvent
import com.example.domain.engagement.AppUpdateAvailability
import com.example.domain.engagement.SuggestionDecision
import com.example.ui.theme.BorderGoldSubtle
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepCelestial
import com.example.ui.theme.IvoryInk
import com.example.ui.theme.JadeEmerald
import com.example.ui.theme.LuminousAmber
import com.example.ui.theme.MutedStarlight
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.RoseQuartz
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ActiveAutoSuggestion(
    val type: AutoSuggestionType,
    val updateInfo: AppUpdateAvailability,
    val decisionReason: String,
    val readinessScore: Int
)

@Composable
fun AutoSuggestionDialog(
    suggestion: ActiveAutoSuggestion,
    onAccept: () -> Unit,
    onDismissLater: () -> Unit,
    onOptOut: () -> Unit
) {
    val icon = when (suggestion.type) {
        AutoSuggestionType.UPDATE_APP -> Icons.Rounded.SystemUpdate
        AutoSuggestionType.RATE_APP -> Icons.Rounded.StarRate
        AutoSuggestionType.SHARE_APP -> Icons.Rounded.Share
    }
    val tint = when (suggestion.type) {
        AutoSuggestionType.UPDATE_APP -> JadeEmerald
        AutoSuggestionType.RATE_APP -> LuminousAmber
        AutoSuggestionType.SHARE_APP -> RoseQuartz
    }
    val title = when (suggestion.type) {
        AutoSuggestionType.UPDATE_APP -> "Astral Ink v${suggestion.updateInfo.latestVersionName} Ready"
        AutoSuggestionType.RATE_APP -> "Enjoying Your Daily Clarity?"
        AutoSuggestionType.SHARE_APP -> "Share Astral Ink With a Friend"
    }
    val body = when (suggestion.type) {
        AutoSuggestionType.UPDATE_APP ->
            "A newer release (v${suggestion.updateInfo.latestVersionName}) is available on Google Play. ${suggestion.updateInfo.releaseNotes}"
        AutoSuggestionType.RATE_APP ->
            "You've explored multiple readings with us across recent sessions. If Astral Ink brings helpful perspective to your day, an honest Play Store review helps others discover it."
        AutoSuggestionType.SHARE_APP ->
            "Your chart and signature reflections just hit a milestone. Know someone curious about Astrology, BaZi, or Graphology? Invite them to explore Astral Ink."
    }
    val acceptLabel = when (suggestion.type) {
        AutoSuggestionType.UPDATE_APP -> "Update on Play Store"
        AutoSuggestionType.RATE_APP -> "Rate on Google Play"
        AutoSuggestionType.SHARE_APP -> "Share App"
    }
    val laterLabel = when (suggestion.type) {
        AutoSuggestionType.UPDATE_APP -> "Later"
        AutoSuggestionType.RATE_APP -> "Not Now"
        AutoSuggestionType.SHARE_APP -> "Maybe Later"
    }
    val optOutLabel = when (suggestion.type) {
        AutoSuggestionType.UPDATE_APP -> "Skip v${suggestion.updateInfo.latestVersionName}"
        AutoSuggestionType.RATE_APP -> "Don't ask again"
        AutoSuggestionType.SHARE_APP -> "Don't suggest sharing"
    }

    AlertDialog(
        onDismissRequest = onDismissLater,
        containerColor = DeepCelestial,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = tint.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, tint.copy(alpha = 0.45f))
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = suggestion.type.displayName,
                        tint = tint,
                        modifier = Modifier.padding(8.dp).size(22.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = IvoryInk
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedStarlight
                )
                Text(
                    text = "We minimize reminders — at most once every few days.",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGold.copy(alpha = 0.85f)
                )
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onAccept,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ChampagneGold,
                        contentColor = ObsidianNight
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("auto_suggestion_accept_${suggestion.type.key}")
                ) {
                    Text(acceptLabel, fontWeight = FontWeight.Bold)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onOptOut,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("auto_suggestion_opt_out_${suggestion.type.key}")
                    ) {
                        Text(optOutLabel, style = MaterialTheme.typography.labelMedium, color = MutedStarlight)
                    }
                    TextButton(
                        onClick = onDismissLater,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("auto_suggestion_dismiss_${suggestion.type.key}")
                    ) {
                        Text(laterLabel, style = MaterialTheme.typography.labelLarge, color = LuminousAmber)
                    }
                }
            }
        },
        dismissButton = null
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EngagementInspectorDialog(
    stats: EngagementStatsSnapshot,
    decision: SuggestionDecision,
    recentEvents: List<LoggedAppEvent>,
    updateInfo: AppUpdateAvailability,
    simulateUpdateAvailable: Boolean,
    onToggleSimulateUpdate: (Boolean) -> Unit,
    onManualCheckUpdate: () -> Unit,
    onManualShareApp: () -> Unit,
    onManualRateApp: () -> Unit,
    onRunEvaluationCheck: () -> Unit,
    onDismiss: () -> Unit
) {
    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }
    val nowMs = System.currentTimeMillis()
    val elapsedSec = stats.elapsedInSessionMs(nowMs) / 1000L

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepCelestial,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Analytics, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(20.dp))
                Text("Updates, Sharing & Event Log", style = MaterialTheme.typography.headlineSmall, color = LuminousAmber)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Quick Actions (manual actions never trigger duplicate auto-popups):",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedStarlight
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onManualCheckUpdate,
                        border = BorderStroke(1.dp, BorderGoldSubtle),
                        modifier = Modifier.testTag("manual_check_update_button")
                    ) {
                        Icon(Icons.Rounded.SystemUpdate, null, tint = JadeEmerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Check Update", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onManualShareApp,
                        border = BorderStroke(1.dp, BorderGoldSubtle),
                        modifier = Modifier.testTag("manual_share_app_button")
                    ) {
                        Icon(Icons.Rounded.Share, null, tint = RoseQuartz, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share App", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onManualRateApp,
                        border = BorderStroke(1.dp, BorderGoldSubtle),
                        modifier = Modifier.testTag("manual_rate_app_button")
                    ) {
                        Icon(Icons.Rounded.StarRate, null, tint = LuminousAmber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Rate App", style = MaterialTheme.typography.labelMedium)
                    }
                }

                HorizontalDivider(color = BorderGoldSubtle.copy(alpha = 0.5f))

                Surface(
                    color = ObsidianNight.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderGoldSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Smart Prompt Scheduler State", style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                        Text(
                            text = "Installed v${updateInfo.installedVersionName} · Session #${stats.sessionCount} · ${elapsedSec}s elapsed · Active Days: ${stats.distinctActiveDaysCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = IvoryInk
                        )
                        Text(
                            text = "Positive Actions: ${stats.totalPositiveActions} (session ${stats.currentSessionPositiveActions}) · High-Delight: ${stats.highDelightCount} · 30d Prompts: ${stats.promptsInLast30Days(nowMs)}/3",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedStarlight
                        )
                        val gateSummary = decision.globalBlockReason
                            ?: decision.selectedSuggestion?.let { "Eligible -> ${it.displayName} (${decision.selectedScore}/100)" }
                            ?: decision.selectedReason
                        Text(
                            text = "Current Gate: $gateSummary",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (decision.selectedSuggestion != null) JadeEmerald else LuminousAmber
                        )
                        decision.channelBreakdown.forEach { ch ->
                            Text(
                                text = "• ${ch.type.displayName}: ${if (ch.eligible) "score ${ch.score}" else "blocked"} (${ch.reason})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedStarlight
                            )
                        }
                        Text(
                            text = "• Supporter Status: ${if (stats.donationState.isActiveSupporter) "Active Supporter (${stats.donationState.supporterChannel})" else "Standard · Milestones celebrated up to ${stats.donationState.lastCelebratedMilestone}"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (stats.donationState.isActiveSupporter) JadeEmerald else MutedStarlight
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Simulate Update Target (v1.1)", style = MaterialTheme.typography.bodySmall, color = IvoryInk)
                        Text("Preview update availability signal", style = MaterialTheme.typography.labelSmall, color = MutedStarlight)
                    }
                    Switch(
                        checked = simulateUpdateAvailable,
                        onCheckedChange = onToggleSimulateUpdate,
                        modifier = Modifier.testTag("simulate_update_switch")
                    )
                }

                OutlinedButton(
                    onClick = onRunEvaluationCheck,
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().testTag("evaluate_scheduler_button")
                ) {
                    Text("Run Scheduler Check Now", color = LuminousAmber)
                }

                HorizontalDivider(color = BorderGoldSubtle.copy(alpha = 0.5f))
                Text("Recent App Event Log (${recentEvents.size})", style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                if (recentEvents.isEmpty()) {
                    Text("No events logged yet.", style = MaterialTheme.typography.bodySmall, color = MutedStarlight)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        recentEvents.take(25).forEach { ev ->
                            val timeStr = timeFormatter.format(Date(ev.timestampMs))
                            val metricText = ev.scoreOrMetric?.let { " [$it]" } ?: ""
                            Text(
                                text = "$timeStr · ${ev.type.wireName}$metricText${if (ev.detail.isNotBlank()) " — ${ev.detail}" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = IvoryInk.copy(alpha = 0.88f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = LuminousAmber)
            }
        }
    )
}
