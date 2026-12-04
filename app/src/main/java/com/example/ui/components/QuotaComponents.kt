package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ai.AiLanguage
import com.example.data.ai.AiTierUsed
import com.example.data.ai.QuotaSnapshot
import com.example.ui.theme.AstralViolet
import com.example.ui.theme.BorderGoldSubtle
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepBronze
import com.example.ui.theme.DeepCelestial
import com.example.ui.theme.IvoryInk
import com.example.ui.theme.JadeEmerald
import com.example.ui.theme.LuminousAmber
import com.example.ui.theme.MutedStarlight
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.RoseQuartz
import com.example.ui.viewmodel.QuotaRecoveryContext

@Composable
fun AiTierBadge(tier: AiTierUsed, modifier: Modifier = Modifier) {
    val accent = when (tier) {
        AiTierUsed.PRIMARY_CLOUD -> ChampagneGold
        AiTierUsed.ECO_LITE_CLOUD -> JadeEmerald
        AiTierUsed.BYOK_DIRECT -> AstralViolet
        AiTierUsed.DEDUP_CACHE -> JadeEmerald
        AiTierUsed.LOCAL_REFLEX -> MutedStarlight
    }
    Surface(
        color = accent.copy(alpha = 0.16f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Text(
            text = tier.badgeLabel,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun QuotaStatusPill(
    quota: QuotaSnapshot,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label = when {
        quota.byokActive -> stringResource(R.string.quota_byok_direct)
        quota.ecoLiteMode -> "Eco · ${quota.remaining}/${quota.dailyLimit}"
        else -> "${quota.remaining}/${quota.dailyLimit} AI"
    }
    val tint = when {
        quota.byokActive -> AstralViolet
        quota.isExhausted -> RoseQuartz
        quota.isSoftNudgeActive -> LuminousAmber
        quota.ecoLiteMode -> JadeEmerald
        else -> ChampagneGold
    }
    Surface(
        color = DeepCelestial.copy(alpha = 0.9f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.55f)),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("quota_status_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (quota.byokActive) Icons.Rounded.Key else if (quota.ecoLiteMode) Icons.Rounded.Eco else Icons.Rounded.Bolt,
                contentDescription = "AI quota status",
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = IvoryInk)
        }
    }
}

/**
 * Stage 1 (80% Usage): Soft Nudge Banner with exact remaining credits, reset countdown, and 1-tap Eco Lite switch.
 */
@Composable
fun QuotaSoftNudgeBanner(
    quota: QuotaSnapshot,
    onEnableEcoLite: () -> Unit,
    onOpenPlan: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!quota.isSoftNudgeActive) return

    Surface(
        color = DeepBronze.copy(alpha = 0.85f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, LuminousAmber.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("quota_soft_nudge_banner")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Schedule, null, tint = LuminousAmber, modifier = Modifier.size(16.dp))
                    Text(
                        text = stringResource(R.string.quota_nudge_left, quota.remaining, quota.resetCountdownLabel()),
                        style = MaterialTheme.typography.labelMedium,
                        color = LuminousAmber
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(if (quota.ecoLiteMode) R.string.quota_eco_active else R.string.quota_eco_suggest),
                style = MaterialTheme.typography.bodySmall,
                color = IvoryInk.copy(alpha = 0.9f)
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!quota.ecoLiteMode) {
                    Button(
                        onClick = onEnableEcoLite,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = JadeEmerald, contentColor = ObsidianNight),
                        modifier = Modifier.testTag("nudge_enable_eco_lite_button")
                    ) {
                        Icon(Icons.Rounded.Eco, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(stringResource(R.string.quota_switch_eco), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedButton(
                    onClick = onOpenPlan,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(stringResource(R.string.quota_view_plan), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

/**
 * Stage 2 (100% Limit or 429 Rate Limit): Self-Serve Smart Quota Recovery Dialog with 4 low-friction recovery paths.
 */
@Composable
fun SmartQuotaRecoveryDialog(
    recovery: QuotaRecoveryContext,
    quota: QuotaSnapshot,
    onClaimGrace: () -> Unit,
    onOpenPlanAndByok: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.recovery_title), style = MaterialTheme.typography.headlineSmall, color = LuminousAmber)
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close), tint = MutedStarlight)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = recovery.reason,
                    style = MaterialTheme.typography.bodyMedium,
                    color = IvoryInk
                )
                Text(
                    text = "${quota.valueReceiptSummary()} · ${quota.resetCountdownLabel()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedStarlight
                )

                // Option 1: Claim +3 One-Time Grace Credits
                if (!quota.graceClaimed) {
                    Button(
                        onClick = onClaimGrace,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = ObsidianNight),
                        modifier = Modifier.fillMaxWidth().testTag("recovery_claim_grace_button")
                    ) {
                        Icon(Icons.Rounded.Redeem, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.recovery_claim_grace), fontWeight = FontWeight.Bold)
                    }
                }

                // Option 2: Retry with Eco Lite AI (only when rate-limited or credits remain so it never loops on 0 credits)
                if (recovery.isRateLimited || quota.remaining > 0) {
                    OutlinedButton(
                        onClick = { recovery.onRetryEcoLite() },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, JadeEmerald.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth().testTag("recovery_eco_lite_button")
                    ) {
                        Icon(Icons.Rounded.Eco, null, tint = JadeEmerald, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.recovery_retry_eco), color = JadeEmerald)
                    }
                }

                // Option 3: Zero-Quota Local Reflex Fallback (0 cloud credits)
                OutlinedButton(
                    onClick = { recovery.onRunLocalFallback() },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().testTag("recovery_local_reflex_button")
                ) {
                    Icon(Icons.Rounded.OfflineBolt, null, tint = LuminousAmber, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.recovery_local_reflex), color = LuminousAmber)
                }

                // Option 4: Personal BYOK Key / AI Plan
                TextButton(
                    onClick = {
                        onDismiss()
                        onOpenPlanAndByok()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("recovery_open_byok_button")
                ) {
                    Icon(Icons.Rounded.Key, null, tint = AstralViolet, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.recovery_use_byok), color = AstralViolet)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.recovery_wait, quota.resetCountdownLabel())) }
        }
    )
}

