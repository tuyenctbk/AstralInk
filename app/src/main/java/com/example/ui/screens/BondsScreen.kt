package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Widgets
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ai.QuotaSnapshot
import com.example.data.model.CompatibilityRecord
import com.example.domain.engine.BondType
import com.example.domain.engine.MultiLayerCompatibility
import com.example.domain.share.ShareCardRenderer
import com.example.ui.components.AiResponseCard
import com.example.ui.components.CelestialCard
import com.example.ui.components.MetricProgressBar
import com.example.ui.components.PostOperationSupportCard
import com.example.ui.components.QuotaStatusPill
import com.example.ui.components.ScoreRingGauge
import com.example.ui.components.SettingsSupportDevelopmentCard
import com.example.ui.components.StaggeredReveal
import com.example.ui.components.maxDaysInMonth
import com.example.ui.theme.AstralViolet
import com.example.ui.theme.BorderGoldSubtle
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.IvoryInk
import com.example.ui.theme.JadeEmerald
import com.example.ui.theme.LuminousAmber
import com.example.ui.theme.MutedStarlight
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.RoseQuartz
import com.example.ui.viewmodel.AiStreamState
import com.example.ui.viewmodel.DataUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BondsScreen(
    userName: String,
    userEmail: String?,
    isGuestMode: Boolean = false,
    quota: QuotaSnapshot,
    activeBond: MultiLayerCompatibility?,
    bondAiState: AiStreamState,
    historyState: DataUiState<List<CompatibilityRecord>>,
    onEvaluateBond: (String, Int, Int, Int, BondType, Boolean) -> Unit,
    onEvaluateBondLocal: (String, Int, Int, Int, BondType) -> Unit = { _, _, _, _, _ -> },
    onLoadSavedBond: (CompatibilityRecord) -> Unit,
    onDeleteSavedBond: (String) -> Unit,
    onOpenAiPlan: () -> Unit,
    onEditProfile: () -> Unit,
    onPinDailyWidget: () -> Unit = {},
    onSignInWithGoogle: () -> Unit = {},
    onSignOut: () -> Unit,
    onFlagAi: (reason: String, excerpt: String) -> Unit,
    onOpenEngagementInspector: () -> Unit = {},
    onCardShared: () -> Unit = {},
    isActiveSupporter: Boolean = false,
    supporterChannel: String = "",
    showPostOpSupportCard: Boolean = false,
    onOpenDonationDialog: () -> Unit = {},
    onDismissPostOpSupport: () -> Unit = {}
) {
    val context = LocalContext.current
    var partnerName by rememberSaveable { mutableStateOf("") }
    var yearStr by rememberSaveable { mutableStateOf("") }
    var monthStr by rememberSaveable { mutableStateOf("") }
    var dayStr by rememberSaveable { mutableStateOf("") }
    var selectedBondName by rememberSaveable { mutableStateOf(BondType.ROMANTIC.name) }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedBond = BondType.entries.firstOrNull { it.name == selectedBondName } ?: BondType.ROMANTIC

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth()) {
                Text(stringResource(R.string.bonds_kicker), style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                Text(stringResource(R.string.bonds_title), style = MaterialTheme.typography.headlineLarge, color = IvoryInk)
                Text(
                    text = stringResource(R.string.bonds_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedStarlight
                )
            }
        }

        // Bond Builder Form
        item {
            CelestialCard(modifier = Modifier.widthIn(max = 620.dp), highlighted = true) {
                OutlinedTextField(
                    value = partnerName,
                    onValueChange = { if (it.length <= 80) partnerName = it },
                    label = { Text(stringResource(R.string.bonds_partner_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("bond_partner_name_input")
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = yearStr,
                        onValueChange = { if (it.length <= 4) yearStr = it.filter(Char::isDigit) },
                        label = { Text(stringResource(R.string.label_year)) },
                        placeholder = { Text("YYYY") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1.3f).testTag("bond_year_input")
                    )
                    OutlinedTextField(
                        value = monthStr,
                        onValueChange = { if (it.length <= 2) monthStr = it.filter(Char::isDigit) },
                        label = { Text(stringResource(R.string.label_month)) },
                        placeholder = { Text("MM") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("bond_month_input")
                    )
                    OutlinedTextField(
                        value = dayStr,
                        onValueChange = { if (it.length <= 2) dayStr = it.filter(Char::isDigit) },
                        label = { Text(stringResource(R.string.label_day)) },
                        placeholder = { Text("DD") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("bond_day_input")
                    )
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BondType.entries.forEach { bond ->
                        FilterChip(
                            selected = selectedBond == bond,
                            onClick = { selectedBondName = bond.name },
                            label = { Text(bond.label, style = MaterialTheme.typography.bodySmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ChampagneGold.copy(alpha = 0.22f),
                                selectedLabelColor = LuminousAmber
                            )
                        )
                    }
                }
                if (validationError != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                Spacer(Modifier.height(12.dp))
                val isBondBusy = bondAiState is AiStreamState.Loading || bondAiState is AiStreamState.Streaming
                Button(
                    onClick = {
                        val y = yearStr.toIntOrNull()
                        val m = monthStr.toIntOrNull()
                        val d = dayStr.toIntOrNull()
                        when {
                            partnerName.isBlank() -> validationError = context.getString(R.string.err_enter_name)
                            y == null || y !in 1900..2100 -> validationError = context.getString(R.string.err_invalid_year)
                            m == null || m !in 1..12 -> validationError = context.getString(R.string.err_invalid_month)
                            d == null || d !in 1..maxDaysInMonth(y, m) -> validationError = context.getString(R.string.err_invalid_day, maxDaysInMonth(y, m))
                            else -> {
                                validationError = null
                                onEvaluateBond(partnerName.trim(), y, m, d, selectedBond, true)
                            }
                        }
                    },
                    enabled = !isBondBusy,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ChampagneGold,
                        contentColor = ObsidianNight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("evaluate_bond_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.bonds_evaluate), fontWeight = FontWeight.Bold)
                }
            }
        }

        // Active Bond Result + Shareable Aura Card
        if (activeBond != null) {
            item {
                CelestialCard(modifier = Modifier.widthIn(max = 620.dp), highlighted = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ScoreRingGauge(
                            score = activeBond.overallScore,
                            label = stringResource(R.string.bonds_harmony),
                            size = 104.dp,
                            accentColor = RoseQuartz
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(activeBond.bondType.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                            Text(activeBond.resonanceTitle, style = MaterialTheme.typography.headlineSmall, color = IvoryInk)
                            Text(
                                text = "$userName × ${activeBond.partnerName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = LuminousAmber
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricProgressBar(stringResource(R.string.charts_tab_astro), activeBond.astrologyScore, AstralViolet)
                        MetricProgressBar(stringResource(R.string.charts_tab_bazi), activeBond.baziScore, JadeEmerald)
                        MetricProgressBar(stringResource(R.string.charts_tab_num), activeBond.numerologyScore, ChampagneGold)
                    }

                    Spacer(Modifier.height(12.dp))
                    activeBond.highlights.forEach { hl ->
                        Text("• $hl", style = MaterialTheme.typography.bodySmall, color = MutedStarlight)
                        Spacer(Modifier.height(2.dp))
                    }

                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            ShareCardRenderer.shareCompatibilityCard(
                                context = context,
                                userName = userName,
                                partnerName = activeBond.partnerName,
                                bondLabel = activeBond.bondType.label,
                                overallScore = activeBond.overallScore,
                                resonanceTitle = activeBond.resonanceTitle,
                                astroScore = activeBond.astrologyScore,
                                baziScore = activeBond.baziScore,
                                numScore = activeBond.numerologyScore
                            )
                            onCardShared()
                        },
                        modifier = Modifier.fillMaxWidth().testTag("share_aura_card_button")
                    ) {
                        Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.bonds_share_aura))
                    }
                }
            }

            item {
                Column(modifier = Modifier.widthIn(max = 620.dp)) {
                    AiResponseCard(
                        title = stringResource(R.string.bonds_playbook_title),
                        state = bondAiState,
                        featureSource = "COMPATIBILITY",
                        onRetry = {
                            val y = (yearStr.toIntOrNull() ?: activeBond.partnerBirthYear).coerceIn(1900, 2100)
                            val m = (monthStr.toIntOrNull() ?: activeBond.partnerBirthMonth).coerceIn(1, 12)
                            val d = (dayStr.toIntOrNull() ?: activeBond.partnerBirthDay).coerceIn(1, maxDaysInMonth(y, m))
                            onEvaluateBond(partnerName.trim().ifBlank { activeBond.partnerName }, y, m, d, selectedBond, true)
                        },
                        onUseLocalReflex = {
                            val y = (yearStr.toIntOrNull() ?: activeBond.partnerBirthYear).coerceIn(1900, 2100)
                            val m = (monthStr.toIntOrNull() ?: activeBond.partnerBirthMonth).coerceIn(1, 12)
                            val d = (dayStr.toIntOrNull() ?: activeBond.partnerBirthDay).coerceIn(1, maxDaysInMonth(y, m))
                            onEvaluateBondLocal(partnerName.trim().ifBlank { activeBond.partnerName }, y, m, d, selectedBond)
                        },
                        onFlagContent = onFlagAi,
                        onShare = { text ->
                            ShareCardRenderer.shareOracleCard(
                                context = context,
                                modeTitle = "${activeBond.bondType.label} Playbook",
                                drawnSummary = "$userName × ${activeBond.partnerName} · ${activeBond.overallScore}% ${activeBond.resonanceTitle}",
                                question = context.getString(R.string.bonds_playbook_title),
                                excerpt = text
                            )
                            onCardShared()
                        }
                    )
                    if (bondAiState is AiStreamState.Success) {
                        Spacer(Modifier.height(10.dp))
                        PostOperationSupportCard(
                            visible = showPostOpSupportCard,
                            taskLabel = stringResource(R.string.bonds_playbook_title),
                            onSupportClick = onOpenDonationDialog,
                            onDismiss = onDismissPostOpSupport
                        )
                    }
                }
            }
        }

        // Saved Compatibility Bonds
        item {
            Column(modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth()) {
                Text(stringResource(R.string.bonds_saved), style = MaterialTheme.typography.labelMedium, color = MutedStarlight)
                Spacer(Modifier.height(8.dp))
                when (historyState) {
                    DataUiState.Loading -> Text(stringResource(R.string.loading_short), style = MaterialTheme.typography.bodySmall, color = MutedStarlight)
                    is DataUiState.Error -> Text(historyState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    is DataUiState.Success -> {
                        if (historyState.data.isEmpty()) {
                            CelestialCard {
                                Text(
                                    text = stringResource(R.string.bonds_empty),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedStarlight
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                historyState.data.take(8).forEachIndexed { idx, bond ->
                                    StaggeredReveal(delayMillis = idx * 45) {
                                        CelestialCard(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(20.dp))
                                                .clickable {
                                                    partnerName = bond.partnerName
                                                    yearStr = bond.partnerBirthYear.toString()
                                                    monthStr = bond.partnerBirthMonth.toString()
                                                    dayStr = bond.partnerBirthDay.toString()
                                                    selectedBondName = bond.bondType
                                                    onLoadSavedBond(bond)
                                                }
                                        ) {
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
                                                    Icon(Icons.Rounded.Favorite, null, tint = RoseQuartz, modifier = Modifier.size(16.dp))
                                                    Text(bond.partnerName, style = MaterialTheme.typography.titleMedium, color = IvoryInk)
                                                }
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text("${bond.overallScore}%", style = MaterialTheme.typography.titleMedium, color = LuminousAmber)
                                                    IconButton(
                                                        onClick = { onDeleteSavedBond(bond.id) },
                                                        modifier = Modifier.size(48.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.DeleteOutline,
                                                            contentDescription = stringResource(R.string.action_delete),
                                                            tint = MutedStarlight,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = "${bond.bondType} · ${bond.resonanceTitle} · ${bond.astrologyScore}% / ${bond.baziScore}% / ${bond.numerologyScore}%",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MutedStarlight
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = stringResource(R.string.bonds_tap_inspect),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ChampagneGold.copy(alpha = 0.85f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Account, AI Usage Plan, BYOK & Compliance Card
        item {
            CelestialCard(modifier = Modifier.widthIn(max = 620.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Shield, null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.settings_account_title), style = MaterialTheme.typography.titleMedium, color = LuminousAmber)
                    }
                    QuotaStatusPill(quota = quota, onClick = onOpenAiPlan)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (isGuestMode) {
                        stringResource(R.string.settings_guest_mode)
                    } else {
                        stringResource(R.string.settings_signed_in, userEmail ?: userName)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = IvoryInk
                )
                if (isGuestMode) {
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onSignInWithGoogle,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChampagneGold,
                            contentColor = ObsidianNight
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("settings_google_sign_in_button")
                    ) {
                        Text(stringResource(R.string.sign_in_with_google), fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${quota.valueReceiptSummary()} · ${quota.resetCountdownLabel()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = JadeEmerald
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenAiPlan,
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth().testTag("account_open_ai_plan_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.settings_manage_ai), color = LuminousAmber)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onOpenEngagementInspector,
                    border = BorderStroke(1.dp, BorderGoldSubtle),
                    modifier = Modifier.fillMaxWidth().testTag("open_engagement_inspector_button")
                ) {
                    Icon(Icons.Rounded.Analytics, null, tint = JadeEmerald, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.settings_engagement), color = IvoryInk)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.ai_privacy_notice),
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedStarlight
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.disclaimer_short),
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedStarlight
                )
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = BorderGoldSubtle.copy(alpha = 0.6f))
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onPinDailyWidget,
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_daily_energy_widget_button")
                ) {
                    Icon(Icons.Rounded.Widgets, null, tint = ChampagneGold, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.settings_add_widget), color = LuminousAmber)
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onEditProfile,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).testTag("account_edit_profile_button")
                    ) {
                        Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.settings_edit_chart),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = stringResource(if (isGuestMode) R.string.exit_guest_mode else R.string.sign_out),
                            color = MaterialTheme.colorScheme.error,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Dedicated Permanent Support Development Section
        item {
            SettingsSupportDevelopmentCard(
                isActiveSupporter = isActiveSupporter,
                supporterChannel = supporterChannel,
                onOpenDonationDialog = onOpenDonationDialog,
                modifier = Modifier.widthIn(max = 620.dp)
            )
        }
    }
}
