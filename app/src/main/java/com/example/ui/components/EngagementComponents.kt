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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.analytics.AutoSuggestionType
import com.example.data.analytics.EngagementStatsSnapshot
import com.example.data.analytics.LoggedAppEvent
import com.example.domain.engagement.AppUpdateAvailability
import com.example.domain.engagement.AutoSuggestionEngine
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
        AutoSuggestionType.UPDATE_APP -> stringResource(R.string.suggest_update_title, suggestion.updateInfo.latestVersionName)
        AutoSuggestionType.RATE_APP -> stringResource(R.string.suggest_rate_title)
        AutoSuggestionType.SHARE_APP -> stringResource(R.string.suggest_share_title)
    }
    val body = when (suggestion.type) {
        AutoSuggestionType.UPDATE_APP -> stringResource(R.string.suggest_update_body, suggestion.updateInfo.latestVersionName)
        AutoSuggestionType.RATE_APP -> stringResource(R.string.suggest_rate_body)
        AutoSuggestionType.SHARE_APP -> stringResource(R.string.suggest_share_body)
    }
    val acceptLabel = when (suggestion.type) {
        AutoSuggestionType.UPDATE_APP -> stringResource(R.string.suggest_update_cta)
        AutoSuggestionType.RATE_APP -> stringResource(R.string.suggest_rate_cta)
        AutoSuggestionType.SHARE_APP -> stringResource(R.string.suggest_share_cta)
    }
    val laterLabel = stringResource(R.string.action_later)
    val optOutLabel = when (suggestion.type) {
        AutoSuggestionType.UPDATE_APP -> stringResource(R.string.suggest_update_skip, suggestion.updateInfo.latestVersionName)
        AutoSuggestionType.RATE_APP, AutoSuggestionType.SHARE_APP -> stringResource(R.string.action_dont_ask)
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
                    text = stringResource(R.string.suggest_min_freq),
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
    onDismiss: () -> Unit,
    showDebugControls: Boolean = BuildConfig.DEBUG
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
                Text(stringResource(R.string.inspector_title), style = MaterialTheme.typography.headlineSmall, color = LuminousAmber)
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
                        Text(stringResource(R.string.inspector_check_update), style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onManualShareApp,
                        border = BorderStroke(1.dp, BorderGoldSubtle),
                        modifier = Modifier.testTag("manual_share_app_button")
                    ) {
                        Icon(Icons.Rounded.Share, null, tint = RoseQuartz, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.suggest_share_cta), style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onManualRateApp,
                        border = BorderStroke(1.dp, BorderGoldSubtle),
                        modifier = Modifier.testTag("manual_rate_app_button")
                    ) {
                        Icon(Icons.Rounded.StarRate, null, tint = LuminousAmber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.suggest_rate_cta), style = MaterialTheme.typography.labelMedium)
                    }
                }

                if (showDebugControls) {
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
                            Text(stringResource(R.string.inspector_scheduler), style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                            Text(
                                text = "v${updateInfo.installedVersionName} · #${stats.sessionCount} · ${elapsedSec}s · ${stats.distinctActiveDaysCount}d",
                                style = MaterialTheme.typography.bodySmall,
                                color = IvoryInk
                            )
                            Text(
                                text = "Ops: ${stats.totalPositiveActions} (${stats.currentSessionPositiveActions}) · 30d: ${stats.promptsInLast30Days(nowMs)}/${AutoSuggestionEngine.MAX_PROMPTS_PER_30_DAYS}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedStarlight
                            )
                            val gateSummary = decision.globalBlockReason
                                ?: decision.selectedSuggestion?.let { "${it.displayName} (${decision.selectedScore}/100)" }
                                ?: decision.selectedReason
                            Text(
                                text = gateSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (decision.selectedSuggestion != null) JadeEmerald else LuminousAmber
                            )
                            decision.channelBreakdown.forEach { ch ->
                                Text(
                                    text = "• ${ch.type.displayName}: ${if (ch.eligible) "${ch.score}" else "blocked"} (${ch.reason})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedStarlight
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.inspector_sim_update),
                            style = MaterialTheme.typography.bodySmall,
                            color = IvoryInk,
                            modifier = Modifier.weight(1f)
                        )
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
                        Text(stringResource(R.string.inspector_run_check), color = LuminousAmber)
                    }

                    HorizontalDivider(color = BorderGoldSubtle.copy(alpha = 0.5f))
                    Text(stringResource(R.string.inspector_events, recentEvents.size), style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                    if (recentEvents.isEmpty()) {
                        Text(stringResource(R.string.inspector_no_events), style = MaterialTheme.typography.bodySmall, color = MutedStarlight)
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
                } else {
                    HorizontalDivider(color = BorderGoldSubtle.copy(alpha = 0.5f))
                    Text(
                        text = stringResource(R.string.settings_version, updateInfo.installedVersionName),
                        style = MaterialTheme.typography.bodySmall,
                        color = IvoryInk
                    )
                    Text(
                        text = stringResource(R.string.suggest_min_freq),
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedStarlight
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close), color = LuminousAmber)
            }
        }
    )
}
