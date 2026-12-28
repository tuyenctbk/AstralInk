package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.engine.OracleCatalog
import com.example.domain.engine.TarotCard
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MajorArcanaGuideSheet(
    highlightCardNumber: Int? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    val cards = remember(query) {
        val trimmed = query.trim().lowercase()
        val all = OracleCatalog.majorArcana
        if (trimmed.isEmpty()) all
        else all.filter { card ->
            card.name.lowercase().contains(trimmed) ||
                card.roman.lowercase().contains(trimmed) ||
                card.astrologyRef.lowercase().contains(trimmed) ||
                card.uprightKeywords.lowercase().contains(trimmed) ||
                card.reversedKeywords.lowercase().contains(trimmed)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianNight,
        contentColor = IvoryInk,
        modifier = Modifier.testTag("tarot_guide_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = ChampagneGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.tarot_guide_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = LuminousAmber
                        )
                        Text(
                            text = stringResource(R.string.tarot_guide_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedStarlight
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = MutedStarlight
                    )
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { if (it.length <= 60) query = it },
                placeholder = { Text(stringResource(R.string.tarot_guide_search_hint)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = ChampagneGold,
                        modifier = Modifier.size(18.dp)
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tarot_guide_search_input")
            )

            HorizontalDivider(color = BorderGoldSubtle.copy(alpha = 0.5f))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                items(cards, key = { it.number }) { card ->
                    TarotGuideRow(
                        card = card,
                        highlighted = highlightCardNumber == card.number
                    )
                }
            }
        }
    }
}

@Composable
private fun TarotGuideRow(
    card: TarotCard,
    highlighted: Boolean
) {
    Surface(
        color = if (highlighted) DeepBronze.copy(alpha = 0.65f) else DeepCelestial,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = if (highlighted) 1.2.dp else 0.8.dp,
            color = if (highlighted) ChampagneGold else BorderGoldSubtle
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = ObsidianNight,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
                modifier = Modifier.size(width = 48.dp, height = 60.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = card.roman,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = LuminousAmber
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = card.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = IvoryInk
                )
                Text(
                    text = card.astrologyRef,
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${stringResource(R.string.daily_tarot_upright)}: ${card.uprightKeywords}",
                    style = MaterialTheme.typography.bodySmall,
                    color = JadeEmerald
                )
                Text(
                    text = "${stringResource(R.string.daily_tarot_reversed)}: ${card.reversedKeywords}",
                    style = MaterialTheme.typography.bodySmall,
                    color = RoseQuartz
                )
            }
        }
    }
}
