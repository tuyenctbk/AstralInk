package com.example.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Shop
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.analytics.AppEventType
import com.example.domain.donation.DonationConfig
import com.example.domain.donation.DonationLauncher
import com.example.domain.donation.DonationMethod
import com.example.domain.donation.PayPalPreset
import com.example.domain.donation.QrCodeGenerator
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

/**
 * Placement 1: Persistent top header action icon / Active Supporter badge.
 */
@Composable
fun HeaderSupportAction(
    isActiveSupporter: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "supporter_heart_pulse")
    val heartScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isActiveSupporter) 1.14f else 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "heart_scale"
    )

    if (isActiveSupporter) {
        Box(
            modifier = modifier
                .defaultMinSize(minHeight = 48.dp)
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onClick)
                .testTag("active_supporter_badge"),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = JadeEmerald.copy(alpha = 0.18f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, JadeEmerald.copy(alpha = 0.65f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = stringResource(R.string.support_active_badge),
                        tint = JadeEmerald,
                        modifier = Modifier
                            .size(14.dp)
                            .scale(heartScale)
                    )
                    Text(
                        text = stringResource(R.string.support_active_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = IvoryInk,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    } else {
        Box(
            modifier = modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onClick)
                .testTag("header_support_button"),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = DeepCelestial.copy(alpha = 0.88f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, RoseQuartz.copy(alpha = 0.55f))
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Coffee,
                        contentDescription = stringResource(R.string.support_dev_title),
                        tint = RoseQuartz,
                        modifier = Modifier
                            .size(15.dp)
                            .scale(heartScale)
                    )
                }
            }
        }
    }
}

/**
 * Placement 2: Home Screen Compact Banner (3+ ops, 3+ sessions, 2+ days installed; 14d cooldown on dismiss).
 */
@Composable
fun HomeDonationBanner(
    visible: Boolean,
    onSupportClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(260)) + expandVertically(),
        exit = fadeOut(tween(200)) + shrinkVertically(),
        modifier = modifier
    ) {
        Surface(
            color = DeepCelestial,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, RoseQuartz.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_donation_banner")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = RoseQuartz.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Coffee,
                            contentDescription = null,
                            tint = RoseQuartz,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.support_banner_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = IvoryInk
                    )
                    Text(
                        text = stringResource(R.string.support_banner_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedStarlight
                    )
                }
                Button(
                    onClick = onSupportClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ChampagneGold,
                        contentColor = ObsidianNight
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("home_donation_banner_cta")
                ) {
                    Text(stringResource(R.string.support_cta), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("home_donation_banner_dismiss")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = MutedStarlight,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Placement 3: Post-Operation Value Realization Card shown below completed task outputs.
 */
@Composable
fun PostOperationSupportCard(
    visible: Boolean,
    taskLabel: String,
    onSupportClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(240)) + expandVertically(),
        exit = fadeOut(tween(180)) + shrinkVertically(),
        modifier = modifier
    ) {
        Surface(
            color = DeepBronze.copy(alpha = 0.55f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.42f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("post_op_support_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Coffee,
                    contentDescription = null,
                    tint = LuminousAmber,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.support_postop_title, taskLabel),
                        style = MaterialTheme.typography.labelMedium,
                        color = LuminousAmber
                    )
                    Text(
                        text = stringResource(R.string.support_postop_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = IvoryInk.copy(alpha = 0.88f)
                    )
                }
                TextButton(
                    onClick = onSupportClick,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("post_op_support_cta")
                ) {
                    Text(stringResource(R.string.support_tip_jar), color = ChampagneGold, fontWeight = FontWeight.Bold)
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("post_op_support_dismiss")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = MutedStarlight,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/**
 * Placement 4: Milestone Achievement Card (10, 25, 50 core operations completed).
 */
@Composable
fun MilestoneCelebrationCard(
    milestone: Int?,
    onSupportClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = milestone != null,
        enter = fadeIn(tween(260)) + expandVertically(),
        exit = fadeOut(tween(180)) + shrinkVertically(),
        modifier = modifier
    ) {
        val count = milestone ?: return@AnimatedVisibility
        Surface(
            color = DeepCelestial,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.2.dp, JadeEmerald.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("milestone_celebration_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = JadeEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.support_milestone_title, count),
                            style = MaterialTheme.typography.titleSmall,
                            color = JadeEmerald
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("milestone_dismiss_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close), tint = MutedStarlight, modifier = Modifier.size(18.dp))
                    }
                }
                Text(
                    text = stringResource(R.string.support_milestone_desc, count),
                    style = MaterialTheme.typography.bodySmall,
                    color = IvoryInk.copy(alpha = 0.9f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onSupportClick,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = ObsidianNight),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("milestone_support_cta")
                    ) {
                        Icon(Icons.Rounded.Coffee, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.support_dev_title), fontWeight = FontWeight.Bold)
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.action_later), color = MutedStarlight)
                    }
                }
            }
        }
    }
}

