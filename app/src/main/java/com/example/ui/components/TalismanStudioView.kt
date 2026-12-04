package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.share.ShareCardRenderer
import com.example.ui.theme.BorderGoldSubtle
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepCelestial
import com.example.ui.theme.IvoryInk
import com.example.ui.theme.JadeEmerald
import com.example.ui.theme.LuminousAmber
import com.example.ui.theme.MutedStarlight
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.RoseQuartz
import com.example.ui.viewmodel.HolisticChartBundle

sealed interface TalismanGenState {
    data object Idle : TalismanGenState
    data object Loading : TalismanGenState
    data class Success(
        val bitmap: Bitmap,
        val intention: String,
        val style: String,
        val caption: String
    ) : TalismanGenState
    data class Error(val message: String) : TalismanGenState
}

/**
 * BYOK-Gated Visual Talisman Studio.
 * Keeps developer API cost at $0 by running Gemini image generation (gemini-nano-banana-2.1)
 * exclusively via the user's own encrypted Gemini API key in Settings.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TalismanStudioSection(
    bundle: HolisticChartBundle,
    hasByokKey: Boolean,
    talismanState: TalismanGenState,
    onGenerateTalisman: (intention: String, style: String) -> Unit,
    onOpenByokSettings: () -> Unit,
    onCardShared: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val intentions = remember {
        listOf(
            "Clarity & Focus",
            "Prosperity Flow",
            "Calm Protection",
            "Creative Breakthrough",
            "Heart Harmony"
        )
    }
    val styles = remember {
        listOf(
            "Celestial Gold Foil",
            "Eastern Ink & Jade",
            "Art Deco Tarot",
            "Sacred Astrolabe"
        )
    }

    var selectedIntention by rememberSaveable { mutableStateOf(intentions.first()) }
    var selectedStyle by rememberSaveable { mutableStateOf(styles.first()) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        CelestialCard(highlighted = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "BYOK ART STUDIO · ZERO AD / SUBSCRIPTION COST",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold
                    )
                    Text(
                        text = "Visual Talisman Generator",
                        style = MaterialTheme.typography.headlineSmall,
                        color = LuminousAmber
                    )
                }
                Surface(
                    color = if (hasByokKey) JadeEmerald.copy(alpha = 0.16f) else ChampagneGold.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (hasByokKey) JadeEmerald.copy(alpha = 0.6f) else ChampagneGold.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (hasByokKey) Icons.Rounded.Verified else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (hasByokKey) JadeEmerald else LuminousAmber,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (hasByokKey) "BYOK Ready" else "BYOK Key",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasByokKey) JadeEmerald else LuminousAmber
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = "Synthesizes a bespoke wallpaper-ready talisman infused with your ${bundle.astrology.sun.sign.displayName} Sun, ${bundle.bazi.balancingElement.label} (${bundle.bazi.balancingElement.viLabel}) Dụng Thần element, and Life Path ${bundle.numerology.lifePath}.",
                style = MaterialTheme.typography.bodySmall,
                color = MutedStarlight
            )

            Spacer(Modifier.height(12.dp))
            Text("INTENTION", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                intentions.forEach { intent ->
                    FilterChip(
                        selected = selectedIntention == intent,
                        onClick = { selectedIntention = intent },
                        label = { Text(intent, style = MaterialTheme.typography.bodySmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ChampagneGold.copy(alpha = 0.22f),
                            selectedLabelColor = LuminousAmber
                        )
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Text("ART AESTHETIC", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                styles.forEach { style ->
                    FilterChip(
                        selected = selectedStyle == style,
                        onClick = { selectedStyle = style },
                        label = { Text(style, style = MaterialTheme.typography.bodySmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = JadeEmerald.copy(alpha = 0.20f),
                            selectedLabelColor = JadeEmerald
                        )
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            if (!hasByokKey) {
                Surface(
                    color = DeepCelestial,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, tint = LuminousAmber, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Unlock with Your Own Gemini API Key",
                                style = MaterialTheme.typography.titleSmall,
                                color = LuminousAmber
                            )
                        }
                        Text(
                            text = "AI image generation uses Gemini Nano Banana 2.1 directly through your personal Google AI Studio key (stored encrypted on-device) so Astral Ink stays free and ad-free.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedStarlight
                        )
                        Button(
                            onClick = onOpenByokSettings,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = ObsidianNight),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("talisman_unlock_byok_button")
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Configure BYOK Key in AI Settings", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                Button(
                    onClick = { onGenerateTalisman(selectedIntention, selectedStyle) },
                    enabled = talismanState !is TalismanGenState.Loading,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = ObsidianNight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("generate_talisman_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (talismanState is TalismanGenState.Loading) "Weaving Celestial Artwork..." else "Generate Personalized Talisman",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Result / Loading / Error Stage
        AnimatedContent(
            targetState = talismanState,
            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(180)) },
            label = "talisman_stage"
        ) { state ->
            when (state) {
                TalismanGenState.Idle -> Unit
                TalismanGenState.Loading -> {
                    CelestialCard {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.radialGradient(
                                        listOf(DeepCelestial, ObsidianNight)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(24.dp)
                            ) {
                                PulsingCosmicLoader(size = 54.dp)
                                Text(
                                    text = "Forging Your $selectedIntention Talisman",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = LuminousAmber,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Image synthesis typically takes 20–50 seconds via your BYOK Gemini key...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedStarlight,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
                is TalismanGenState.Success -> {
                    CelestialCard(highlighted = true) {
                        Text(
                            text = "${state.intention} · ${state.style}",
                            style = MaterialTheme.typography.titleMedium,
                            color = LuminousAmber
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = state.caption,
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedStarlight
                        )
                        Spacer(Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(ObsidianNight)
                        ) {
                            Image(
                                bitmap = state.bitmap.asImageBitmap(),
                                contentDescription = "Generated personalized ${state.intention} talisman artwork",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("talisman_result_image")
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    ShareCardRenderer.shareTalismanArtwork(
                                        context = context,
                                        artwork = state.bitmap,
                                        title = state.intention,
                                        subtitle = "${bundle.profile.displayName} · ${bundle.bazi.balancingElement.label} Element"
                                    )
                                    onCardShared()
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = JadeEmerald, contentColor = ObsidianNight),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("share_talisman_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share Artwork", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onGenerateTalisman(selectedIntention, selectedStyle) },
                                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("regenerate_talisman_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Regenerate talisman", tint = ChampagneGold, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                is TalismanGenState.Error -> {
                    CelestialCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = "Generation error", tint = RoseQuartz)
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = RoseQuartz,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { onGenerateTalisman(selectedIntention, selectedStyle) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Retry")
                            }
                            OutlinedButton(
                                onClick = onOpenByokSettings,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Check API Key")
                            }
                        }
                    }
                }
            }
        }
    }
}
