package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ai.SignatureMakeoverBlueprint
import com.example.data.model.SignatureReading
import com.example.domain.graphology.SignatureCanvasEngine
import com.example.domain.graphology.TimedStrokePoint
import com.example.domain.share.ShareCardRenderer
import com.example.ui.components.AiFlagDialog
import com.example.ui.components.AiTierBadge
import com.example.ui.components.CelestialCard
import com.example.ui.components.MetricProgressBar
import com.example.ui.components.PostOperationSupportCard
import com.example.ui.components.PulsingCosmicLoader
import com.example.ui.components.ScoreRingGauge
import com.example.ui.components.SignatureComparisonCard
import com.example.ui.components.StaggeredReveal
import com.example.ui.theme.AstralViolet
import com.example.ui.theme.BorderGoldSubtle
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepCelestial
import com.example.ui.theme.IvoryInk
import com.example.ui.theme.JadeEmerald
import com.example.ui.theme.LuminousAmber
import com.example.ui.theme.MutedStarlight
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.RoseQuartz
import com.example.ui.viewmodel.DataUiState
import com.example.ui.viewmodel.SignatureAiState
import kotlin.math.tan

@Composable
fun InkStudioScreen(
    userName: String,
    signatureAiState: SignatureAiState,
    historyState: DataUiState<List<SignatureReading>>,
    onAnalyzeSignature: (List<List<TimedStrokePoint>>, Float, Float) -> Unit,
    onAnalyzeSignaturePhoto: (Uri) -> Unit = {},
    onDeleteSignature: (String) -> Unit,
    onFlagAi: (reason: String, excerpt: String) -> Unit,
    onDrawingStateChanged: (Boolean) -> Unit = {},
    onMakeoverMilestone: (Int) -> Unit = {},
    onCardShared: () -> Unit = {},
    showPostOpSupportCard: Boolean = false,
    onOpenDonationDialog: () -> Unit = {},
    onDismissPostOpSupport: () -> Unit = {}
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val strokes = remember { mutableStateListOf<List<TimedStrokePoint>>() }
    var activeStroke by remember { mutableStateOf<List<TimedStrokePoint>>(emptyList()) }
    var isDrawing by remember { mutableStateOf(false) }
    var canvasWidth by remember { mutableFloatStateOf(768f) }
    var canvasHeight by remember { mutableFloatStateOf(384f) }
    var practiceGuide by remember { mutableStateOf<SignatureMakeoverBlueprint?>(null) }
    var celebratedGuideTitle by remember { mutableStateOf<String?>(null) }
    var showFlagDialog by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker for paper signature analysis
    val signaturePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onAnalyzeSignaturePhoto(uri)
        }
    }

    LaunchedEffect(isDrawing) {
        onDrawingStateChanged(isDrawing)
    }

    val allStrokes by remember {
        derivedStateOf {
            if (activeStroke.size >= 2) strokes + listOf(activeStroke) else strokes.toList()
        }
    }
    val liveTelemetry by remember {
        derivedStateOf { SignatureCanvasEngine.extractTelemetry(allStrokes) }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            // Prevent parent LazyColumn from hijacking vertical calligraphy strokes while signing
            userScrollEnabled = !isDrawing,
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                StaggeredReveal {
                    Column(modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth()) {
                        Text(stringResource(R.string.ink_kicker), style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        Text(stringResource(R.string.ink_title), style = MaterialTheme.typography.headlineLarge, color = IvoryInk)
                        Text(
                            text = stringResource(R.string.ink_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedStarlight
                        )
                    }
                }
            }

            // Interactive Touch Calligraphy Canvas
            item {
                StaggeredReveal(delayMillis = 70) {
                    CelestialCard(modifier = Modifier.widthIn(max = 620.dp), highlighted = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Draw, null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                                Text(
                                    text = if (practiceGuide != null) stringResource(R.string.ink_practice_mode, practiceGuide!!.title) else stringResource(R.string.ink_canvas_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = LuminousAmber
                                )
                            }
                            if (practiceGuide != null) {
                                TextButton(onClick = { practiceGuide = null }) {
                                    Text(stringResource(R.string.ink_hide_guide), style = MaterialTheme.typography.labelSmall, color = JadeEmerald)
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))

    val latestOnDrawingStateChanged by rememberUpdatedState(onDrawingStateChanged)
    DisposableEffect(Unit) {
        onDispose { latestOnDrawingStateChanged(false) }
    }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(232.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(DeepCelestial)
                                .onSizeChanged {
                                    canvasWidth = it.width.toFloat().coerceAtLeast(1f)
                                    canvasHeight = it.height.toFloat().coerceAtLeast(1f)
                                }
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        down.consume()
                                        isDrawing = true
                                        var currentPoints = listOf(
                                            TimedStrokePoint(
                                                down.position.x.coerceIn(0f, canvasWidth),
                                                down.position.y.coerceIn(0f, canvasHeight),
                                                System.currentTimeMillis()
                                            )
                                        )
                                        activeStroke = currentPoints
                                        try {
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                if (!change.pressed) {
                                                    change.consume()
                                                    break
                                                }
                                                change.consume()
                                                val pos = change.position
                                                currentPoints = currentPoints + TimedStrokePoint(
                                                    pos.x.coerceIn(0f, canvasWidth),
                                                    pos.y.coerceIn(0f, canvasHeight),
                                                    System.currentTimeMillis()
                                                )
                                                activeStroke = currentPoints
                                            }
                                            if (currentPoints.size >= 2) {
                                                strokes.add(currentPoints)
                                            }
                                        } finally {
                                            activeStroke = emptyList()
                                            isDrawing = false
                                        }
                                    }
                                }
                                .testTag("signature_draw_canvas")
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                // Subtle baseline guide
                                val baseLineY = size.height * 0.72f
                                drawLine(
                                    color = BorderGoldSubtle.copy(alpha = 0.55f),
                                    start = Offset(28f, baseLineY),
                                    end = Offset(size.width - 28f, baseLineY),
                                    strokeWidth = 2f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                                )

                                // Optional AI Makeover Muscle-Memory Tracing Overlay
                                val guide = practiceGuide
                                if (guide != null) {
                                    val angleRad = Math.toRadians(guide.targetSlantDeg.toDouble())
                                    val startX = size.width * 0.14f
                                    val endX = size.width * 0.84f
                                    val startY = size.height * 0.74f
                                    val endY = (startY - (endX - startX) * tan(angleRad).toFloat()).coerceAtLeast(size.height * 0.25f)

                                    drawLine(
                                        color = JadeEmerald.copy(alpha = 0.65f),
                                        start = Offset(startX, startY),
                                        end = Offset(endX, endY),
                                        strokeWidth = 3.5f,
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f))
                                    )
                                    drawCircle(
                                        color = JadeEmerald.copy(alpha = 0.35f),
                                        radius = size.height * 0.18f,
                                        center = Offset(startX + 42f, startY - size.height * 0.22f),
                                        style = Stroke(width = 2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)))
                                    )
                                    if (guide.liftFinaleTail) {
                                        val flourish = Path().apply {
                                            moveTo(endX - 40f, endY + 18f)
                                            quadraticTo(endX + 10f, endY + 8f, endX + 42f, endY - 42f)
                                        }
                                        drawPath(
                                            path = flourish,
                                            color = LuminousAmber.copy(alpha = 0.75f),
                                            style = Stroke(
                                                width = 4f,
                                                cap = StrokeCap.Round,
                                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                                            )
                                        )
                                    }
                                    if (guide.addUnderlineAnchor) {
                                        drawLine(
                                            color = ChampagneGold.copy(alpha = 0.5f),
                                            start = Offset(startX + 10f, size.height * 0.84f),
                                            end = Offset(endX - 20f, size.height * 0.80f),
                                            strokeWidth = 3f,
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(22f, 10f))
                                        )
                                    }
                                }

                                // Dual-layer luminous gold calligraphy strokes (soft aura + crisp ink core)
                                for (stroke in allStrokes) {
                                    if (stroke.size < 2) continue
                                    val path = Path().apply {
                                        moveTo(stroke[0].x, stroke[0].y)
                                        for (i in 1 until stroke.size) {
                                            val prev = stroke[i - 1]
                                            val curr = stroke[i]
                                            quadraticTo(prev.x, prev.y, (prev.x + curr.x) / 2f, (prev.y + curr.y) / 2f)
                                        }
                                        lineTo(stroke.last().x, stroke.last().y)
                                    }
                                    drawPath(
                                        path = path,
                                        color = ChampagneGold.copy(alpha = 0.28f),
                                        style = Stroke(width = 13f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                    )
                                    drawPath(
                                        path = path,
                                        color = LuminousAmber,
                                        style = Stroke(width = 5.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                    )
                                }
                            }

                            if (allStrokes.isEmpty()) {
                                Text(
                                    text = stringResource(if (practiceGuide != null) R.string.ink_hint_trace else R.string.ink_hint_draw),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedStarlight.copy(alpha = 0.75f),
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TelemetryChip(stringResource(R.string.ink_strokes), "${liveTelemetry.strokeCount}", Modifier.weight(0.8f))
                            TelemetryChip(stringResource(R.string.ink_slant), liveTelemetry.slantLabel.substringBefore(" "), Modifier.weight(1f))
                            TelemetryChip(stringResource(R.string.ink_velocity), "${liveTelemetry.averageVelocityPxPerSec.toInt()} px/s", Modifier.weight(1.1f))
                        }

                        val activeGuide = practiceGuide
                        if (activeGuide != null) {
                            val match = SignatureCanvasEngine.computeMakeoverMatch(
                                telemetry = liveTelemetry,
                                targetSlantDeg = activeGuide.targetSlantDeg,
                                liftFinaleTail = activeGuide.liftFinaleTail,
                                addUnderlineAnchor = activeGuide.addUnderlineAnchor
                            )
                            LaunchedEffect(activeGuide.title, isDrawing, match.matchPercent) {
                                if (!isDrawing && liveTelemetry.strokeCount >= 1 && match.matchPercent >= 82 && celebratedGuideTitle != activeGuide.title) {
                                    celebratedGuideTitle = activeGuide.title
                                    onMakeoverMilestone(match.matchPercent)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                color = DeepCelestial,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (match.matchPercent >= 80) JadeEmerald.copy(alpha = 0.7f) else ChampagneGold.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("makeover_match_card")
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                    MetricProgressBar(
                                        label = stringResource(R.string.ink_practice_match),
                                        score = match.matchPercent,
                                        barColor = if (match.matchPercent >= 80) JadeEmerald else LuminousAmber,
                                        trailingText = if (liveTelemetry.strokeCount == 0) "—" else "${match.matchPercent}%"
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = match.coachingHint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedStarlight
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex)
                                },
                                enabled = strokes.isNotEmpty(),
                                modifier = Modifier.weight(0.9f).testTag("signature_undo_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = stringResource(R.string.action_undo), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.action_undo))
                            }
                            OutlinedButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    strokes.clear()
                                    activeStroke = emptyList()
                                },
                                enabled = strokes.isNotEmpty(),
                                modifier = Modifier.weight(0.9f).testTag("signature_clear_button")
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.action_clear), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.action_clear))
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onAnalyzeSignature(allStrokes, canvasWidth, canvasHeight)
                            },
                            enabled = allStrokes.isNotEmpty() && signatureAiState !is SignatureAiState.Loading,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ChampagneGold,
                                contentColor = ObsidianNight
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("analyze_signature_button")
                        ) {
                            if (signatureAiState is SignatureAiState.Loading) {
                                PulsingCosmicLoader(size = 24.dp)
                                Spacer(Modifier.width(10.dp))
                                Text(stringResource(R.string.ink_analyzing), fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.ink_analyze_cta), fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        OutlinedButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                signaturePhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = signatureAiState !is SignatureAiState.Loading,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("import_signature_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                tint = LuminousAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.ink_import_photo),
                                color = LuminousAmber,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.ink_import_photo_desc),
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedStarlight
                        )
                    }
                }
            }

            // AI Graphology Analysis Output
            when (signatureAiState) {
                SignatureAiState.Idle -> Unit
                SignatureAiState.Loading -> Unit
                is SignatureAiState.Error -> {
                    item {
                        CelestialCard(modifier = Modifier.widthIn(max = 620.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.ErrorOutline, null, tint = MaterialTheme.colorScheme.error)
                                Text(signatureAiState.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
                is SignatureAiState.Success -> {
                    val res = signatureAiState.result
                    val tel = signatureAiState.telemetry

                    item {
                        StaggeredReveal {
                            CelestialCard(modifier = Modifier.widthIn(max = 620.dp), highlighted = true) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    ScoreRingGauge(
                                        score = res.fengShuiScore,
                                        label = stringResource(R.string.ink_score_gauge_label),
                                        size = 104.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(stringResource(R.string.ink_archetype), style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                            AiTierBadge(tier = res.tierUsed)
                                        }
                                        Spacer(Modifier.height(3.dp))
                                        Text(res.leadershipStyle, style = MaterialTheme.typography.headlineSmall, color = IvoryInk)
                                        Spacer(Modifier.height(4.dp))
                                        Text(res.emotionalOpenness, style = MaterialTheme.typography.bodySmall, color = MutedStarlight)
                                    }
                                }

                                Spacer(Modifier.height(14.dp))
                                Text(res.summary, style = MaterialTheme.typography.bodyLarge, color = IvoryInk)

                                Spacer(Modifier.height(16.dp))
                                Text(stringResource(R.string.ink_big_five), style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                Spacer(Modifier.height(8.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MetricProgressBar(stringResource(R.string.ink_trait_openness), res.opennessScore, AstralViolet)
                                    MetricProgressBar(stringResource(R.string.ink_trait_conscientiousness), res.conscientiousnessScore, JadeEmerald)
                                    MetricProgressBar(stringResource(R.string.ink_trait_extraversion), res.extraversionScore, ChampagneGold)
                                    MetricProgressBar(stringResource(R.string.ink_trait_agreeableness), res.agreeablenessScore, RoseQuartz)
                                    MetricProgressBar(stringResource(R.string.ink_trait_stability), res.stabilityScore, Color(0xFF5FA8F5))
                                }

                                Spacer(Modifier.height(16.dp))
                                Text(stringResource(R.string.ink_energy_leaks), style = MaterialTheme.typography.labelSmall, color = RoseQuartz)
                                Spacer(Modifier.height(6.dp))
                                res.energyLeaks.forEach { leak ->
                                    Text("• $leak", style = MaterialTheme.typography.bodyMedium, color = IvoryInk.copy(alpha = 0.9f))
                                    Spacer(Modifier.height(3.dp))
                                }

                                Spacer(Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            ShareCardRenderer.shareSignatureCard(
                                                context = context,
                                                userName = userName,
                                                fengShuiScore = res.fengShuiScore,
                                                leadershipStyle = res.leadershipStyle,
                                                slantLabel = tel.slantLabel,
                                                summary = res.summary
                                            )
                                            onCardShared()
                                        },
                                        modifier = Modifier.weight(1f).testTag("share_signature_card_button")
                                    ) {
                                        Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.ink_share_card))
                                    }
                                    TextButton(
                                        onClick = { showFlagDialog = true },
                                        modifier = Modifier.testTag("flag_ai_signature")
                                    ) {
                                        Icon(Icons.Outlined.Flag, contentDescription = stringResource(R.string.flag_ai_content), tint = MutedStarlight, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(stringResource(R.string.action_report), style = MaterialTheme.typography.labelSmall, color = MutedStarlight)
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.disclaimer_short),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedStarlight
                                )
                            }
                        }
                    }

                    item {
                        Box(modifier = Modifier.widthIn(max = 620.dp)) {
                            PostOperationSupportCard(
                                visible = showPostOpSupportCard,
                                taskLabel = stringResource(R.string.ink_title),
                                onSupportClick = onOpenDonationDialog,
                                onDismiss = onDismissPostOpSupport
                            )
                        }
                    }

                    if (res.makeovers.isNotEmpty()) {
                        item {
                            Column(
                                modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(stringResource(R.string.ink_makeovers), style = MaterialTheme.typography.labelMedium, color = LuminousAmber)
                                res.makeovers.forEachIndexed { idx, bp ->
                                    val isActive = practiceGuide == bp
                                    CelestialCard(highlighted = isActive) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("${idx + 1}. ${bp.title}", style = MaterialTheme.typography.titleMedium, color = LuminousAmber)
                                            Text("+${"%.0f".format(bp.targetSlantDeg)}°", style = MaterialTheme.typography.labelSmall, color = JadeEmerald)
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(bp.fengShuiRationale, style = MaterialTheme.typography.bodySmall, color = MutedStarlight)
                                        Spacer(Modifier.height(6.dp))
                                        Text(bp.strokeInstruction, style = MaterialTheme.typography.bodyMedium, color = IvoryInk)
                                        Spacer(Modifier.height(10.dp))
                                        OutlinedButton(
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                practiceGuide = bp
                                                strokes.clear()
                                                activeStroke = emptyList()
                                            },
                                            modifier = Modifier.testTag("practice_makeover_$idx")
                                        ) {
                                            Icon(Icons.Rounded.Visibility, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(stringResource(if (isActive) R.string.ink_guide_active else R.string.ink_practice_overlay))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Saved Signature Readings History
            item {
                Column(modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth()) {
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.ink_recent), style = MaterialTheme.typography.labelMedium, color = MutedStarlight)
                    Spacer(Modifier.height(8.dp))
                    when (historyState) {
                        DataUiState.Loading -> Text(stringResource(R.string.loading_short), style = MaterialTheme.typography.bodySmall, color = MutedStarlight)
                        is DataUiState.Error -> Text(historyState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        is DataUiState.Success -> {
                            if (historyState.data.isEmpty()) {
                                CelestialCard {
                                    Text(
                                        text = stringResource(R.string.ink_empty),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedStarlight
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (historyState.data.size >= 2) {
                                        SignatureComparisonCard(history = historyState.data)
                                    }
                                    historyState.data.take(6).forEach { item ->
                                        CelestialCard {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = item.leadershipStyle,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = LuminousAmber,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = stringResource(R.string.ink_score_format, item.fengShuiScore),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = JadeEmerald
                                                    )
                                                    IconButton(
                                                        onClick = { onDeleteSignature(item.id) },
                                                        modifier = Modifier.size(48.dp).testTag("delete_signature_${item.id}")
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
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = stringResource(R.string.ink_strokes_format, item.slantLabel, item.strokeCount),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MutedStarlight
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(item.summary, style = MaterialTheme.typography.bodySmall, color = IvoryInk.copy(alpha = 0.85f), maxLines = 3)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Flag Dialog hosted cleanly outside LazyColumn so scroll cannot dismiss it
        val successResult = (signatureAiState as? SignatureAiState.Success)?.result
        if (showFlagDialog && successResult != null) {
            AiFlagDialog(
                onDismiss = { showFlagDialog = false },
                onSubmit = { reason ->
                    showFlagDialog = false
                    onFlagAi(reason, successResult.summary.take(300))
                }
            )
        }
    }
}

@Composable
private fun TelemetryChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = DeepCelestial,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, BorderGoldSubtle),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MutedStarlight)
            Text(value, style = MaterialTheme.typography.labelMedium, color = IvoryInk, maxLines = 1)
        }
    }
}