/**
 * Placement 5: Dedicated Permanent "Support Development" Section in Settings / Account (BondsScreen).
 */
@Composable
fun SettingsSupportDevelopmentCard(
    isActiveSupporter: Boolean,
    supporterChannel: String,
    onOpenDonationDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    CelestialCard(
        modifier = modifier.testTag("settings_support_development_card"),
        highlighted = isActiveSupporter
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isActiveSupporter) Icons.Rounded.Verified else Icons.Rounded.Favorite,
                    contentDescription = null,
                    tint = if (isActiveSupporter) JadeEmerald else RoseQuartz,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.support_dev_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = LuminousAmber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                color = if (isActiveSupporter) JadeEmerald.copy(alpha = 0.18f) else DeepCelestial,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    1.dp,
                    if (isActiveSupporter) JadeEmerald.copy(alpha = 0.6f) else BorderGoldSubtle
                )
            ) {
                Text(
                    text = if (isActiveSupporter) stringResource(R.string.support_active_badge) else "100% Ad-Free",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isActiveSupporter) JadeEmerald else ChampagneGold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        val descText = when {
            isActiveSupporter -> stringResource(R.string.support_dev_thanks)
            DonationConfig.isPayPalConfigured || DonationConfig.isKofiConfigured -> stringResource(R.string.support_dev_desc)
            else -> "100% ad-free & privacy-first. Support independent development via Google Play."
        }
        Text(
            text = descText,
            style = MaterialTheme.typography.bodySmall,
            color = MutedStarlight
        )
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onOpenDonationDialog,
            border = BorderStroke(1.dp, RoseQuartz.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("settings_open_donation_button")
        ) {
            Icon(Icons.Rounded.Coffee, null, tint = RoseQuartz, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (isActiveSupporter) stringResource(R.string.support_auto_cta) else stringResource(R.string.support_buy_coffee),
                color = IvoryInk
            )
        }
    }
}

/**
 * Placement 6: Smart Auto-Prompt Dialog triggered only after 7+ positive operations & 30d cooldown.
 */
@Composable
fun DonationAutoPromptDialog(
    totalOperations: Int,
    onExploreSupport: () -> Unit,
    onDismissLater: () -> Unit,
    onOptOut: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissLater,
        containerColor = DeepCelestial,
        modifier = Modifier.testTag("donation_auto_prompt_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = RoseQuartz.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RoseQuartz.copy(alpha = 0.45f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Coffee,
                        contentDescription = "Support Astral Ink",
                        tint = RoseQuartz,
                        modifier = Modifier.padding(8.dp).size(22.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.support_auto_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = IvoryInk
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.support_auto_body, totalOperations),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedStarlight
                )
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onExploreSupport,
                    colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = ObsidianNight),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("donation_auto_prompt_accept")
                ) {
                    Text(stringResource(R.string.support_auto_cta), fontWeight = FontWeight.Bold)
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
                            .testTag("donation_auto_prompt_opt_out")
                    ) {
                        Text(stringResource(R.string.action_dont_ask), style = MaterialTheme.typography.labelMedium, color = MutedStarlight)
                    }
                    TextButton(
                        onClick = onDismissLater,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("donation_auto_prompt_later")
                    ) {
                        Text(stringResource(R.string.action_later), style = MaterialTheme.typography.labelLarge, color = LuminousAmber)
                    }
                }
            }
        },
        dismissButton = null
    )
}

