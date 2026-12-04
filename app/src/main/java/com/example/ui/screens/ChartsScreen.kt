package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.engine.FiveElement
import com.example.domain.engine.ZodiacElement
import com.example.ui.components.CelestialCard
import com.example.ui.components.FengShuiCompassSection
import com.example.ui.components.MetricProgressBar
import com.example.ui.components.NatalWheelCanvas
import com.example.ui.components.StaggeredReveal
import com.example.ui.theme.AstralViolet
import com.example.ui.theme.BorderGoldSubtle
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepCelestial
import com.example.ui.theme.ElementEarth
import com.example.ui.theme.ElementFire
import com.example.ui.theme.ElementMetal
import com.example.ui.theme.ElementWater
import com.example.ui.theme.ElementWood
import com.example.ui.theme.IvoryInk
import com.example.ui.theme.JadeEmerald
import com.example.ui.theme.LuminousAmber
import com.example.ui.theme.MutedStarlight
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.RoseQuartz
import com.example.ui.viewmodel.HolisticChartBundle

private data class SystemHarmonyCardModel(
    val name: String,
    val badge: String,
    val pillarLens: String,
    val liveInsight: String
)

@Composable
fun ChartsScreen(
    bundle: HolisticChartBundle,
    onEditProfile: () -> Unit
) {
    val tabs = listOf(
        stringResource(R.string.charts_tab_astro),
        stringResource(R.string.charts_tab_bazi),
        stringResource(R.string.charts_tab_compass),
        stringResource(R.string.charts_tab_num),
        stringResource(R.string.charts_tab_matrix)
    )
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.charts_kicker), style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                    Text(stringResource(R.string.charts_title), style = MaterialTheme.typography.headlineLarge, color = IvoryInk)
                }
                Surface(
                    color = DeepCelestial,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onEditProfile)
                        .testTag("charts_edit_profile_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.action_edit_birth),
                            tint = ChampagneGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(stringResource(R.string.action_edit_birth), style = MaterialTheme.typography.labelMedium, color = IvoryInk)
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "100% local astronomical & calendrical math · ${bundle.profile.birthYear}-${bundle.profile.birthMonth.toString().padStart(2, '0')}-${bundle.profile.birthDay.toString().padStart(2, '0')} (${bundle.profile.birthHour}:00)",
                style = MaterialTheme.typography.bodySmall,
                color = MutedStarlight
            )
        }

        PrimaryScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = DeepCelestial,
            contentColor = ChampagneGold,
            edgePadding = 16.dp
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    modifier = Modifier.testTag("charts_tab_$idx"),
                    text = {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selectedTab == idx) LuminousAmber else MutedStarlight
                        )
                    }
                )
            }
        }

        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                val direction = if (targetState > initialState) 1 else -1
                (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                    slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 10 * direction }) togetherWith
                    (fadeOut(tween(180)) +
                        slideOutHorizontally(tween(200)) { -it / 10 * direction })
            },
            label = "charts_tab_transition",
            modifier = Modifier.weight(1f)
        ) { activeTab ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (activeTab) {
                0 -> {
                    // Interactive Celestial Natal Wheel
                    item {
                        StaggeredReveal(delayMillis = 0) {
                            CelestialCard(modifier = Modifier.widthIn(max = 620.dp), highlighted = true) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(stringResource(R.string.charts_natal_wheel), style = MaterialTheme.typography.headlineSmall, color = LuminousAmber)
                                    Text(
                                        text = "${bundle.astrology.sun.sign.symbol} ${bundle.astrology.moon.sign.symbol} ${bundle.astrology.rising.sign.symbol}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ChampagneGold
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.charts_wheel_legend),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedStarlight
                                )
                                Spacer(Modifier.height(6.dp))
                                NatalWheelCanvas(chart = bundle.astrology)
                            }
                        }
                    }

                    // Western Astrology Big Three
                    item {
                        StaggeredReveal(delayMillis = 70) {
                            Box(modifier = Modifier.widthIn(max = 620.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    BigThreeCard(stringResource(R.string.charts_sun), bundle.astrology.sun.sign.symbol, bundle.astrology.sun.sign.displayName, bundle.astrology.sun.formattedDegree, Modifier.weight(1f))
                                    BigThreeCard(stringResource(R.string.charts_moon), bundle.astrology.moon.sign.symbol, bundle.astrology.moon.sign.displayName, bundle.astrology.moon.formattedDegree, Modifier.weight(1f))
                                    BigThreeCard(stringResource(R.string.charts_rising), bundle.astrology.rising.sign.symbol, bundle.astrology.rising.sign.displayName, bundle.astrology.rising.formattedDegree, Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // Planetary Placements Table
                    item {
                        StaggeredReveal(delayMillis = 120) {
                            CelestialCard(modifier = Modifier.widthIn(max = 620.dp)) {
                            Text(stringResource(R.string.charts_planets), style = MaterialTheme.typography.headlineSmall, color = LuminousAmber)
                            Text(
                                text = "Birth Moon Phase: ${bundle.astrology.moonPhaseName} · Dominant Element: ${bundle.astrology.dominantElement.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedStarlight
                            )
                            Spacer(Modifier.height(12.dp))
                            bundle.astrology.allPlacements.forEachIndexed { idx, p ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${p.glyph}  ${p.body}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = IvoryInk,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${p.sign.symbol} ${p.sign.displayName}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = LuminousAmber,
                                        modifier = Modifier.weight(1.1f)
                                    )
                                    Text(
                                        text = p.formattedDegree,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MutedStarlight
                                    )
                                }
                                if (idx < bundle.astrology.allPlacements.lastIndex) {
                                    HorizontalDivider(color = BorderGoldSubtle.copy(alpha = 0.45f))
                                }
                            }
                            }
                        }
                    }

                    // Western Element Distribution
                    item {
                        CelestialCard(modifier = Modifier.widthIn(max = 620.dp)) {
                            Text(stringResource(R.string.charts_elements), style = MaterialTheme.typography.headlineSmall, color = IvoryInk)
                            Spacer(Modifier.height(12.dp))
                            val total = bundle.astrology.allPlacements.size.coerceAtLeast(1)
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                ZodiacElement.entries.forEach { el ->
                                    val count = bundle.astrology.elementCounts[el] ?: 0
                                    val pct = (count * 100) / total
                                    val color = when (el) {
                                        ZodiacElement.FIRE -> ElementFire
                                        ZodiacElement.EARTH -> ElementEarth
                                        ZodiacElement.AIR -> AstralViolet
                                        ZodiacElement.WATER -> ElementWater
                                    }
                                    MetricProgressBar(el.label, pct, color, trailingText = "$count / $total")
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // BaZi Four Pillars
                    item {
                        StaggeredReveal(delayMillis = 0) {
                            CelestialCard(modifier = Modifier.widthIn(max = 620.dp), highlighted = true) {
                            Text(stringResource(R.string.charts_bazi_title), style = MaterialTheme.typography.headlineSmall, color = LuminousAmber)
                            Text(
                                text = "Solar-Term (Tiết Khí) accurate · Day Master: ${bundle.bazi.dayMaster.name} ${bundle.bazi.dayMaster.element.label} (${bundle.bazi.dayMaster.viName})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedStarlight
                            )
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                bundle.bazi.pillars.forEach { pillar ->
                                    Surface(
                                        color = DeepCelestial,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (pillar.label == "Day") ChampagneGold else BorderGoldSubtle
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = pillar.label.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (pillar.label == "Day") ChampagneGold else MutedStarlight
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = pillar.hanziPair,
                                                style = MaterialTheme.typography.headlineMedium,
                                                color = IvoryInk
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = pillar.viTitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = LuminousAmber,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = pillar.branch.animal,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MutedStarlight
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        }
                    }

                    // Five Elements (Ngũ Hành)
                    item {
                        StaggeredReveal(delayMillis = 70) {
                            CelestialCard(modifier = Modifier.widthIn(max = 620.dp)) {
                            Text(stringResource(R.string.charts_five_elements), style = MaterialTheme.typography.headlineSmall, color = IvoryInk)
                            Text(
                                text = "Strongest: ${bundle.bazi.strongestElement.label} · Balancing Element (Dụng Thần): ${bundle.bazi.balancingElement.label} (${bundle.bazi.balancingElement.luckyColor})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedStarlight
                            )
                            Spacer(Modifier.height(12.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                FiveElement.entries.forEach { el ->
                                    val count = bundle.bazi.elementStrength[el] ?: 0
                                    val pct = ((count / 8f) * 100f).toInt().coerceIn(0, 100)
                                    val color = when (el) {
                                        FiveElement.WOOD -> ElementWood
                                        FiveElement.FIRE -> ElementFire
                                        FiveElement.EARTH -> ElementEarth
                                        FiveElement.METAL -> ElementMetal
                                        FiveElement.WATER -> ElementWater
                                    }
                                    MetricProgressBar("${el.label} (${el.viLabel})", pct, color, trailingText = "$count / 8")
                                }
                            }
                        }
                        }
                    }

                    // Tử Vi Main Star & Feng Shui Kua
                    item {
                        StaggeredReveal(delayMillis = 120) {
                            CelestialCard(modifier = Modifier.widthIn(max = 620.dp)) {
                            Text(stringResource(R.string.charts_tuvi_title), style = MaterialTheme.typography.headlineSmall, color = LuminousAmber)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Main Star (Chính Tinh): ${bundle.bazi.tuViMainStar}",
                                style = MaterialTheme.typography.titleMedium,
                                color = IvoryInk
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = bundle.bazi.tuViPalaceNote,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedStarlight
                            )
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(color = BorderGoldSubtle)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Kua Number ${bundle.bazi.kuaNumber} · ${bundle.bazi.kuaGroup}",
                                style = MaterialTheme.typography.titleSmall,
                                color = JadeEmerald
                            )
                            Text(
                                text = "Favorable Desk / Room Directions: ${bundle.bazi.luckyDirections.joinToString(" · ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedStarlight
                            )
                        }
                        }
                    }
                }

                2 -> {
                    // Live Feng Shui Luopan Compass (Offline Magnetometer + Kua & Five Elements)
                    item {
                        StaggeredReveal(delayMillis = 0) {
                            FengShuiCompassSection(
                                bazi = bundle.bazi,
                                modifier = Modifier.widthIn(max = 620.dp)
                            )
                        }
                    }
                }

                3 -> {
                    // Numerology Pythagorean & Chaldean
                    item {
                        StaggeredReveal(delayMillis = 0) {
                            CelestialCard(modifier = Modifier.widthIn(max = 620.dp), highlighted = true) {
                            Text(stringResource(R.string.charts_num_title), style = MaterialTheme.typography.headlineSmall, color = LuminousAmber)
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                NumStatCard("LIFE PATH", "${bundle.numerology.lifePath}", bundle.numerology.lifePathTitle, Modifier.weight(1.3f))
                                NumStatCard("DESTINY", "${bundle.numerology.destinyNumber}", "Expression", Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                NumStatCard("SOUL", "${bundle.numerology.soulUrge}", "Inner", Modifier.weight(1f))
                                NumStatCard("PERSONA", "${bundle.numerology.personalityNumber}", "Outer", Modifier.weight(1f))
                                NumStatCard("CHALDEAN", "${bundle.numerology.chaldeanCompound}/${bundle.numerology.chaldeanRoot}", "Root", Modifier.weight(1f))
                            }
                        }
                        }
                    }

                    item {
                        StaggeredReveal(delayMillis = 70) {
                            CelestialCard(modifier = Modifier.widthIn(max = 620.dp)) {
                            Text(stringResource(R.string.charts_cycles_title), style = MaterialTheme.typography.headlineSmall, color = IvoryInk)
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                NumStatCard("YEAR", "${bundle.numerology.personalYear}", "Macro Theme", Modifier.weight(1f))
                                NumStatCard("MONTH", "${bundle.numerology.personalMonth}", "Monthly", Modifier.weight(1f))
                                NumStatCard("DAY", "${bundle.numerology.personalDay}", "Today's Cue", Modifier.weight(1f))
                            }
                        }
                        }
                    }
                }

                else -> {
                    // Personalized 5-System Harmony Blueprint derived from the user's live chart
                    val systems = listOf(
                        SystemHarmonyCardModel(
                            name = "1. Western Astrology",
                            badge = "${bundle.astrology.sun.sign.symbol} ${bundle.astrology.sun.sign.displayName} Sun",
                            pillarLens = "Emotional Psychology · Daily Transits · ${bundle.astrology.dominantElement.label} Dominant",
                            liveInsight = "Your ${bundle.astrology.sun.sign.displayName} Sun, ${bundle.astrology.moon.sign.displayName} Moon, and ${bundle.astrology.rising.sign.displayName} Rising align under today's ${bundle.astrology.todayTransit.transitBody} ${bundle.astrology.todayTransit.aspectName} ${bundle.astrology.todayTransit.natalBody}."
                        ),
                        SystemHarmonyCardModel(
                            name = "2. Eastern BaZi & Tử Vi",
                            badge = "${bundle.bazi.dayMaster.hanzi} ${bundle.bazi.dayMaster.element.label}",
                            pillarLens = "Four Pillars · Five Elements · Kua ${bundle.bazi.kuaNumber}",
                            liveInsight = "${bundle.bazi.dayMaster.name} ${bundle.bazi.dayMaster.element.label} (${bundle.bazi.dayMaster.viName}) Day Master paired with ${bundle.bazi.tuViMainStar}. Strengthen equilibrium with ${bundle.bazi.balancingElement.label} (${bundle.bazi.balancingElement.luckyColor}) and face ${bundle.bazi.luckyDirections.firstOrNull() ?: "East"} for key work."
                        ),
                        SystemHarmonyCardModel(
                            name = "3. Numerology & Biorhythm",
                            badge = "LP ${bundle.numerology.lifePath}",
                            pillarLens = "${bundle.numerology.lifePathTitle} · Personal Year ${bundle.numerology.personalYear} · Day ${bundle.numerology.personalDay}",
                            liveInsight = "Today's deterministic rhythm reaches ${bundle.dailyEnergy.overallScore}/100 (${bundle.dailyEnergy.focusHeadline}), with peak clarity during ${bundle.dailyEnergy.deepWorkWindow}."
                        ),
                        SystemHarmonyCardModel(
                            name = "4. Signature Graphology",
                            badge = "Ink Studio",
                            pillarLens = "Stroke Velocity · Baseline Slant · Feng Shui Makeover",
                            liveInsight = "Capture your natural signature in Ink Studio to measure stroke dynamics, Big Five behavioral cues, and practice muscle-memory makeover overlays."
                        ),
                        SystemHarmonyCardModel(
                            name = "5. Tarot, I Ching & Dreams",
                            badge = "Decision Oracle",
                            pillarLens = "3-Card Major Arcana · 64 Hexagrams · Jungian Dream Decoder",
                            liveInsight = "Use the Oracle tab whenever facing a real-life crossroads—every reading weaves directly into your ${bundle.astrology.sun.sign.displayName} & ${bundle.bazi.dayMaster.name} ${bundle.bazi.dayMaster.element.label} blueprint."
                        )
                    )

                    item {
                        StaggeredReveal(delayMillis = 0) {
                            CelestialCard(modifier = Modifier.widthIn(max = 620.dp), highlighted = true) {
                                Text(stringResource(R.string.charts_matrix_title), style = MaterialTheme.typography.headlineSmall, color = LuminousAmber)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Astral Ink weaves five timeless self-reflection traditions around ${bundle.profile.displayName}'s birth blueprint—combining local astronomical & calendrical engines with behavioral graphology and situational oracles.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = IvoryInk
                                )
                            }
                        }
                    }

                    items(systems.size) { index ->
                        val item = systems[index]
                        CelestialCard(modifier = Modifier.widthIn(max = 620.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = IvoryInk,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    color = ChampagneGold.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = item.badge,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = LuminousAmber,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = item.pillarLens,
                                style = MaterialTheme.typography.labelSmall,
                                color = JadeEmerald
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = item.liveInsight,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedStarlight
                            )
                        }
                    }
                }
            }
        }
    }
}
}

@Composable
private fun BigThreeCard(
    label: String,
    glyph: String,
    signName: String,
    degree: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = DeepCelestial,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MutedStarlight)
            Spacer(Modifier.height(4.dp))
            Text(glyph, style = MaterialTheme.typography.displayMedium, color = LuminousAmber)
            Text(signName, style = MaterialTheme.typography.titleSmall, color = IvoryInk)
            Text(degree, style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
        }
    }
}

@Composable
private fun NumStatCard(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = DeepCelestial,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderGoldSubtle),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MutedStarlight, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "lnum"),
                color = LuminousAmber,
                maxLines = 1
            )
            Text(sub, style = MaterialTheme.typography.bodySmall, color = IvoryInk.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
