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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CompatibilityRecord
import com.example.domain.engine.BondType
import com.example.domain.engine.MultiLayerCompatibility
import com.example.domain.share.ShareCardRenderer
import com.example.ui.components.AiResponseCard
import com.example.ui.components.BirthDatePickerDialog
import com.example.ui.components.CelestialCard
import com.example.ui.components.MetricProgressBar
import com.example.ui.components.PostOperationSupportCard
import com.example.ui.components.ScoreRingGauge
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
    activeBond: MultiLayerCompatibility?,
    bondAiState: AiStreamState,
    historyState: DataUiState<List<CompatibilityRecord>>,
    onEvaluateBond: (String, Int, Int, Int, BondType, Boolean) -> Unit,
    onLoadSavedBond: (CompatibilityRecord) -> Unit,
    onDeleteSavedBond: (String) -> Unit,
    onFlagAi: (reason: String, excerpt: String) -> Unit,
    onCardShared: () -> Unit = {},
    showPostOpSupportCard: Boolean = false,
    onOpenDonationDialog: () -> Unit = {},
    onDismissPostOpSupport: () -> Unit = {}
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    var partnerName by rememberSaveable { mutableStateOf("") }
    val defaultCal = remember {
        java.util.Calendar.getInstance().apply { add(java.util.Calendar.YEAR, -30) }
    }
    var yearStr by rememberSaveable { mutableStateOf(defaultCal.get(java.util.Calendar.YEAR).toString()) }
    var monthStr by rememberSaveable { mutableStateOf((defaultCal.get(java.util.Calendar.MONTH) + 1).toString()) }
    var dayStr by rememberSaveable { mutableStateOf(defaultCal.get(java.util.Calendar.DAY_OF_MONTH).toString()) }
    var selectedBondName by rememberSaveable { mutableStateOf(BondType.ROMANTIC.name) }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var bondSearchQuery by rememberSaveable { mutableStateOf("") }
    var bondFilterType by rememberSaveable { mutableStateOf("ALL") }
    var sortByHighestScore by rememberSaveable { mutableStateOf(false) }
    val selectedBond = BondType.entries.firstOrNull { it.name == selectedBondName } ?: BondType.ROMANTIC

    fun validateAndRun(requestAi: Boolean) {
        val y = yearStr.toIntOrNull()
        val m = monthStr.toIntOrNull()
        val d = dayStr.toIntOrNull()
        when {
            partnerName.isBlank() -> validationError = resources.getString(R.string.err_enter_name)
            y == null || y !in 1900..2100 -> validationError = resources.getString(R.string.err_invalid_year)
            m == null || m !in 1..12 -> validationError = resources.getString(R.string.err_invalid_month)
            d == null || d !in 1..maxDaysInMonth(y, m) -> validationError = resources.getString(R.string.err_invalid_day, maxDaysInMonth(y, m))
            else -> {
                validationError = null
                onEvaluateBond(partnerName.trim(), y, m, d, selectedBond, requestAi)
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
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
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    border = BorderStroke(1.dp, BorderGoldSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("bond_pick_date_button")
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_pick_birth_date),
                        color = LuminousAmber
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = yearStr,
                        onValueChange = { if (it.length <= 4) yearStr = it.filter(Char::isDigit) },
                        label = { Text(stringResource(R.string.label_year)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1.3f).testTag("bond_year_input")
                    )
                    OutlinedTextField(
                        value = monthStr,
                        onValueChange = { if (it.length <= 2) monthStr = it.filter(Char::isDigit) },
                        label = { Text(stringResource(R.string.label_month)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("bond_month_input")
                    )
                    OutlinedTextField(
                        value = dayStr,
                        onValueChange = { if (it.length <= 2) dayStr = it.filter(Char::isDigit) },
                        label = { Text(stringResource(R.string.label_day)) },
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
                Button(
                    onClick = { validateAndRun(requestAi = true) },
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
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { validateAndRun(requestAi = false) },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("preview_bond_offline_button")
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = JadeEmerald, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.bonds_offline_preview), color = JadeEmerald, fontWeight = FontWeight.SemiBold)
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
                Column(modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth()) {
                    AiResponseCard(
                        title = stringResource(R.string.bonds_playbook_title),
                        state = bondAiState,
                        featureSource = "COMPATIBILITY",
                        onRetry = {
                            val y = (yearStr.toIntOrNull() ?: 1994).coerceIn(1900, 2100)
                            val m = (monthStr.toIntOrNull() ?: 5).coerceIn(1, 12)
                            val d = (dayStr.toIntOrNull() ?: 18).coerceIn(1, maxDaysInMonth(y, m))
                            onEvaluateBond(partnerName.trim().ifBlank { activeBond.partnerName }, y, m, d, selectedBond, true)
                        },
                        onFlagContent = onFlagAi,
                        onShare = { text ->
                            ShareCardRenderer.shareOracleCard(
                                context = context,
                                modeTitle = "${activeBond.bondType.label} Playbook",
                                drawnSummary = "$userName × ${activeBond.partnerName} · ${activeBond.overallScore}% ${activeBond.resonanceTitle}",
                                question = resources.getString(R.string.bonds_playbook_title),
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
                            val allBonds = historyState.data
                            val trimmedQuery = bondSearchQuery.trim()
                            val filteredBonds = allBonds.filter { bond ->
                                val matchesType = bondFilterType == "ALL" || bond.bondType.equals(bondFilterType, ignoreCase = true)
                                val matchesQuery = trimmedQuery.isEmpty() ||
                                    bond.partnerName.contains(trimmedQuery, ignoreCase = true) ||
                                    bond.resonanceTitle.contains(trimmedQuery, ignoreCase = true)
                                matchesType && matchesQuery
                            }.let { list ->
                                if (sortByHighestScore) list.sortedByDescending { it.overallScore } else list
                            }

                            OutlinedTextField(
                                value = bondSearchQuery,
                                onValueChange = { bondSearchQuery = it },
                                singleLine = true,
                                placeholder = { Text(stringResource(R.string.bonds_search_hint)) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Search, contentDescription = null, tint = ChampagneGold)
                                },
                                trailingIcon = {
                                    if (bondSearchQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { bondSearchQuery = "" },
                                            modifier = Modifier.testTag("bonds_search_clear")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = stringResource(R.string.action_clear),
                                                tint = MutedStarlight
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bonds_search_input")
                            )
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val filterOptions = listOf("ALL" to stringResource(R.string.oracle_journal_filter_all)) +
                                    BondType.entries.map { it.name to it.name.lowercase().replaceFirstChar(Char::uppercase) }
                                filterOptions.forEach { (code, label) ->
                                    val count = if (code == "ALL") allBonds.size else allBonds.count { it.bondType.equals(code, ignoreCase = true) }
                                    FilterChip(
                                        selected = bondFilterType == code,
                                        onClick = { bondFilterType = code },
                                        label = {
                                            Text(
                                                text = if (count > 0) "$label ($count)" else label,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ChampagneGold.copy(alpha = 0.22f),
                                            selectedLabelColor = LuminousAmber
                                        ),
                                        modifier = Modifier.testTag("bonds_filter_${code.lowercase()}")
                                    )
                                }
                                FilterChip(
                                    selected = sortByHighestScore,
                                    onClick = { sortByHighestScore = !sortByHighestScore },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.SwapVert,
                                            contentDescription = null,
                                            tint = if (sortByHighestScore) LuminousAmber else ChampagneGold,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(
                                                if (sortByHighestScore) R.string.bonds_sort_score else R.string.bonds_sort_recent
                                            ),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = JadeEmerald.copy(alpha = 0.20f),
                                        selectedLabelColor = JadeEmerald
                                    ),
                                    modifier = Modifier.testTag("bonds_sort_toggle")
                                )
                            }
                            Spacer(Modifier.height(8.dp))

                            if (filteredBonds.isEmpty()) {
                                CelestialCard {
                                    Text(
                                        text = stringResource(R.string.bonds_no_match),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedStarlight
                                    )
                                }
                            } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                filteredBonds.take(12).forEachIndexed { idx, bond ->
                                    StaggeredReveal(delayMillis = idx * 40) {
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
        }

    }

    if (showDatePicker) {
        BirthDatePickerDialog(
            initialYear = (yearStr.toIntOrNull() ?: 1994).coerceIn(1900, 2100),
            initialMonth = (monthStr.toIntOrNull() ?: 5).coerceIn(1, 12),
            initialDay = (dayStr.toIntOrNull() ?: 18).coerceIn(1, 31),
            onDismiss = { showDatePicker = false },
            onDateSelected = { y, m, d ->
                yearStr = y.toString()
                monthStr = m.toString()
                dayStr = d.toString()
                showDatePicker = false
            }
        )
    }
}
