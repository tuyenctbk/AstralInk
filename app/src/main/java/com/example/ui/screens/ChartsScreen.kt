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
import androidx.compose.material3.ScrollableTabRow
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
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.remember
import com.example.R
import com.example.domain.engine.FiveElement
import com.example.domain.engine.NumerologyEngine
import com.example.domain.engine.ZodiacElement
import com.example.ui.components.CelestialCard
import com.example.ui.components.CosmicCalendarCard
import com.example.ui.components.FengShuiCompassSection
import com.example.ui.components.InteractiveNatalWheel
import com.example.ui.components.MetricProgressBar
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
        stringResource(R.string.charts_tab_forecast)
    )
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val weekForecast = remember(
        bundle.profile.birthYear,
        bundle.profile.birthMonth,
        bundle.profile.birthDay,
        bundle.bazi.dayMaster.name
    ) {
        NumerologyEngine.calculateSevenDayForecast(
            birthYear = bundle.profile.birthYear,
            birthMonth = bundle.profile.birthMonth,
            birthDay = bundle.profile.birthDay,
            astrology = bundle.astrology,
            bazi = bundle.bazi,
            numerology = bundle.numerology
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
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
                text = stringResource(
                    R.string.charts_local_math_format,
                    "${bundle.profile.birthYear}-${bundle.profile.birthMonth.toString().padStart(2, '0')}-${bundle.profile.birthDay.toString().padStart(2, '0')}",
                    bundle.profile.birthHour
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MutedStarlight
            )
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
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
                            color = if (selectedTab == idx) MaterialTheme.colorScheme.onPrimaryContainer else MutedStarlight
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
                                InteractiveNatalWheel(chart = bundle.astrology)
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
                                text = stringResource(
                                    R.string.charts_birth_moon_dominant_format,
                                    bundle.astrology.moonPhaseName,
                                    bundle.astrology.dominantElement.label
                                ),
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
                                text = stringResource(
                                    R.string.charts_bazi_solar_daymaster_format,
                                    bundle.bazi.dayMaster.name,
                                    bundle.bazi.dayMaster.element.label,
                                    bundle.bazi.dayMaster.viName
                                ),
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
                                text = stringResource(
                                    R.string.charts_bazi_elements_summary_format,
                                    bundle.bazi.strongestElement.label,
                                    bundle.bazi.balancingElement.label,
                                    bundle.bazi.balancingElement.luckyColor
                                ),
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
                                text = stringResource(R.string.charts_tuvi_main_star_format, bundle.bazi.tuViMainStar),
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
                                text = stringResource(
                                    R.string.charts_kua_summary_format,
                                    bundle.bazi.kuaNumber,
                                    bundle.bazi.kuaGroup
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                color = JadeEmerald
                            )
                            Text(
                                text = stringResource(
                                    R.string.charts_kua_directions_format,
                                    bundle.bazi.luckyDirections.joinToString(" · ")
                                ),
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
                                NumStatCard(stringResource(R.string.charts_num_life_path), "${bundle.numerology.lifePath}", bundle.numerology.lifePathTitle, Modifier.weight(1.3f))
                                NumStatCard(stringResource(R.string.charts_num_destiny), "${bundle.numerology.destinyNumber}", stringResource(R.string.charts_num_expression), Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                NumStatCard(stringResource(R.string.charts_num_soul), "${bundle.numerology.soulUrge}", stringResource(R.string.charts_num_inner), Modifier.weight(1f))
                                NumStatCard(stringResource(R.string.charts_num_persona), "${bundle.numerology.personalityNumber}", stringResource(R.string.charts_num_outer), Modifier.weight(1f))
                                NumStatCard(stringResource(R.string.charts_num_chaldean), "${bundle.numerology.chaldeanCompound}/${bundle.numerology.chaldeanRoot}", stringResource(R.string.charts_num_root), Modifier.weight(1f))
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
                                NumStatCard(stringResource(R.string.charts_num_personal_year), "${bundle.numerology.personalYear}", stringResource(R.string.charts_num_macro_theme), Modifier.weight(1f))
                                NumStatCard(stringResource(R.string.charts_num_personal_month), "${bundle.numerology.personalMonth}", stringResource(R.string.charts_num_monthly_rhythm), Modifier.weight(1f))
                                NumStatCard(stringResource(R.string.charts_num_personal_day), "${bundle.numerology.personalDay}", stringResource(R.string.charts_num_today_cue), Modifier.weight(1f))
                            }
                        }
                        }
                    }
                }

                else -> {
                    val peakDay = weekForecast.maxByOrNull { it.forecast.overallScore }
                    val avgScore = weekForecast.map { it.forecast.overallScore }.average().toInt()

                    item {
                        StaggeredReveal(delayMillis = 0) {
                            CosmicCalendarCard(
                                bundle = bundle,
                                modifier = Modifier.widthIn(max = 620.dp)
                            )
                        }
                    }

                    item {
                        StaggeredReveal(delayMillis = 60) {
                            CelestialCard(modifier = Modifier.widthIn(max = 620.dp), highlighted = true) {
                                Text(
                                    text = stringResource(R.string.forecast_title),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = LuminousAmber
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.forecast_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = IvoryInk
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    NumStatCard(
                                        label = stringResource(R.string.forecast_peak_day),
                                        value = peakDay?.weekdayShort ?: "—",
                                        sub = peakDay?.let { "${it.forecast.overallScore}/100" } ?: "",
                                        modifier = Modifier.weight(1f)
                                    )
                                    NumStatCard(
                                        label = stringResource(R.string.forecast_weekly_avg),
                                        value = "$avgScore",
                                        sub = bundle.bazi.balancingElement.luckyColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    items(weekForecast.size, key = { weekForecast[it].dateIso }) { index ->
                        val entry = weekForecast[index]
                        val score = entry.forecast.overallScore
                        val isPeak = peakDay?.dateIso == entry.dateIso
                        val scoreColor = when {
                            score >= 80 -> JadeEmerald
                            score >= 65 -> LuminousAmber
                            else -> AstralViolet
                        }
                        CelestialCard(
                            modifier = Modifier
                                .widthIn(max = 620.dp)
                                .testTag("forecast_day_${entry.dayOffset}"),
                            highlighted = isPeak
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (entry.dayOffset == 0) {
                                            "${stringResource(R.string.nav_today)} · ${entry.weekdayShort} (${entry.dateIso})"
                                        } else {
                                            "${entry.weekdayShort} · ${entry.dateIso}"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isPeak) LuminousAmber else IvoryInk
                                    )
                                    Text(
                                        text = "${entry.forecast.todayBaZiPillar.title} (${entry.forecast.todayBaZiPillar.stem.element.label}) · ${stringResource(R.string.forecast_day_num, entry.forecast.personalDayNumber)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChampagneGold
                                    )
                                }
                                Surface(
                                    color = scoreColor.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = "$score/100",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = scoreColor,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            MetricProgressBar(
                                label = stringResource(R.string.today_energy_label),
                                score = score,
                                barColor = scoreColor
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = entry.forecast.deepWorkWindow,
                                style = MaterialTheme.typography.labelSmall,
                                color = JadeEmerald
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = entry.forecast.negotiationAdvice,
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
            Text(label, style = MaterialTheme.typography.labelSmall, color = MutedStarlight, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.headlineLarge, color = LuminousAmber)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = IvoryInk.copy(alpha = 0.8f), maxLines = 1)
        }
    }
}
