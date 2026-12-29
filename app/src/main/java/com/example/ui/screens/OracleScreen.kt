package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.core.content.ContextCompat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.OracleReading
import com.example.domain.engine.DrawnTarotCard
import com.example.domain.engine.IChingCastResult
import com.example.domain.engine.JournalInsightsEngine
import com.example.domain.share.ShareCardRenderer
import com.example.ui.components.AiResponseCard
import com.example.ui.components.CelestialCard
import com.example.ui.components.LocalAiLanguage
import com.example.ui.components.LocalVoiceNarrator
import com.example.ui.components.MajorArcanaGuideSheet
import com.example.ui.components.PostOperationSupportCard
import com.example.ui.components.StaggeredReveal
import com.example.ui.components.TalismanGenState
import com.example.ui.components.TalismanStudioSection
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
import com.example.ui.viewmodel.DataUiState
import com.example.ui.viewmodel.HolisticChartBundle
import kotlinx.coroutines.delay
import kotlin.math.sqrt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OracleScreen(
    bundle: HolisticChartBundle,
    hasByokKey: Boolean,
    talismanState: TalismanGenState,
    drawnTarot: List<DrawnTarotCard>,
    tarotAiState: AiStreamState,
    iChingLines: List<Int>,
    iChingResult: IChingCastResult?,
    iChingAiState: AiStreamState,
    dreamAiState: AiStreamState,
    oracleHistory: DataUiState<List<OracleReading>>,
    onDrawTarot: () -> Unit,
    onInterpretTarot: (String) -> Unit,
    onCastIChingLine: () -> Unit,
    onCastFullIChing: () -> Unit,
    onResetIChing: () -> Unit,
    onInterpretIChing: (String) -> Unit,
    onInterpretDream: (dreamText: String, moodTag: String) -> Unit,
    onGenerateTalisman: (intention: String, style: String) -> Unit,
    onOpenByokSettings: () -> Unit,
    onToggleFavorite: (readingId: String, favorite: Boolean) -> Unit,
    onDeleteReading: (String) -> Unit,
    onFlagAi: (source: String, reason: String, excerpt: String) -> Unit,
    onCardShared: () -> Unit = {},
    showPostOpSupportCard: Boolean = false,
    onOpenDonationDialog: () -> Unit = {},
    onDismissPostOpSupport: () -> Unit = {}
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val haptic = LocalHapticFeedback.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var dilemma by rememberSaveable { mutableStateOf("") }
    var dreamText by rememberSaveable { mutableStateOf("") }
    var dreamMood by rememberSaveable { mutableStateOf("Vivid") }
    var isListeningDream by remember { mutableStateOf(false) }
    var voiceStatusNote by remember { mutableStateOf<String?>(null) }
    var lastShakeMs by remember { mutableLongStateOf(0L) }
    var expandedJournalId by remember { mutableStateOf<String?>(null) }
    var journalFilter by rememberSaveable { mutableStateOf("ALL") }
    var journalDreamMoodFilter by rememberSaveable { mutableStateOf("ALL") }
    var journalSearchQuery by rememberSaveable { mutableStateOf("") }
    var showTarotGuide by rememberSaveable { mutableStateOf(false) }

    val speechAvailable = remember(context) { SpeechRecognizer.isRecognitionAvailable(context) }
    val speechRecognizer = remember(context, speechAvailable) {
        if (speechAvailable) SpeechRecognizer.createSpeechRecognizer(context) else null
    }

    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListeningDream = true
                voiceStatusNote = resources.getString(R.string.oracle_voice_listening)
            }
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() { isListeningDream = false }
            override fun onError(error: Int) {
                isListeningDream = false
                voiceStatusNote = resources.getString(R.string.oracle_voice_paused)
            }
            override fun onResults(results: Bundle?) {
                isListeningDream = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty().trim()
                if (spoken.isNotEmpty()) {
                    dreamText = if (dreamText.isBlank()) spoken else "$dreamText $spoken".take(1000)
                    voiceStatusNote = resources.getString(R.string.oracle_voice_transcribed)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
        onDispose {
            runCatching { speechRecognizer?.destroy() }
        }
    }

    val startVoiceCapture: () -> Unit = {
        if (speechRecognizer == null) {
            voiceStatusNote = resources.getString(R.string.oracle_voice_unavailable)
        } else {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_PROMPT, resources.getString(R.string.oracle_voice_prompt))
            }
            runCatching { speechRecognizer.startListening(intent) }
                .onFailure {
                    isListeningDream = false
                    voiceStatusNote = resources.getString(R.string.oracle_voice_mic_error)
                }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceCapture()
        } else {
            voiceStatusNote = resources.getString(R.string.oracle_voice_permission_denied)
        }
    }

    val quickDilemmas = listOf(
        "Should I take the new career opportunity?",
        "What am I overlooking in this relationship?",
        "Best timing for my next big move?"
    )

    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnCastIChingLine by rememberUpdatedState(onCastIChingLine)

    LaunchedEffect(selectedTab) {
        if (selectedTab != 2 && isListeningDream) {
            runCatching { speechRecognizer?.cancel() }
            isListeningDream = false
        }
    }

    DisposableEffect(lifecycleOwner, speechRecognizer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                runCatching { speechRecognizer?.cancel() }
                isListeningDream = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Real Android Accelerometer Shake Detector active during I Ching mode (RESUMED only)
    DisposableEffect(selectedTab, context, lifecycleOwner) {
        if (selectedTab != 1) {
            onDispose { }
        } else {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val x = event.values[0]
                    val y = event.values[1]
                    val z = event.values[2]
                    val gForce = sqrt((x * x + y * y + z * z).toDouble()) / SensorManager.GRAVITY_EARTH
                    val now = System.currentTimeMillis()
                    if (gForce > 2.15 && now - lastShakeMs > 750L) {
                        lastShakeMs = now
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        latestOnCastIChingLine()
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            if (accel != null && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
            }
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> {
                        if (accel != null) {
                            sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
                        }
                    }
                    Lifecycle.Event.ON_PAUSE -> sensorManager?.unregisterListener(listener)
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                sensorManager?.unregisterListener(listener)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Atmospheric Oracle Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_oracle_banner),
                contentDescription = stringResource(R.string.cd_oracle_header),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            val bg = MaterialTheme.colorScheme.background
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(bg.copy(alpha = 0.2f), bg.copy(alpha = 0.85f))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(stringResource(R.string.oracle_kicker), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.oracle_title), style = MaterialTheme.typography.headlineLarge, color = IvoryInk)
            }
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
            edgePadding = 12.dp
        ) {
            listOf(
                stringResource(R.string.oracle_tab_tarot),
                stringResource(R.string.oracle_tab_iching),
                stringResource(R.string.oracle_tab_dreams),
                stringResource(R.string.oracle_tab_talisman),
                stringResource(R.string.oracle_tab_journal)
            ).forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    modifier = Modifier.testTag("oracle_tab_$idx"),
                    text = {
                        Text(
                            text = label,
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
            label = "oracle_tab_transition",
            modifier = Modifier.weight(1f)
        ) { activeTab ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (activeTab == 0 || activeTab == 1) {
                    item {
                        StaggeredReveal(delayMillis = 0) {
                            CelestialCard(modifier = Modifier.widthIn(max = 620.dp)) {
                                Text(stringResource(R.string.oracle_dilemma_title), style = MaterialTheme.typography.titleSmall, color = LuminousAmber)
                                Spacer(Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = dilemma,
                                    onValueChange = { if (it.length <= 350) dilemma = it },
                                    placeholder = { Text(stringResource(R.string.oracle_dilemma_hint)) },
                                    minLines = 2,
                                    maxLines = 3,
                                    modifier = Modifier.fillMaxWidth().testTag("oracle_dilemma_input")
                                )
                                Spacer(Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    quickDilemmas.forEach { preset ->
                                        FilterChip(
                                            selected = dilemma == preset,
                                            onClick = { dilemma = preset },
                                            label = { Text(preset, style = MaterialTheme.typography.bodySmall) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = ChampagneGold.copy(alpha = 0.22f),
                                                selectedLabelColor = LuminousAmber
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                when (activeTab) {
                0 -> {
                    // Contextual 3-Card Tarot Spread with 3D Flip Reveal
                    item {
                        StaggeredReveal(delayMillis = 60) {
                        CelestialCard(modifier = Modifier.widthIn(max = 620.dp), highlighted = true) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.oracle_tarot_title),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = LuminousAmber,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    IconButton(
                                        onClick = { showTarotGuide = true },
                                        modifier = Modifier.testTag("oracle_tarot_guide_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MenuBook,
                                            contentDescription = stringResource(R.string.tarot_guide_title),
                                            tint = ChampagneGold
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onDrawTarot()
                                        },
                                        modifier = Modifier.testTag("draw_tarot_button")
                                    ) {
                                        Icon(Icons.Rounded.Style, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(if (drawnTarot.isEmpty()) R.string.oracle_draw_cards else R.string.oracle_redraw))
                                    }
                                }
                            }
                            Spacer(Modifier.height(14.dp))

                            if (drawnTarot.isEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    listOf("Situation", "Challenge", "Guidance").forEach { pos ->
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable(onClick = onDrawTarot),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Image(
                                                painter = painterResource(id = R.drawable.img_tarot_card_back),
                                                contentDescription = stringResource(R.string.cd_draw_card, pos),
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(0.68f)
                                                    .clip(RoundedCornerShape(14.dp))
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Text(pos, style = MaterialTheme.typography.labelSmall, color = MutedStarlight)
                                        }
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    drawnTarot.forEachIndexed { idx, drawn ->
                                        TarotFlipCard(
                                            drawn = drawn,
                                            revealDelayMs = idx * 180L,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.oracle_tap_flip),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedStarlight,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Spacer(Modifier.height(14.dp))
                            Button(
                                onClick = { onInterpretTarot(dilemma) },
                                enabled = drawnTarot.isNotEmpty(),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ChampagneGold,
                                    contentColor = ObsidianNight
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("interpret_tarot_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.oracle_interpret_tarot), fontWeight = FontWeight.Bold)
                            }
                        }
                        }
                    }

                    item {
                        Column(modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth()) {
                            AiResponseCard(
                                title = stringResource(R.string.oracle_tarot_card_title),
                                state = tarotAiState,
                                featureSource = "TAROT",
                                onRetry = { onInterpretTarot(dilemma) },
                                onFlagContent = { reason, excerpt -> onFlagAi("TAROT", reason, excerpt) },
                                onShare = { text ->
                                    val summary = drawnTarot.joinToString(" · ") { "${it.card.name}${if (it.reversed) " (R)" else ""}" }
                                    ShareCardRenderer.shareOracleCard(
                                        context = context,
                                        modeTitle = "Tarot Spread",
                                        drawnSummary = summary.ifBlank { "3-Card Major Arcana" },
                                        question = dilemma.ifBlank { "What should I focus on right now?" },
                                        excerpt = text
                                    )
                                    onCardShared()
                                }
                            )
                            if (tarotAiState is AiStreamState.Success) {
                                Spacer(Modifier.height(10.dp))
                                PostOperationSupportCard(
                                    visible = showPostOpSupportCard,
                                    taskLabel = "Tarot Guidance",
                                    onSupportClick = onOpenDonationDialog,
                                    onDismiss = onDismissPostOpSupport
                                )
                            }
                        }
                    }
                }

                1 -> {
                    // I Ching 3-Coin Oracle with Accelerometer Shake
                    item {
                        CelestialCard(modifier = Modifier.widthIn(max = 620.dp), highlighted = true) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.Vibration, null, tint = JadeEmerald, modifier = Modifier.size(18.dp))
                                    Text(stringResource(R.string.oracle_iching_shake), style = MaterialTheme.typography.titleSmall, color = JadeEmerald)
                                }
                                if (iChingLines.isNotEmpty()) {
                                    IconButton(onClick = onResetIChing) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = MutedStarlight)
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.oracle_iching_lines, iChingLines.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedStarlight
                            )
                            Spacer(Modifier.height(14.dp))

                            // Visual Hexagram Line Stack
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(148.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(DeepCelestial)
                                    .padding(vertical = 16.dp, horizontal = 44.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (iChingLines.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.oracle_iching_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedStarlight
                                    )
                                } else {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val rowStep = size.height / 6f
                                        for (idx in 0 until iChingLines.size) {
                                            val value = iChingLines[idx]
                                            // Line 0 is bottom, line 5 is top
                                            val y = size.height - (idx + 0.5f) * rowStep
                                            val isYang = value == 7 || value == 9
                                            val isChanging = value == 6 || value == 9
                                            val lineColor = if (isChanging) JadeEmerald else LuminousAmber
                                            val strokeW = 10f
                                            if (isYang) {
                                                drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeW, StrokeCap.Round)
                                            } else {
                                                val gap = size.width * 0.14f
                                                val mid = size.width / 2f
                                                drawLine(lineColor, Offset(0f, y), Offset(mid - gap / 2f, y), strokeW, StrokeCap.Round)
                                                drawLine(lineColor, Offset(mid + gap / 2f, y), Offset(size.width, y), strokeW, StrokeCap.Round)
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            // Visual 3-Coin Toss Indicator for latest line cast
                            AnimatedVisibility(visible = iChingLines.isNotEmpty()) {
                                val latest = iChingLines.lastOrNull() ?: 7
                                val coinFaces = when (latest) {
                                    6 -> listOf("T" to 2, "T" to 2, "T" to 2)
                                    7 -> listOf("H" to 3, "T" to 2, "T" to 2)
                                    8 -> listOf("H" to 3, "H" to 3, "T" to 2)
                                    else -> listOf("H" to 3, "H" to 3, "H" to 3)
                                }
                                val lineDesc = when (latest) {
                                    6 -> "Old Yin (Changing · 6)"
                                    7 -> "Young Yang (7)"
                                    8 -> "Young Yin (8)"
                                    else -> "Old Yang (Changing · 9)"
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    coinFaces.forEach { (face, pts) ->
                                        Surface(
                                            shape = CircleShape,
                                            color = if (face == "H") DeepBronze else DeepCelestial,
                                            border = BorderStroke(1.2.dp, if (face == "H") ChampagneGold else BorderGoldSubtle),
                                            modifier = Modifier
                                                .padding(horizontal = 5.dp)
                                                .size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "$face·$pts",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (face == "H") LuminousAmber else MutedStarlight
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = lineDesc,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (latest == 6 || latest == 9) JadeEmerald else ChampagneGold
                                    )
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onCastIChingLine()
                                    },
                                    modifier = Modifier.weight(1f).testTag("cast_iching_line_button")
                                ) {
                                    Icon(Icons.Rounded.Casino, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (iChingLines.size >= 6) stringResource(R.string.oracle_new_cast)
                                        else stringResource(R.string.oracle_cast_line, iChingLines.size + 1)
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onCastFullIChing()
                                    },
                                    modifier = Modifier.weight(1f).testTag("cast_full_iching_button")
                                ) {
                                    Text(stringResource(R.string.oracle_instant_cast))
                                }
                            }

                            if (iChingResult != null) {
                                Spacer(Modifier.height(14.dp))
                                Surface(
                                    color = DeepCelestial,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = "${iChingResult.primaryHexagram.unicode}  #${iChingResult.primaryHexagram.number} ${iChingResult.primaryHexagram.name}",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = LuminousAmber
                                        )
                                        Text(
                                            text = iChingResult.primaryHexagram.viName,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = JadeEmerald
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = iChingResult.primaryHexagram.essence,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = IvoryInk
                                        )
                                        if (iChingResult.relatingHexagram != null) {
                                            Spacer(Modifier.height(8.dp))
                                            Text(
                                                text = stringResource(
                                                    R.string.oracle_iching_changing_lines,
                                                    iChingResult.changingLineIndices.joinToString(", "),
                                                    "${iChingResult.relatingHexagram.unicode} #${iChingResult.relatingHexagram.number} ${iChingResult.relatingHexagram.name}"
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = ChampagneGold
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                Button(
                                    onClick = { onInterpretIChing(dilemma) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ChampagneGold,
                                        contentColor = ObsidianNight
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("interpret_iching_button")
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.oracle_interpret_iching), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    item {
                        Column(modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth()) {
                            AiResponseCard(
                                title = stringResource(R.string.oracle_iching_card_title),
                                state = iChingAiState,
                                featureSource = "ICHING",
                                onRetry = { onInterpretIChing(dilemma) },
                                onFlagContent = { reason, excerpt -> onFlagAi("ICHING", reason, excerpt) },
                                onShare = { text ->
                                    val summary = iChingResult?.let { c ->
                                        "${c.primaryHexagram.unicode} #${c.primaryHexagram.number} ${c.primaryHexagram.name}" +
                                            (c.relatingHexagram?.let { " → #${it.number} ${it.name}" } ?: "")
                                    } ?: "I Ching Hexagram"
                                    ShareCardRenderer.shareOracleCard(
                                        context = context,
                                        modeTitle = "I Ching · Kinh Dịch",
                                        drawnSummary = summary,
                                        question = dilemma.ifBlank { "Wisest course of action" },
                                        excerpt = text
                                    )
                                    onCardShared()
                                }
                            )
                            if (iChingAiState is AiStreamState.Success) {
                                Spacer(Modifier.height(10.dp))
                                PostOperationSupportCard(
                                    visible = showPostOpSupportCard,
                                    taskLabel = "I Ching Counsel",
                                    onSupportClick = onOpenDonationDialog,
                                    onDismiss = onDismissPostOpSupport
                                )
                            }
                        }
                    }
                }

                2 -> {
                    // Voice-to-Dream Journal (On-Device SpeechRecognizer + Jungian/BaZi AI)
                    item {
                        StaggeredReveal(delayMillis = 0) {
                            CelestialCard(modifier = Modifier.widthIn(max = 620.dp), highlighted = true) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.NightlightRound, null, tint = ChampagneGold, modifier = Modifier.size(20.dp))
                                        Column {
                                            Text(stringResource(R.string.oracle_dream_title), style = MaterialTheme.typography.headlineSmall, color = LuminousAmber)
                                            Text(stringResource(R.string.oracle_dream_sub), style = MaterialTheme.typography.labelSmall, color = MutedStarlight)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            if (isListeningDream) {
                                                runCatching { speechRecognizer?.stopListening() }
                                                isListeningDream = false
                                            } else {
                                                val hasPerm = ContextCompat.checkSelfPermission(
                                                    context,
                                                    Manifest.permission.RECORD_AUDIO
                                                ) == PackageManager.PERMISSION_GRANTED
                                                if (hasPerm) {
                                                    startVoiceCapture()
                                                } else {
                                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                }
                                            }
                                        },
                                        border = BorderStroke(1.dp, if (isListeningDream) RoseQuartz else JadeEmerald),
                                        modifier = Modifier.testTag("dream_voice_record_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isListeningDream) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                            contentDescription = stringResource(if (isListeningDream) R.string.action_stop else R.string.oracle_dictate),
                                            tint = if (isListeningDream) RoseQuartz else JadeEmerald,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = stringResource(if (isListeningDream) R.string.action_stop else R.string.oracle_dictate),
                                            color = if (isListeningDream) RoseQuartz else JadeEmerald
                                        )
                                    }
                                }

                                if (voiceStatusNote != null) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(voiceStatusNote!!, style = MaterialTheme.typography.labelSmall, color = JadeEmerald)
                                }

                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = dreamText,
                                    onValueChange = { if (it.length <= 1000) dreamText = it },
                                    placeholder = { Text(stringResource(R.string.oracle_dream_hint)) },
                                    minLines = 3,
                                    maxLines = 5,
                                    modifier = Modifier.fillMaxWidth().testTag("dream_narrative_input")
                                )

                                Spacer(Modifier.height(10.dp))
                                Text(stringResource(R.string.oracle_waking_mood), style = MaterialTheme.typography.labelSmall, color = MutedStarlight)
                                Spacer(Modifier.height(4.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(
                                        "Vivid" to R.string.dream_mood_vivid,
                                        "Peaceful" to R.string.dream_mood_peaceful,
                                        "Anxious" to R.string.dream_mood_anxious,
                                        "Mystical" to R.string.dream_mood_mystical,
                                        "Recurring" to R.string.dream_mood_recurring
                                    ).forEach { (moodKey, labelRes) ->
                                        FilterChip(
                                            selected = dreamMood == moodKey,
                                            onClick = { dreamMood = moodKey },
                                            label = { Text(stringResource(labelRes), style = MaterialTheme.typography.bodySmall) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = ChampagneGold.copy(alpha = 0.22f),
                                                selectedLabelColor = LuminousAmber
                                            )
                                        )
                                    }
                                }

                                Spacer(Modifier.height(12.dp))
                                Button(
                                    onClick = { onInterpretDream(dreamText, dreamMood) },
                                    enabled = dreamText.trim().length >= 8,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ChampagneGold,
                                        contentColor = ObsidianNight
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("interpret_dream_button")
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.oracle_decode_dream), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    item {
                        Column(modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth()) {
                            AiResponseCard(
                                title = stringResource(R.string.oracle_dream_card_title),
                                state = dreamAiState,
                                featureSource = "DREAM",
                                onRetry = { onInterpretDream(dreamText, dreamMood) },
                                onFlagContent = { reason, excerpt -> onFlagAi("DREAM", reason, excerpt) },
                                onShare = { text ->
                                    ShareCardRenderer.shareOracleCard(
                                        context = context,
                                        modeTitle = "Dream Decoder",
                                        drawnSummary = "$dreamMood Mood · Jungian & BaZi Lens",
                                        question = dreamText.take(120),
                                        excerpt = text
                                    )
                                    onCardShared()
                                }
                            )
                            if (dreamAiState is AiStreamState.Success) {
                                Spacer(Modifier.height(10.dp))
                                PostOperationSupportCard(
                                    visible = showPostOpSupportCard,
                                    taskLabel = "Dream Decoding",
                                    onSupportClick = onOpenDonationDialog,
                                    onDismiss = onDismissPostOpSupport
                                )
                            }
                        }
                    }
                }

                3 -> {
                    // BYOK-Gated Visual Talisman Studio ($0 developer API cost)
                    item {
                        StaggeredReveal(delayMillis = 0) {
                            TalismanStudioSection(
                                bundle = bundle,
                                hasByokKey = hasByokKey,
                                talismanState = talismanState,
                                onGenerateTalisman = onGenerateTalisman,
                                onOpenByokSettings = onOpenByokSettings,
                                onCardShared = onCardShared,
                                modifier = Modifier.widthIn(max = 620.dp)
                            )
                        }
                    }
                }

                else -> {
                    // Saved Oracle, Dream & Synthesis Journal
                    when (oracleHistory) {
                        DataUiState.Loading -> item {
                            Text(stringResource(R.string.loading_short), style = MaterialTheme.typography.bodySmall, color = MutedStarlight)
                        }
                        is DataUiState.Error -> item {
                            Text(oracleHistory.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        is DataUiState.Success -> {
                            val allEntries = oracleHistory.data
                            val trimmedQuery = journalSearchQuery.trim()
                            val moodCounts = JournalInsightsEngine.moodCounts(allEntries)
                            val recurringSymbols = JournalInsightsEngine.findRecurringSymbols(allEntries, maxSymbols = 8)
                            val effectiveMoodFilter = if (journalFilter == "ALL" || journalFilter == "DREAM" || journalFilter == "FAVORITES") {
                                journalDreamMoodFilter
                            } else {
                                "ALL"
                            }
                            val filteredEntries = JournalInsightsEngine.filterEntries(
                                entries = allEntries,
                                modeFilter = journalFilter,
                                dreamMoodFilter = effectiveMoodFilter,
                                searchQuery = trimmedQuery
                            )

                            item {
                                OutlinedTextField(
                                    value = journalSearchQuery,
                                    onValueChange = { journalSearchQuery = it },
                                    singleLine = true,
                                    placeholder = { Text(stringResource(R.string.oracle_journal_search)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = null,
                                            tint = ChampagneGold
                                        )
                                    },
                                    trailingIcon = {
                                        if (journalSearchQuery.isNotEmpty()) {
                                            IconButton(
                                                onClick = { journalSearchQuery = "" },
                                                modifier = Modifier.testTag("journal_search_clear")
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
                                        .widthIn(max = 620.dp)
                                        .fillMaxWidth()
                                        .testTag("journal_search_input")
                                )
                            }

                            item {
                                FlowRow(
                                    modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(
                                        "ALL" to stringResource(R.string.oracle_journal_filter_all),
                                        "FAVORITES" to stringResource(R.string.oracle_journal_filter_saved),
                                        "TAROT" to stringResource(R.string.oracle_tab_tarot),
                                        "ICHING" to stringResource(R.string.oracle_tab_iching),
                                        "DREAM" to stringResource(R.string.oracle_tab_dreams),
                                        "SYNTHESIS" to "AI"
                                    ).forEach { (code, label) ->
                                        val count = when (code) {
                                            "ALL" -> allEntries.size
                                            "FAVORITES" -> allEntries.count { it.favorite }
                                            else -> allEntries.count { it.mode.equals(code, ignoreCase = true) }
                                        }
                                        val chipText = if (code == "ALL" || count > 0) "$label ($count)" else label
                                        FilterChip(
                                            selected = journalFilter == code,
                                            onClick = { journalFilter = code },
                                            leadingIcon = if (code == "FAVORITES") {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Bookmark,
                                                        contentDescription = null,
                                                        tint = if (journalFilter == code) LuminousAmber else ChampagneGold,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            } else null,
                                            label = { Text(chipText, style = MaterialTheme.typography.bodySmall) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = ChampagneGold.copy(alpha = 0.22f),
                                                selectedLabelColor = LuminousAmber
                                            ),
                                            modifier = Modifier.testTag("journal_filter_${code.lowercase()}")
                                        )
                                    }
                                }
                            }

                            if (moodCounts.isNotEmpty() && (journalFilter == "DREAM" || journalFilter == "ALL" || journalFilter == "FAVORITES")) {
                                item {
                                    Column(
                                        modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.journal_mood_filter_label),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MutedStarlight
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            val allMoodSelected = journalDreamMoodFilter == "ALL"
                                            FilterChip(
                                                selected = allMoodSelected,
                                                onClick = { journalDreamMoodFilter = "ALL" },
                                                label = { Text(stringResource(R.string.oracle_journal_filter_all), style = MaterialTheme.typography.labelSmall) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = JadeEmerald.copy(alpha = 0.22f),
                                                    selectedLabelColor = JadeEmerald
                                                ),
                                                modifier = Modifier.testTag("journal_mood_filter_all")
                                            )
                                            JournalInsightsEngine.DREAM_MOOD_KEYS.forEach { moodKey ->
                                                val mCount = moodCounts[moodKey] ?: 0
                                                if (mCount > 0 || journalDreamMoodFilter == moodKey) {
                                                    val moodLabelRes = when (moodKey) {
                                                        "Vivid" -> R.string.dream_mood_vivid
                                                        "Peaceful" -> R.string.dream_mood_peaceful
                                                        "Anxious" -> R.string.dream_mood_anxious
                                                        "Mystical" -> R.string.dream_mood_mystical
                                                        else -> R.string.dream_mood_recurring
                                                    }
                                                    FilterChip(
                                                        selected = journalDreamMoodFilter == moodKey,
                                                        onClick = {
                                                            journalDreamMoodFilter = if (journalDreamMoodFilter == moodKey) "ALL" else moodKey
                                                        },
                                                        label = {
                                                            Text(
                                                                text = "${stringResource(moodLabelRes)} ($mCount)",
                                                                style = MaterialTheme.typography.labelSmall
                                                            )
                                                        },
                                                        colors = FilterChipDefaults.filterChipColors(
                                                            selectedContainerColor = JadeEmerald.copy(alpha = 0.22f),
                                                            selectedLabelColor = JadeEmerald
                                                        ),
                                                        modifier = Modifier.testTag("journal_mood_filter_${moodKey.lowercase()}")
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (recurringSymbols.isNotEmpty()) {
                                item {
                                    CelestialCard(
                                        modifier = Modifier
                                            .widthIn(max = 620.dp)
                                            .testTag("journal_recurring_symbols_card")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.journal_symbols_title),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = LuminousAmber
                                        )
                                        Text(
                                            text = stringResource(R.string.journal_symbols_desc),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MutedStarlight
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            recurringSymbols.forEach { symbol ->
                                                val isActive = journalSearchQuery.equals(symbol.keyword, ignoreCase = true)
                                                FilterChip(
                                                    selected = isActive,
                                                    onClick = {
                                                        journalSearchQuery = if (isActive) "" else symbol.keyword
                                                    },
                                                    label = {
                                                        Text(
                                                            text = "${symbol.keyword} ×${symbol.count}",
                                                            style = MaterialTheme.typography.labelSmall
                                                        )
                                                    },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = ChampagneGold.copy(alpha = 0.24f),
                                                        selectedLabelColor = LuminousAmber
                                                    ),
                                                    modifier = Modifier.testTag("journal_symbol_chip_${symbol.keyword.lowercase()}")
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (filteredEntries.isEmpty()) {
                                item {
                                    CelestialCard(modifier = Modifier.widthIn(max = 620.dp)) {
                                        val emptyRes = when {
                                            allEntries.isEmpty() -> R.string.oracle_journal_empty
                                            trimmedQuery.isNotEmpty() -> R.string.oracle_journal_no_match
                                            else -> R.string.oracle_journal_empty_filter
                                        }
                                        Text(
                                            text = stringResource(emptyRes),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MutedStarlight
                                        )
                                    }
                                }
                            } else {
                                items(filteredEntries.size, key = { filteredEntries[it].id }) { index ->
                                    val entry = filteredEntries[index]
                                    val isExpanded = expandedJournalId == entry.id
                                    CelestialCard(
                                        highlighted = entry.favorite,
                                        modifier = Modifier
                                            .widthIn(max = 620.dp)
                                            .animateContentSize(animationSpec = tween(240, easing = FastOutSlowInEasing))
                                            .clip(RoundedCornerShape(20.dp))
                                            .clickable {
                                                expandedJournalId = if (isExpanded) null else entry.id
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    entry.mode,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = ChampagneGold,
                                                    maxLines = 1,
                                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                                )
                                                if (entry.favorite) {
                                                    Text(
                                                        text = stringResource(R.string.oracle_journal_pinned_badge),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = LuminousAmber,
                                                        maxLines = 1,
                                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                val narrator = LocalVoiceNarrator.current
                                                val lang = LocalAiLanguage.current
                                                val vState = narrator?.state?.collectAsStateWithLifecycle()?.value
                                                val jSourceId = "journal_${entry.id}"
                                                val speakingEntry = vState?.isSpeaking == true && vState.activeSourceId == jSourceId
                                                if (narrator != null && entry.interpretation.isNotBlank()) {
                                                    IconButton(
                                                        onClick = {
                                                            narrator.toggleSpeak(
                                                                jSourceId,
                                                                "${entry.question}. ${entry.interpretation}",
                                                                lang
                                                            )
                                                        },
                                                        modifier = Modifier.size(48.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = if (speakingEntry) Icons.Rounded.StopCircle else Icons.Rounded.VolumeUp,
                                                            contentDescription = stringResource(
                                                                if (speakingEntry) R.string.cd_stop_narration else R.string.cd_listen_journal
                                                            ),
                                                            tint = if (speakingEntry) RoseQuartz else JadeEmerald,
                                                            modifier = Modifier.size(19.dp)
                                                        )
                                                    }
                                                }
                                                IconButton(
                                                    onClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onToggleFavorite(entry.id, !entry.favorite)
                                                    },
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .testTag("journal_favorite_${entry.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = if (entry.favorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                                        contentDescription = stringResource(
                                                            if (entry.favorite) R.string.cd_unsave_reading else R.string.cd_save_reading
                                                        ),
                                                        tint = if (entry.favorite) LuminousAmber else MutedStarlight,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                Icon(
                                                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                    contentDescription = stringResource(
                                                        if (isExpanded) R.string.cd_collapse_reading else R.string.cd_expand_reading
                                                    ),
                                                    tint = MutedStarlight,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                IconButton(
                                                    onClick = { onDeleteReading(entry.id) },
                                                    modifier = Modifier.size(48.dp)
                                                ) {
                                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.cd_delete_reading), tint = MutedStarlight, modifier = Modifier.size(20.dp))
                                                }
                                            }
                                        }
                                        Text(entry.question, style = MaterialTheme.typography.titleMedium, color = IvoryInk)
                                        Text(entry.drawnSummary, style = MaterialTheme.typography.labelSmall, color = JadeEmerald)
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = entry.interpretation,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MutedStarlight,
                                            maxLines = if (isExpanded) Int.MAX_VALUE else 4
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        if (!isExpanded && entry.interpretation.length > 180) {
                                            Text(
                                                text = stringResource(R.string.oracle_tap_expand),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ChampagneGold
                                            )
                                            Spacer(Modifier.height(6.dp))
                                        }
                                        val shareTextTitle = stringResource(R.string.oracle_journal_share_text)
                                        val shareCardTitle = stringResource(R.string.oracle_journal_share_card)
                                        val appName = stringResource(R.string.app_name)
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    ShareCardRenderer.shareOracleCard(
                                                        context = context,
                                                        modeTitle = entry.mode,
                                                        drawnSummary = entry.drawnSummary,
                                                        question = entry.question,
                                                        excerpt = entry.interpretation
                                                    )
                                                    onCardShared()
                                                },
                                                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                modifier = Modifier.testTag("journal_share_card_btn_${entry.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Image,
                                                    contentDescription = null,
                                                    tint = ChampagneGold,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(Modifier.width(5.dp))
                                                Text(
                                                    text = shareCardTitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ChampagneGold
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    val body = buildString {
                                                        appendLine("$appName · ${entry.mode}")
                                                        if (entry.question.isNotBlank()) appendLine(entry.question)
                                                        if (entry.drawnSummary.isNotBlank()) appendLine(entry.drawnSummary)
                                                        appendLine()
                                                        append(entry.interpretation)
                                                    }
                                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                        type = "text/plain"
                                                        putExtra(Intent.EXTRA_SUBJECT, "$appName · ${entry.mode}")
                                                        putExtra(Intent.EXTRA_TEXT, body)
                                                    }
                                                    runCatching {
                                                        context.startActivity(Intent.createChooser(sendIntent, shareTextTitle))
                                                    }
                                                    onCardShared()
                                                },
                                                border = BorderStroke(1.dp, BorderGoldSubtle),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                modifier = Modifier.testTag("journal_share_text_${entry.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Share,
                                                    contentDescription = null,
                                                    tint = LuminousAmber,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(Modifier.width(5.dp))
                                                Text(
                                                    text = shareTextTitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = LuminousAmber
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
    }

    if (showTarotGuide) {
        MajorArcanaGuideSheet(
            onDismiss = { showTarotGuide = false }
        )
    }
}

@Composable
private fun TarotFlipCard(
    drawn: DrawnTarotCard,
    revealDelayMs: Long,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density
    var flipped by remember(drawn) { mutableStateOf(false) }

    LaunchedEffect(drawn) {
        flipped = false
        delay(revealDelayMs + 80L)
        flipped = true
    }

    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
        label = "tarot_flip"
    )

    Box(
        modifier = modifier
            .aspectRatio(0.60f)
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * density
            }
            .clip(RoundedCornerShape(14.dp))
            .clickable { flipped = !flipped }
    ) {
        if (rotation <= 90f) {
            // Card Back Face
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = R.drawable.img_tarot_card_back),
                    contentDescription = "${drawn.position} card back",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            // Major Arcana Front Face (counter-rotated 180° so text reads normally)
            Surface(
                color = DeepCelestial,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.2.dp,
                    if (drawn.reversed) RoseQuartz.copy(alpha = 0.75f) else ChampagneGold.copy(alpha = 0.75f)
                ),
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationY = 180f }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = drawn.position.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedStarlight,
                        maxLines = 1
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = drawn.card.roman,
                            style = MaterialTheme.typography.headlineMedium,
                            color = LuminousAmber
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = drawn.card.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = IvoryInk,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(
                                if (drawn.reversed) R.string.daily_tarot_reversed else R.string.daily_tarot_upright
                            ).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (drawn.reversed) RoseQuartz else JadeEmerald
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = if (drawn.reversed) drawn.card.reversedKeywords else drawn.card.uprightKeywords,
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedStarlight,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}
