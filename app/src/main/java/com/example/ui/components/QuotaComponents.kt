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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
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
        quota.byokActive -> "BYOK Direct"
        quota.ecoLiteMode -> "Eco Lite · ${quota.remaining}/${quota.dailyLimit}"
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
                        text = "${quota.remaining} standard AI credits left · Resets in ${quota.resetCountdownLabel()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = LuminousAmber
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (quota.ecoLiteMode) {
                    "Eco Lite Mode is active — using our fast lightweight model tier to stretch remaining credits."
                } else {
                    "Turn on Eco Lite Mode to use our fast lightweight AI tier and stretch your remaining quota further."
                },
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
                        Text("Switch to Eco Lite", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedButton(
                    onClick = onOpenPlan,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("View AI Plan & BYOK", style = MaterialTheme.typography.labelSmall)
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
                Text("Smart AI Recovery", style = MaterialTheme.typography.headlineSmall, color = LuminousAmber)
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = MutedStarlight)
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
                    text = "Today's Value Receipt: ${quota.valueReceiptSummary()} · Free allowance resets in ${quota.resetCountdownLabel()}.",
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
                        Text("Claim +3 Free Grace Credits (Once/Day)", fontWeight = FontWeight.Bold)
                    }
                }

                // Option 2: Retry with Eco Lite AI
                OutlinedButton(
                    onClick = { recovery.onRetryEcoLite() },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, JadeEmerald.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth().testTag("recovery_eco_lite_button")
                ) {
                    Icon(Icons.Rounded.Eco, null, tint = JadeEmerald, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Retry with Eco Lite AI", color = JadeEmerald)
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
                    Text("Use Instant Local Reflex (0 Credits)", color = LuminousAmber)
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
                    Text("Have your own Gemini API key? Use BYOK →", color = AstralViolet)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Wait (${quota.resetCountdownLabel()})") }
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
    var byokInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = ChampagneGold, modifier = Modifier.size(20.dp))
                Text("AI Usage Plan & BYOK", style = MaterialTheme.typography.headlineSmall, color = LuminousAmber)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Value Receipt & Meter
                Surface(
                    color = DeepCelestial,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderGoldSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("TODAY'S AI VALUE RECEIPT", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        Spacer(Modifier.height(4.dp))
                        Text(quota.valueReceiptSummary(), style = MaterialTheme.typography.bodyMedium, color = IvoryInk)
                        Spacer(Modifier.height(8.dp))
                        MetricProgressBar(
                            label = if (quota.byokActive) "BYOK Direct Pass-Through" else "Daily Starter Cloud Allowance",
                            score = if (quota.byokActive) 100 else ((quota.remaining.toFloat() / quota.dailyLimit.coerceAtLeast(1)) * 100f).toInt(),
                            barColor = if (quota.byokActive) AstralViolet else if (quota.isSoftNudgeActive) LuminousAmber else JadeEmerald,
                            trailingText = if (quota.byokActive) "Unlimited" else "${quota.remaining}/${quota.dailyLimit} left"
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Resets automatically in ${quota.resetCountdownLabel()} · Cascades today: ${quota.fallbackCascadeCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedStarlight
                        )
                    }
                }

                // Eco Lite Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Eco Lite AI Mode", style = MaterialTheme.typography.titleSmall, color = IvoryInk)
                        Text(
                            text = "Uses lightweight Gemini 3.5 Flash-Lite for faster replies and higher free-tier headroom.",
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

                // One-time Grace Credits button
                if (!quota.graceClaimed && !quota.byokActive) {
                    OutlinedButton(
                        onClick = onClaimGrace,
                        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().testTag("plan_claim_grace_button")
                    ) {
                        Icon(Icons.Rounded.Redeem, null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Claim +3 Free Grace Credits Today", color = LuminousAmber)
                    }
                }

                HorizontalDivider(color = BorderGoldSubtle.copy(alpha = 0.6f))

                // AI Response Language Toggle (English / Tiếng Việt)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Translate, null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                        Text("AI RESPONSE LANGUAGE", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AiLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = selectedLanguage == lang,
                                onClick = { onSelectLanguage(lang) },
                                label = { Text("${lang.shortLabel} · ${lang.displayLabel}", style = MaterialTheme.typography.labelMedium) },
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

                // 3-Tier Resilience Summary
                Text("3-TIER ZERO-WALL RESILIENCE", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                Text(
                    text = "• Tier 1: Gemini 3.8 Flash (primary keyless AI via App Check)\n" +
                        "• Tier 2: Gemini 3.5 Flash-Lite (auto-cascade at 80% or 429)\n" +
                        "• Tier 3: Instant Local Reflex (0-credit offline fallback — never blocks your charts, Tarot, I Ching, or Dreams)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedStarlight
                )

                HorizontalDivider(color = BorderGoldSubtle.copy(alpha = 0.6f))

                // Optional BYOK Section (Hardware-Backed Android Keystore AES-256-GCM)
                Text("OPTIONAL BYOK (KEYSTORE ENCRYPTED)", style = MaterialTheme.typography.labelSmall, color = AstralViolet)
                Text(
                    text = if (quota.byokActive) {
                        "Active encrypted key on this device: ${quota.maskedByokKey}. Requests go directly to Gemini using your key (bypassing daily app limits)."
                    } else {
                        "Completely optional — Astral Ink works keyless out of the box. Power users can paste a personal Gemini API key here. Encrypted at rest with Android Keystore AES-256-GCM and never synced to cloud."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedStarlight
                )

                OutlinedTextField(
                    value = byokInput,
                    onValueChange = { if (it.length <= 120) byokInput = it },
                    label = { Text(if (quota.byokActive) "Replace Personal Gemini Key" else "Personal Gemini API Key (Optional)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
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
                            Text("Testing...")
                        } else {
                            Text("Test Key")
                        }
                    }
                    Button(
                        onClick = {
                            if (byokInput.isNotBlank()) {
                                onSaveByokKey(byokInput.trim())
                                byokInput = ""
                            }
                        },
                        enabled = byokInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = AstralViolet, contentColor = IvoryInk),
                        modifier = Modifier.weight(1f).testTag("save_byok_key_button")
                    ) {
                        Text("Save Key")
                    }
                }

                if (quota.byokActive) {
                    OutlinedButton(
                        onClick = {
                            byokInput = ""
                            onSaveByokKey(null)
                        },
                        modifier = Modifier.fillMaxWidth().testTag("clear_byok_key_button")
                    ) {
                        Text("Clear Saved Personal Key")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done", color = ChampagneGold) }
        }
    )
}
