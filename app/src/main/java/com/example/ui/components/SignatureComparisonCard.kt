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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingFlat
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.SignatureReading
import com.example.domain.graphology.SignatureComparisonEngine
import com.example.ui.theme.BorderGoldSubtle
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepCelestial
import com.example.ui.theme.IvoryInk
import com.example.ui.theme.JadeEmerald
import com.example.ui.theme.LuminousAmber
import com.example.ui.theme.MutedStarlight
import com.example.ui.theme.RoseQuartz

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SignatureComparisonCard(
    history: List<SignatureReading>,
    modifier: Modifier = Modifier
) {
    if (history.size < 2) return
    val maxOptions = (history.size - 1).coerceAtMost(4)
    var selectedBaselineOffset by rememberSaveable(history.size) { mutableIntStateOf(1) }
    val safeOffset = selectedBaselineOffset.coerceIn(1, maxOptions)
    val comparison = remember(history, safeOffset) {
        SignatureComparisonEngine.compareLatestWithIndex(history, safeOffset)
    } ?: return

    val deltaColor = when {
        comparison.scoreDelta > 0 -> JadeEmerald
        comparison.scoreDelta < 0 -> RoseQuartz
        else -> MutedStarlight
    }
    val deltaIcon = when {
        comparison.scoreDelta > 0 -> Icons.Rounded.TrendingUp
        comparison.scoreDelta < 0 -> Icons.Rounded.TrendingDown
        else -> Icons.Rounded.TrendingFlat
    }
    val deltaText = SignatureComparisonEngine.formatSignedDelta(comparison.scoreDelta)

    CelestialCard(modifier = modifier.testTag("signature_comparison_card")) {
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
                    imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                    contentDescription = null,
                    tint = ChampagneGold,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.ink_compare_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = LuminousAmber
                )
            }
            Surface(
                color = deltaColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, deltaColor.copy(alpha = 0.45f)),
                modifier = Modifier.testTag("signature_score_delta_badge")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(deltaIcon, contentDescription = null, tint = deltaColor, modifier = Modifier.size(14.dp))
                    Text(
                        text = stringResource(R.string.ink_compare_delta_pts, deltaText),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = deltaColor
                    )
                }
            }
        }

        if (maxOptions > 1) {
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (offset in 1..maxOptions) {
                    val scan = history[offset]
                    FilterChip(
                        selected = safeOffset == offset,
                        onClick = { selectedBaselineOffset = offset },
                        label = {
                            Text(
                                text = stringResource(R.string.ink_compare_scan_chip, offset + 1, scan.fengShuiScore),
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ChampagneGold.copy(alpha = 0.22f),
                            selectedLabelColor = LuminousAmber
                        ),
                        modifier = Modifier.testTag("compare_baseline_$offset")
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ComparisonSnapshotColumn(
                label = stringResource(R.string.ink_compare_before),
                reading = comparison.baseline,
                accent = MutedStarlight,
                modifier = Modifier.weight(1f)
            )
            ComparisonSnapshotColumn(
                label = stringResource(R.string.ink_compare_after),
                reading = comparison.latest,
                accent = ChampagneGold,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(8.dp))
        val strokeDeltaText = SignatureComparisonEngine.formatSignedDelta(comparison.strokeDelta)
        val insightText = when {
            comparison.scoreDelta > 0 -> stringResource(R.string.ink_compare_summary_up, deltaText, strokeDeltaText)
            comparison.scoreDelta < 0 -> stringResource(R.string.ink_compare_summary_down, deltaText, strokeDeltaText)
            else -> stringResource(R.string.ink_compare_summary_even, strokeDeltaText)
        }
        Text(
            text = insightText,
            style = MaterialTheme.typography.bodySmall,
            color = IvoryInk.copy(alpha = 0.88f)
        )
    }
}

@Composable
private fun ComparisonSnapshotColumn(
    label: String,
    reading: SignatureReading,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = DeepCelestial.copy(alpha = 0.88f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, BorderGoldSubtle.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${reading.fengShuiScore}/100",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = LuminousAmber
            )
            Text(
                text = reading.leadershipStyle,
                style = MaterialTheme.typography.labelSmall,
                color = IvoryInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.ink_strokes_format, reading.slantLabel, reading.strokeCount),
                style = MaterialTheme.typography.labelSmall,
                color = MutedStarlight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
