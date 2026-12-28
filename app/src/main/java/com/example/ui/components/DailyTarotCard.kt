package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.engine.DailyTarotEngine
import com.example.domain.engine.MoodAlignmentEngine
import com.example.domain.share.ShareCardRenderer
import com.example.ui.theme.BorderGoldSubtle
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepBronze
import com.example.ui.theme.DeepCelestial
import com.example.ui.theme.IvoryInk
import com.example.ui.theme.JadeEmerald
import com.example.ui.theme.LuminousAmber
import com.example.ui.theme.MutedStarlight
import com.example.ui.theme.RoseQuartz

@Composable
fun DailyTarotCard(
    birthYear: Int,
    birthMonth: Int,
    birthDay: Int,
    onCardShared: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val todayIso = remember { MoodAlignmentEngine.todayIso() }
    val draw = remember(todayIso, birthYear, birthMonth, birthDay) {
        DailyTarotEngine.drawForDate(todayIso, birthYear, birthMonth, birthDay)
    }
    var revealed by rememberSaveable(todayIso, birthYear, birthMonth, birthDay) {
        mutableStateOf(false)
    }
    var showGuide by rememberSaveable { mutableStateOf(false) }

    val orientationLabel = stringResource(
        if (draw.reversed) R.string.daily_tarot_reversed else R.string.daily_tarot_upright
    )
    val keywords = if (draw.reversed) draw.card.reversedKeywords else draw.card.uprightKeywords

    CelestialCard(
        highlighted = revealed,
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable {
                if (!revealed) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    revealed = true
                }
            }
            .testTag("daily_tarot_card")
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
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.daily_tarot_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = LuminousAmber
                )
            }
            Surface(
                color = DeepBronze.copy(alpha = 0.65f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.45f))
            ) {
                Text(
                    text = stringResource(R.string.daily_tarot_offline_badge),
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        AnimatedContent(
            targetState = revealed,
            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(180)) },
            label = "daily_tarot_reveal"
        ) { isRevealed ->
            if (!isRevealed) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_tarot_card_back),
                        contentDescription = stringResource(R.string.cd_draw_card, draw.dateIso),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 62.dp, height = 92.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.daily_tarot_prompt),
                            style = MaterialTheme.typography.bodyMedium,
                            color = IvoryInk
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = null,
                                tint = ChampagneGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.daily_tarot_tap_reveal),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = ChampagneGold
                            )
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = DeepCelestial.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BorderGoldSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                color = DeepBronze.copy(alpha = 0.8f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.6f)),
                                modifier = Modifier.size(width = 56.dp, height = 78.dp)
                            ) {
                                Column(
                                    modifier = Modifier.rotate(if (draw.reversed) 180f else 0f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = draw.card.roman,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = LuminousAmber
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = draw.card.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = IvoryInk
                                    )
                                }
                                Text(
                                    text = "$orientationLabel · ${draw.card.astrologyRef}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (draw.reversed) RoseQuartz else JadeEmerald
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = keywords,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedStarlight
                                )
                            }
                        }
                    }

                    val shareCardLabel = stringResource(R.string.oracle_journal_share_card)
                    val cardModeTitle = stringResource(R.string.daily_tarot_title)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { showGuide = true },
                            border = BorderStroke(1.dp, BorderGoldSubtle),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("daily_tarot_guide_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MenuBook,
                                contentDescription = null,
                                tint = IvoryInk,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.tarot_guide_cta),
                                style = MaterialTheme.typography.labelSmall,
                                color = IvoryInk
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                ShareCardRenderer.shareOracleCard(
                                    context = context,
                                    modeTitle = cardModeTitle,
                                    drawnSummary = "${draw.card.roman} · ${draw.card.name} ($orientationLabel)",
                                    question = draw.dateIso,
                                    excerpt = keywords
                                )
                                onCardShared()
                            },
                            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("daily_tarot_share_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                tint = ChampagneGold,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = shareCardLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold
                            )
                        }
                    }
                }
            }
        }
        if (!revealed) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                OutlinedButton(
                    onClick = { showGuide = true },
                    border = BorderStroke(1.dp, BorderGoldSubtle),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("daily_tarot_guide_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MenuBook,
                        contentDescription = null,
                        tint = ChampagneGold,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.tarot_guide_cta),
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold
                    )
                }
            }
        }
    }

    if (showGuide) {
        MajorArcanaGuideSheet(
            highlightCardNumber = if (revealed) draw.card.number else null,
            onDismiss = { showGuide = false }
        )
    }
}