/**
 * Multi-Channel Donation Dialog supporting PayPal ($3/$5/$10/Any + Live QR + Copy/Share),
 * Ko-fi Tip Jar (Intent.ACTION_VIEW + clipboard fallback), and Activity-safe Google Play Support.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DonationDialog(
    isActiveSupporter: Boolean,
    supporterChannel: String,
    onSupporterActivated: (channel: String) -> Unit,
    onStatusMessage: (String) -> Unit,
    onLogEvent: (AppEventType, String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val methods = remember { DonationConfig.availableMethods }
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedPreset by remember { mutableStateOf(PayPalPreset.FIVE) }
    var customAmountStr by remember { mutableStateOf("") }
    var localFeedback by remember { mutableStateOf<String?>(null) }

    val customUsd = customAmountStr.toIntOrNull()?.takeIf { it in 1..500 }
    val paypalUrl = remember(selectedPreset, customUsd) {
        DonationConfig.buildPayPalUrl(selectedPreset, customUsd)
    }
    val kofiUrl = remember { DonationConfig.buildKofiUrl() }

    val qrBitmap = remember(paypalUrl) {
        if (paypalUrl.isBlank()) {
            null
        } else {
            runCatching {
                QrCodeGenerator.renderQrBitmap(
                    content = paypalUrl,
                    targetPixels = 480,
                    quietZoneModules = 4,
                    darkColor = AndroidColor.parseColor("#0B1021"),
                    lightColor = AndroidColor.WHITE
                ).asImageBitmap()
            }.getOrNull()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepCelestial,
        modifier = Modifier.testTag("donation_dialog"),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isActiveSupporter) Icons.Rounded.Verified else Icons.Rounded.Coffee,
                        contentDescription = null,
                        tint = if (isActiveSupporter) JadeEmerald else RoseQuartz,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = if (isActiveSupporter) stringResource(R.string.support_active_badge) else stringResource(R.string.support_dialog_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = LuminousAmber
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close), tint = MutedStarlight)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isActiveSupporter) {
                    Surface(
                        color = JadeEmerald.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, JadeEmerald.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = JadeEmerald, modifier = Modifier.size(18.dp))
                            Text(
                                text = stringResource(R.string.support_dev_thanks),
                                style = MaterialTheme.typography.bodySmall,
                                color = IvoryInk
                            )
                        }
                    }
                }

                if (methods.size > 1) {
                    PrimaryTabRow(
                        selectedTabIndex = selectedTab.coerceIn(0, methods.lastIndex),
                        containerColor = ObsidianNight,
                        contentColor = ChampagneGold
                    ) {
                        methods.forEachIndexed { idx, method ->
                            Tab(
                                selected = selectedTab == idx,
                                onClick = {
                                    selectedTab = idx
                                    localFeedback = null
                                    onLogEvent(AppEventType.DONATION_METHOD_SELECTED, method.key)
                                },
                                modifier = Modifier.testTag("donation_tab_${method.key}"),
                                text = {
                                    Text(
                                        text = when (method) {
                                            DonationMethod.PAYPAL -> "PayPal QR"
                                            DonationMethod.KOFI -> "Ko-fi"
                                            DonationMethod.GOOGLE_PLAY -> "Play Store"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selectedTab == idx) LuminousAmber else MutedStarlight,
                                        maxLines = 1
                                    )
                                }
                            )
                        }
                    }
                }

                val activeMethod = methods[selectedTab.coerceIn(0, methods.lastIndex)]
                AnimatedContent(
                    targetState = activeMethod,
                    transitionSpec = {
                        val dir = if (methods.indexOf(targetState) > methods.indexOf(initialState)) 1 else -1
                        (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 8 * dir }) togetherWith
                            (fadeOut(tween(160)) +
                                slideOutHorizontally(tween(160)) { -it / 8 * dir })
                    },
                    label = "donation_channel_transition"
                ) { currentMethod ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (currentMethod) {
                    DonationMethod.PAYPAL -> {
                        // PayPal & Live QR Code Channel
                        Text(
                            text = "Select a coffee preset to update the live PayPal QR code & deep link:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedStarlight
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PayPalPreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = selectedPreset == preset,
                                    onClick = {
                                        selectedPreset = preset
                                        localFeedback = null
                                    },
                                    label = { Text(preset.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ChampagneGold.copy(alpha = 0.24f),
                                        selectedLabelColor = LuminousAmber
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("paypal_preset_${preset.name.lowercase()}")
                                )
                            }
                        }

                        if (selectedPreset == PayPalPreset.ANY) {
                            OutlinedTextField(
                                value = customAmountStr,
                                onValueChange = { if (it.length <= 3) customAmountStr = it.filter(Char::isDigit) },
                                label = { Text("Optional USD amount (leave blank for any)") },
                                placeholder = { Text("e.g. 15") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("paypal_custom_amount_input")
                            )
                        }

                        // Live QR Card (High-Contrast White Quiet Zone for reliable scanning)
                        Surface(
                            color = ObsidianNight.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, BorderGoldSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.QrCode2, null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = stringResource(R.string.support_paypal_scan),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChampagneGold
                                    )
                                }

                                if (qrBitmap != null) {
                                    Surface(
                                        color = Color.White,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(2.dp, ChampagneGold.copy(alpha = 0.8f))
                                    ) {
                                        Image(
                                            bitmap = qrBitmap,
                                            contentDescription = "Live PayPal donation QR code for $paypalUrl",
                                            filterQuality = FilterQuality.None,
                                            modifier = Modifier
                                                .size(178.dp)
                                                .padding(8.dp)
                                                .testTag("paypal_live_qr_image")
                                        )
                                    }
                                }

                                // Direct Copy & Share Link Box
                                Surface(
                                    color = DeepCelestial,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, BorderGoldSubtle),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = paypalUrl,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                            color = IvoryInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f).testTag("paypal_url_box")
                                        )
                                        IconButton(
                                            onClick = {
                                                val copied = DonationLauncher.copyToClipboard(context, "PayPal Link", paypalUrl)
                                                localFeedback = if (copied) "PayPal link copied!" else "Could not copy link."
                                                onLogEvent(AppEventType.DONATION_LINK_LAUNCHED, "paypal_copy")
                                            },
                                            modifier = Modifier.size(48.dp).testTag("paypal_copy_button")
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy PayPal link", tint = ChampagneGold, modifier = Modifier.size(17.dp))
                                        }
                                        IconButton(
                                            onClick = {
                                                val res = DonationLauncher.shareDonationLink(context, paypalUrl)
                                                localFeedback = res.message
                                                onLogEvent(AppEventType.DONATION_LINK_LAUNCHED, "paypal_share")
                                            },
                                            modifier = Modifier.size(48.dp).testTag("paypal_share_button")
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = "Share PayPal link", tint = RoseQuartz, modifier = Modifier.size(17.dp))
                                        }
                                    }
                                }

                                Button(
                                    onClick = {
                                        val outcome = DonationLauncher.openExternalUrl(
                                            context = context,
                                            url = paypalUrl,
                                            clipboardLabel = "PayPal Link",
                                            platformName = "PayPal"
                                        )
                                        localFeedback = outcome.message
                                        onStatusMessage(outcome.message)
                                        onLogEvent(AppEventType.DONATION_LINK_LAUNCHED, "paypal_open:${selectedPreset.label}")
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ChampagneGold,
                                        contentColor = ObsidianNight
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("paypal_open_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.support_paypal_open, selectedPreset.label),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    DonationMethod.KOFI -> {
                        // Ko-fi Web Platform Channel
                        Surface(
                            color = ObsidianNight.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, BorderGoldSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Coffee, null, tint = RoseQuartz, modifier = Modifier.size(20.dp))
                                    Text("Ko-fi Indie Tip Jar", style = MaterialTheme.typography.titleMedium, color = LuminousAmber)
                                }
                                Text(
                                    text = "Familiar tip jar for open-source & independent mobile supporters. Opens directly in your browser (with automatic clipboard backup if no browser is present).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedStarlight
                                )
                                Surface(
                                    color = DeepCelestial,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, BorderGoldSubtle),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = kofiUrl,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                            color = IvoryInk,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                val ok = DonationLauncher.copyToClipboard(context, "Ko-fi Link", kofiUrl)
                                                localFeedback = if (ok) "Ko-fi link copied!" else "Unable to copy Ko-fi link."
                                                onLogEvent(AppEventType.DONATION_LINK_LAUNCHED, "kofi_copy")
                                            },
                                            modifier = Modifier.size(48.dp).testTag("kofi_copy_button")
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Ko-fi URL", tint = ChampagneGold, modifier = Modifier.size(17.dp))
                                        }
                                    }
                                }
                                Button(
                                    onClick = {
                                        val outcome = DonationLauncher.openExternalUrl(
                                            context = context,
                                            url = kofiUrl,
                                            clipboardLabel = "Ko-fi Link",
                                            platformName = "Ko-fi"
                                        )
                                        localFeedback = outcome.message
                                        onStatusMessage(outcome.message)
                                        onLogEvent(AppEventType.DONATION_LINK_LAUNCHED, "kofi_open")
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = RoseQuartz, contentColor = ObsidianNight),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("kofi_open_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.support_kofi_open), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    DonationMethod.GOOGLE_PLAY -> {
                        // Activity-Safe Google Play Support & Active Supporter Verification
                        Surface(
                            color = ObsidianNight.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, BorderGoldSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Shop, null, tint = JadeEmerald, modifier = Modifier.size(20.dp))
                                    Text("Google Play Store Support", style = MaterialTheme.typography.titleMedium, color = LuminousAmber)
                                }
                                Text(
                                    text = "Opens Astral Ink directly on Google Play to leave a review or support independent ad-free development.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedStarlight
                                )
                                Button(
                                    onClick = {
                                        val outcome = DonationLauncher.openGooglePlaySupport(context)
                                        localFeedback = outcome.message
                                        onStatusMessage(outcome.message)
                                        onLogEvent(AppEventType.DONATION_LINK_LAUNCHED, "google_play_store")
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = JadeEmerald, contentColor = ObsidianNight),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("play_store_support_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.support_play_open), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    }
                }
                }

                if (localFeedback != null) {
                    Text(
                        text = localFeedback!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = JadeEmerald,
                        modifier = Modifier.testTag("donation_feedback_text")
                    )
                }

                if (!isActiveSupporter) {
                    HorizontalDivider(color = BorderGoldSubtle.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Shield, null, tint = JadeEmerald, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Completed a tip or Play review? Unlock your Active Supporter badge & silence all reminders:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedStarlight,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val channelLabel = DonationMethod.entries.getOrNull(selectedTab)?.displayName ?: "Community"
                            onSupporterActivated(channelLabel)
                            localFeedback = "Active Supporter badge unlocked! Thank you."
                        },
                        border = BorderStroke(1.dp, JadeEmerald.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("activate_supporter_badge_button")
                    ) {
                        Icon(Icons.Rounded.Verified, null, tint = JadeEmerald, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.support_activate_badge), color = JadeEmerald)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.action_done), color = ChampagneGold)
            }
        }
    )
}