/**
 * Full AI Plan, Daily Value Receipt, Eco Lite Toggle, Grace Credits & Optional Device-Only BYOK Dialog.
 */
@Composable
fun AiPlanAndByokDialog(
    quota: QuotaSnapshot,
    selectedLanguage: AiLanguage,
    byokVerifyStatus: String?,
    byokVerifying: Boolean,
    onSelectLanguage: (AiLanguage) -> Unit,
    onToggleEcoLite: (Boolean) -> Unit,
    onClaimGrace: () -> Unit,
    onVerifyByokKey: (String?) -> Unit,
    onSaveByokKey: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val byokFieldState = rememberTextFieldState()
    val byokInput = byokFieldState.text.toString()
    LaunchedEffect(byokInput) {
        if (byokInput.length > 120) {
            byokFieldState.edit { replace(120, length, "") }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = ChampagneGold, modifier = Modifier.size(20.dp))
                Text(stringResource(R.string.plan_title), style = MaterialTheme.typography.headlineSmall, color = LuminousAmber)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = DeepCelestial,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderGoldSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(stringResource(R.string.plan_receipt), style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        Spacer(Modifier.height(4.dp))
                        Text(quota.valueReceiptSummary(), style = MaterialTheme.typography.bodyMedium, color = IvoryInk)
                        Spacer(Modifier.height(8.dp))
                        MetricProgressBar(
                            label = if (quota.byokActive) stringResource(R.string.quota_byok_direct) else stringResource(R.string.quota_view_plan),
                            score = if (quota.byokActive) 100 else ((quota.remaining.toFloat() / quota.dailyLimit.coerceAtLeast(1)) * 100f).toInt(),
                            barColor = if (quota.byokActive) AstralViolet else if (quota.isSoftNudgeActive) LuminousAmber else JadeEmerald,
                            trailingText = if (quota.byokActive) "∞" else "${quota.remaining}/${quota.dailyLimit}"
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.plan_eco_title), style = MaterialTheme.typography.titleSmall, color = IvoryInk)
                        Text(
                            text = stringResource(R.string.plan_eco_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedStarlight
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = quota.ecoLiteMode,
                        onCheckedChange = onToggleEcoLite,
                        colors = SwitchDefaults.colors(checkedThumbColor = ObsidianNight, checkedTrackColor = JadeEmerald),
                        modifier = Modifier.testTag("eco_lite_switch")
                    )
                }

                if (!quota.graceClaimed && !quota.byokActive) {
                    OutlinedButton(
                        onClick = onClaimGrace,
                        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().testTag("plan_claim_grace_button")
                    ) {
                        Icon(Icons.Rounded.Redeem, null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.recovery_claim_grace), color = LuminousAmber)
                    }
                }

                HorizontalDivider(color = BorderGoldSubtle.copy(alpha = 0.6f))

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Translate, null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                        Text(stringResource(R.string.plan_language), style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AiLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = selectedLanguage == lang,
                                onClick = { onSelectLanguage(lang) },
                                label = {
                                    Text(
                                        text = "${lang.shortLabel} · ${lang.displayLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ChampagneGold.copy(alpha = 0.24f),
                                    selectedLabelColor = LuminousAmber
                                ),
                                modifier = Modifier.testTag("ai_lang_${lang.code.lowercase()}")
                            )
                        }
                    }
                }

                HorizontalDivider(color = BorderGoldSubtle.copy(alpha = 0.6f))

                Text(stringResource(R.string.plan_byok_title), style = MaterialTheme.typography.labelSmall, color = AstralViolet)
                if (quota.byokActive) {
                    Text(
                        text = quota.maskedByokKey,
                        style = MaterialTheme.typography.bodySmall,
                        color = JadeEmerald
                    )
                }

                OutlinedSecureTextField(
                    state = byokFieldState,
                    label = { Text(stringResource(R.string.plan_byok_label)) },
                    modifier = Modifier.fillMaxWidth().testTag("byok_key_input")
                )

                if (byokVerifyStatus != null) {
                    val isOk = byokVerifyStatus.startsWith("Key verified") || byokVerifyStatus.startsWith("Key recognized")
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isOk) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = JadeEmerald, modifier = Modifier.size(15.dp))
                        }
                        Text(
                            text = byokVerifyStatus,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isOk) JadeEmerald else RoseQuartz
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onVerifyByokKey(byokInput.trim().takeIf { it.isNotEmpty() }) },
                        enabled = !byokVerifying && (byokInput.isNotBlank() || quota.byokActive),
                        modifier = Modifier.weight(1f).testTag("verify_byok_key_button")
                    ) {
                        if (byokVerifying) {
                            CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = JadeEmerald)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.plan_testing))
                        } else {
                            Text(stringResource(R.string.plan_test_key))
                        }
                    }
                    Button(
                        onClick = {
                            if (byokInput.isNotBlank()) {
                                onSaveByokKey(byokInput.trim())
                                byokFieldState.clearText()
                            }
                        },
                        enabled = byokInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = AstralViolet, contentColor = IvoryInk),
                        modifier = Modifier.weight(1f).testTag("save_byok_key_button")
                    ) {
                        Text(stringResource(R.string.plan_save_key))
                    }
                }

                if (quota.byokActive) {
                    OutlinedButton(
                        onClick = {
                            byokFieldState.clearText()
                            onSaveByokKey(null)
                        },
                        modifier = Modifier.fillMaxWidth().testTag("clear_byok_key_button")
                    ) {
                        Text(stringResource(R.string.plan_clear_key))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_done), color = ChampagneGold) }
        }
    )
}
