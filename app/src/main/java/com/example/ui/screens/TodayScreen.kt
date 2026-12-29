package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ai.AiLanguage
import com.example.data.ai.AstralChatMessage
import com.example.data.ai.QuotaSnapshot
import com.example.data.model.MoodCheckIn
import com.example.domain.share.ShareCardRenderer
import com.example.ui.components.AiResponseCard
import com.example.ui.components.AiTierBadge
import com.example.ui.components.CelestialCard
import com.example.ui.components.DailyMoodCheckInCard
import com.example.ui.components.DailyTarotCard
import com.example.ui.components.HomeDonationBanner
import com.example.ui.components.MoonPhaseCard
import com.example.ui.components.LocalVoiceNarrator
import com.example.ui.components.MetricProgressBar
import com.example.ui.components.MilestoneCelebrationCard
import com.example.ui.components.PostOperationSupportCard
import com.example.ui.components.PulsingCosmicLoader
import com.example.ui.components.QuotaSoftNudgeBanner
import com.example.ui.components.ScoreRingGauge
import com.example.ui.components.StaggeredReveal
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
import com.example.ui.viewmodel.AiStreamState
import com.example.ui.viewmodel.HolisticChartBundle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(
    bundle: HolisticChartBundle,
    quota: QuotaSnapshot,
    aiLanguage: AiLanguage,
    ritualStreakDays: Int,
    moodCheckIns: List<MoodCheckIn> = emptyList(),
    onSaveMoodCheckIn: (moodKey: String, energyScore: Int, note: String) -> Unit = { _, _, _ -> },
    synthesisState: AiStreamState,
    chatMessages: List<AstralChatMessage>,
    chatLoading: Boolean,
    onEditProfile: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onRunSynthesis: (String) -> Unit,
    onSendChatMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onEnableEcoLite: () -> Unit,
    onOpenAiPlan: () -> Unit,
    onOpenInkStudio: () -> Unit,
    onOpenCharts: () -> Unit,
    onFlagAi: (reason: String, excerpt: String) -> Unit,
    onCardShared: () -> Unit = {},
    showHomeDonationBanner: Boolean = false,
    showPostOpSupportCard: Boolean = false,
    activeMilestone: Int? = null,
    onOpenDonationDialog: () -> Unit = {},
    onDismissHomeDonationBanner: () -> Unit = {},
    onDismissPostOpSupport: () -> Unit = {},
    onDismissMilestone: () -> Unit = {}
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    var focusQuestion by rememberSaveable { mutableStateOf("") }
    var chatInput by rememberSaveable { mutableStateOf("") }
    val presetPrompts = listOf(
        stringResource(R.string.today_preset_career),
        stringResource(R.string.today_preset_burnout),
        stringResource(R.string.today_preset_decisions)
    )

    val screenBg = MaterialTheme.colorScheme.background
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBg),
        contentPadding = PaddingValues(bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Atmospheric Hero Header (non-overlapping responsive layout)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .defaultMinSize(minHeight = 236.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_cosmos),
                    contentDescription = stringResource(R.string.cd_hero_astrolabe),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    screenBg.copy(alpha = 0.35f),
                                    screenBg.copy(alpha = 0.72f),
                                    screenBg
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 236.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Daily Ritual Streak badge
                    Surface(
                        color = DeepCelestial.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("ritual_streak_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = stringResource(R.string.cd_daily_streak),
                                tint = LuminousAmber,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.today_ritual_days, ritualStreakDays),
                                style = MaterialTheme.typography.labelSmall,
                                color = IvoryInk
                            )
                        }
                    }

                    // Quick 20-language picker pill (syncs UI + AI + Voice)
                    Surface(
                        color = DeepCelestial.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderGoldSubtle),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenLanguagePicker)
                            .testTag("language_toggle_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = stringResource(R.string.settings_language_title),
                                tint = ChampagneGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = aiLanguage.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = LuminousAmber
                            )
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = ChampagneGold,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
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
                            Text(
                                text = stringResource(R.string.today_daily_guidance),
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold
                            )
                            Text(
                                text = bundle.profile.displayName,
                                style = MaterialTheme.typography.displayMedium,
                                color = IvoryInk
                            )
                        }
                        Surface(
                            color = DeepCelestial.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onEditProfile)
                                .testTag("edit_birth_profile_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = stringResource(R.string.cd_edit_birth_profile),
                                    tint = ChampagneGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${bundle.profile.birthYear}-${bundle.profile.birthMonth.toString().padStart(2, '0')}-${bundle.profile.birthDay.toString().padStart(2, '0')}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = IvoryInk
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Multi-System Identity Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenCharts),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickBadge(
                            text = stringResource(
                                R.string.today_badge_sun,
                                bundle.astrology.sun.sign.symbol,
                                bundle.astrology.sun.sign.displayName
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        QuickBadge(
                            text = stringResource(
                                R.string.today_badge_master,
                                bundle.bazi.dayMaster.hanzi,
                                bundle.bazi.dayMaster.element.label
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        QuickBadge(
                            text = "LP ${bundle.numerology.lifePath}",
                            modifier = Modifier.weight(0.65f)
                        )
                    }
                }
                }
            }
        }

        // Daily Energy & Actionable Decision Score
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                QuotaSoftNudgeBanner(
                    quota = quota,
                    onEnableEcoLite = onEnableEcoLite,
                    onOpenPlan = onOpenAiPlan
                )

                MilestoneCelebrationCard(
                    milestone = activeMilestone,
                    onSupportClick = onOpenDonationDialog,
                    onDismiss = onDismissMilestone
                )

                HomeDonationBanner(
                    visible = showHomeDonationBanner,
                    onSupportClick = onOpenDonationDialog,
                    onDismiss = onDismissHomeDonationBanner
                )

                if (bundle.profile.createdAt == null) {
                    StaggeredReveal(delayMillis = 0) {
                        Surface(
                            color = DeepCelestial,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onEditProfile)
                                .testTag("personalize_birth_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = stringResource(R.string.cd_personalize_chart),
                                    tint = ChampagneGold,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.today_personalize_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = LuminousAmber
                                    )
                                    Text(
                                        text = stringResource(R.string.today_personalize_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedStarlight
                                    )
                                }
                                Text("${stringResource(R.string.action_set)} →", style = MaterialTheme.typography.labelLarge, color = ChampagneGold)
                            }
                        }
                    }
                }

                StaggeredReveal(delayMillis = 40) {
                CelestialCard(highlighted = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ScoreRingGauge(
                            score = bundle.dailyEnergy.overallScore,
                            label = stringResource(R.string.today_energy_label),
                            size = 108.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = bundle.dailyEnergy.focusHeadline,
                                style = MaterialTheme.typography.titleMedium,
                                color = LuminousAmber
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = bundle.dailyEnergy.negotiationAdvice,
                                style = MaterialTheme.typography.bodyMedium,
                                color = IvoryInk.copy(alpha = 0.9f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Biorhythm Waves
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricProgressBar(stringResource(R.string.today_bio_intellectual), bundle.dailyEnergy.intellectualBio, AstralViolet)
                        MetricProgressBar(stringResource(R.string.today_bio_emotional), bundle.dailyEnergy.emotionalBio, RoseQuartz)
                        MetricProgressBar(stringResource(R.string.today_bio_physical), bundle.dailyEnergy.physicalBio, JadeEmerald)
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Actionable Timing & Transit Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = DeepCelestial,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Schedule, null, tint = ChampagneGold, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(stringResource(R.string.today_deep_work), style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(bundle.dailyEnergy.deepWorkWindow, style = MaterialTheme.typography.bodySmall, color = IvoryInk)
                            }
                        }
                        Surface(
                            color = DeepCelestial,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.CalendarMonth, null, tint = JadeEmerald, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(stringResource(R.string.today_day_pillar), style = MaterialTheme.typography.labelSmall, color = JadeEmerald)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${bundle.dailyEnergy.todayBaZiPillar.hanziPair} ${bundle.dailyEnergy.todayBaZiPillar.title}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IvoryInk
                                )
                                Text(
                                    text = stringResource(R.string.today_lucky_color, bundle.dailyEnergy.luckyColor),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedStarlight
                                )
                            }
                        }
                    }

                    val voiceNarrator = LocalVoiceNarrator.current
                    if (voiceNarrator != null) {
                        val voiceState by voiceNarrator.state.collectAsStateWithLifecycle()
                        val isSpeakingBriefing = voiceState.isSpeaking && voiceState.activeSourceId == "daily_energy_briefing"
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            color = if (isSpeakingBriefing) RoseQuartz.copy(alpha = 0.16f) else JadeEmerald.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isSpeakingBriefing) RoseQuartz.copy(alpha = 0.65f) else JadeEmerald.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    val spokenBriefing = resources.getString(
                                        R.string.today_voice_briefing_template,
                                        bundle.profile.displayName,
                                        bundle.dailyEnergy.overallScore,
                                        bundle.dailyEnergy.focusHeadline,
                                        bundle.dailyEnergy.negotiationAdvice,
                                        bundle.dailyEnergy.deepWorkWindow,
                                        bundle.dailyEnergy.todayBaZiPillar.title,
                                        bundle.dailyEnergy.luckyColor
                                    )
                                    voiceNarrator.toggleSpeak("daily_energy_briefing", spokenBriefing, aiLanguage)
                                }
                                .testTag("today_listen_briefing_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (isSpeakingBriefing) Icons.Rounded.StopCircle else Icons.Rounded.VolumeUp,
                                    contentDescription = stringResource(if (isSpeakingBriefing) R.string.today_stop_briefing else R.string.today_listen_briefing),
                                    tint = if (isSpeakingBriefing) RoseQuartz else JadeEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(if (isSpeakingBriefing) R.string.today_stop_briefing else R.string.today_listen_briefing),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSpeakingBriefing) RoseQuartz else JadeEmerald
                                )
                            }
                        }
                    }
                }
                }

                // Daily Mood Check-In linked to Cosmic Energy Score
                StaggeredReveal(delayMillis = 75) {
                    DailyMoodCheckInCard(
                        energyScore = bundle.dailyEnergy.overallScore,
                        checkIns = moodCheckIns,
                        onSaveMoodCheckIn = onSaveMoodCheckIn
                    )
                }

                // Offline Daily Tarot Card of the Day (0 credits)
                StaggeredReveal(delayMillis = 90) {
                    DailyTarotCard(
                        birthYear = bundle.profile.birthYear,
                        birthMonth = bundle.profile.birthMonth,
                        birthDay = bundle.profile.birthDay,
                        onCardShared = onCardShared
                    )
                }

                // Live Astronomical Moon Phase Card (0 credits, offline)
                StaggeredReveal(delayMillis = 96) {
                    MoonPhaseCard()
                }

                // Today's Western Transit Highlight
                StaggeredReveal(delayMillis = 100) {
                CelestialCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = AstralViolet, modifier = Modifier.size(18.dp))
                        Text(
                            text = stringResource(
                                R.string.today_active_transit,
                                bundle.astrology.todayTransit.transitBody,
                                bundle.astrology.todayTransit.aspectName,
                                bundle.astrology.todayTransit.natalBody
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = IvoryInk
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = bundle.astrology.todayTransit.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedStarlight
                    )
                }
                }

                // Cross-System AI Synthesis Console
                StaggeredReveal(delayMillis = 160) {
                CelestialCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(20.dp))
                        Text(
                            text = stringResource(R.string.today_synthesis_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = LuminousAmber
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.today_synthesis_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedStarlight
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = focusQuestion,
                        onValueChange = { if (it.length <= 300) focusQuestion = it },
                        placeholder = { Text(stringResource(R.string.today_synthesis_hint)) },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("synthesis_question_input")
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        presetPrompts.forEach { preset ->
                            FilterChip(
                                selected = focusQuestion == preset,
                                onClick = { focusQuestion = preset },
                                label = { Text(preset, style = MaterialTheme.typography.bodySmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ChampagneGold.copy(alpha = 0.2f),
                                    selectedLabelColor = LuminousAmber
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { onRunSynthesis(focusQuestion) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChampagneGold,
                            contentColor = ObsidianNight
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("run_synthesis_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.today_synthesis_cta), fontWeight = FontWeight.Bold)
                    }
                }
                }

                AiResponseCard(
                    title = stringResource(R.string.today_synthesis_card_title),
                    state = synthesisState,
                    featureSource = "SYNTHESIS",
                    onRetry = { onRunSynthesis(focusQuestion) },
                    onFlagContent = onFlagAi,
                    onShare = { text ->
                        ShareCardRenderer.shareOracleCard(
                            context = context,
                            modeTitle = "5-System Synthesis",
                            drawnSummary = "${bundle.astrology.sun.sign.symbol} ${bundle.astrology.sun.sign.displayName} · ${bundle.bazi.dayMaster.name} ${bundle.bazi.dayMaster.element.label} · LP ${bundle.numerology.lifePath}",
                            question = focusQuestion.ifBlank { "30-Day Holistic Guidance" },
                            excerpt = text
                        )
                        onCardShared()
                    }
                )

                if (synthesisState is AiStreamState.Success) {
                    PostOperationSupportCard(
                        visible = showPostOpSupportCard,
                        taskLabel = "Holistic Synthesis",
                        onSupportClick = onOpenDonationDialog,
                        onDismiss = onDismissPostOpSupport
                    )
                }

                // Multi-Turn Astral Guide Chat (Sliding 8-Turn Window + Local Reflex Fallback)
                StaggeredReveal(delayMillis = 200) {
                    CelestialCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, tint = JadeEmerald, modifier = Modifier.size(19.dp))
                                Column {
                                    Text(stringResource(R.string.today_chat_title), style = MaterialTheme.typography.headlineSmall, color = IvoryInk)
                                    Text(stringResource(R.string.today_chat_sub), style = MaterialTheme.typography.labelSmall, color = MutedStarlight)
                                }
                            }
                            if (chatMessages.isNotEmpty()) {
                                IconButton(
                                    onClick = onClearChat,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(48.dp)
                                        .testTag("clear_chat_button")
                                ) {
                                    Icon(Icons.Rounded.DeleteSweep, contentDescription = stringResource(R.string.action_clear), tint = MutedStarlight, modifier = Modifier.size(20.dp))
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        if (chatMessages.isEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                presetPrompts.forEach { starter ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { onSendChatMessage(starter) },
                                        label = { Text(starter, style = MaterialTheme.typography.bodySmall) }
                                    )
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                chatMessages.forEach { msg ->
                                    Surface(
                                        color = if (msg.isUser) DeepBronze.copy(alpha = 0.72f) else DeepCelestial,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(
                                            0.8.dp,
                                            if (msg.isUser) ChampagneGold.copy(alpha = 0.45f) else BorderGoldSubtle
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = stringResource(if (msg.isUser) R.string.today_chat_you else R.string.today_chat_guide),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (msg.isUser) LuminousAmber else JadeEmerald
                                                )
                                                if (!msg.isUser && msg.tierUsed != null) {
                                                    AiTierBadge(tier = msg.tierUsed)
                                                }
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = msg.text,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = IvoryInk
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (chatLoading) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PulsingCosmicLoader(size = 20.dp)
                                Text(stringResource(R.string.today_chat_thinking), style = MaterialTheme.typography.bodySmall, color = MutedStarlight)
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = chatInput,
                                onValueChange = { if (it.length <= 280) chatInput = it },
                                placeholder = { Text(stringResource(R.string.today_chat_hint)) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("astral_chat_input")
                            )
                            Button(
                                onClick = {
                                    val msg = chatInput.trim()
                                    if (msg.isNotEmpty()) {
                                        chatInput = ""
                                        onSendChatMessage(msg)
                                    }
                                },
                                enabled = chatInput.isNotBlank() && !chatLoading,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = JadeEmerald, contentColor = ObsidianNight),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("astral_chat_send_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // Quick Shortcut to Signature Studio
                Surface(
                    color = DeepCelestial,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, BorderGoldSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenInkStudio)
                        .testTag("shortcut_ink_studio_card")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.today_ink_shortcut_title), style = MaterialTheme.typography.titleMedium, color = LuminousAmber)
                            Text(
                                stringResource(R.string.today_ink_shortcut_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedStarlight
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text("${stringResource(R.string.action_open)} →", style = MaterialTheme.typography.labelLarge, color = ChampagneGold)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickBadge(text: String, modifier: Modifier = Modifier) {
    Surface(
        color = DeepCelestial.copy(alpha = 0.88f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, BorderGoldSubtle),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = IvoryInk,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        )
    }
}
