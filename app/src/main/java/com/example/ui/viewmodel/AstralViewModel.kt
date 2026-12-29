package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.R
import com.example.data.analytics.AppEventLogger
import com.example.data.analytics.AppEventType
import com.example.data.analytics.AutoSuggestionType
import com.example.data.analytics.EngagementStatsSnapshot
import com.example.data.analytics.LoggedAppEvent
import com.example.data.analytics.PromptOutcome
import com.example.data.ai.AiFeature
import com.example.data.ai.AiLanguage
import com.example.data.ai.AiTierUsed
import com.example.data.ai.AstralAiService
import com.example.data.ai.AstralChatMessage
import com.example.data.ai.ByokKeyStore
import com.example.data.ai.LocalReflexEngine
import com.example.data.ai.QuotaSnapshot
import com.example.data.ai.RateLimitOrQuotaException
import com.example.data.ai.RitualAndPrefsStore
import com.example.data.ai.SignatureAnalysisResult
import com.example.data.ai.UsageQuotaManager
import com.example.data.export.BackupImportBundle
import com.example.data.model.CompatibilityRecord
import com.example.data.model.MoodCheckIn
import com.example.data.model.OracleReading
import com.example.data.model.SignatureReading
import com.example.data.model.UserProfile
import com.example.data.repository.AccountDeletionOutcome
import com.example.data.repository.AstralRepository
import com.example.data.repository.LocalGuestStore
import com.example.data.security.AppLockManager
import com.example.domain.donation.DonationPlacementDecision
import com.example.domain.donation.DonationPlacementEngine
import com.example.domain.engagement.AppUpdateAvailability
import com.example.domain.engagement.AutoSuggestionEngine
import com.example.domain.engagement.SuggestionDecision
import com.example.domain.engagement.SuggestionUiContext
import com.example.domain.reminder.DailyBriefingReminderManager
import com.example.domain.engine.AstrologyEngine
import com.example.domain.engine.BaZiChart
import com.example.domain.engine.BaZiEngine
import com.example.domain.engine.BondType
import com.example.domain.engine.CompatibilityEngine
import com.example.domain.engine.DailyEnergyForecast
import com.example.domain.engine.DrawnTarotCard
import com.example.domain.engine.IChingCastResult
import com.example.domain.engine.MoodAlignmentEngine
import com.example.domain.engine.MultiLayerCompatibility
import com.example.domain.engine.NumerologyEngine
import com.example.domain.engine.NumerologyProfile
import com.example.domain.engine.OracleCatalog
import com.example.domain.engine.WesternAstrologyChart
import com.example.domain.graphology.SignatureCanvasEngine
import com.example.domain.graphology.SignatureTelemetry
import com.example.domain.graphology.TimedStrokePoint
import com.example.domain.voice.VoiceReadingNarrator
import com.example.ui.components.ActiveAutoSuggestion
import com.example.ui.components.TalismanGenState
import com.example.widget.DailyEnergyWidgetStore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Loading : AiStreamState
    data class Streaming(val text: String, val tierUsed: AiTierUsed? = null) : AiStreamState
    data class Success(val text: String, val tierUsed: AiTierUsed? = null) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

sealed interface SignatureAiState {
    data object Idle : SignatureAiState
    data object Loading : SignatureAiState
    data class Success(
        val result: SignatureAnalysisResult,
        val telemetry: SignatureTelemetry
    ) : SignatureAiState
    data class Error(val message: String) : SignatureAiState
}

data class QuotaRecoveryContext(
    val feature: AiFeature,
    val reason: String,
    val onRetryWithCloud: () -> Unit,
    val onRetryEcoLite: () -> Unit,
    val onRunLocalFallback: () -> Unit
)

data class HolisticChartBundle(
    val profile: UserProfile,
    val astrology: WesternAstrologyChart,
    val bazi: BaZiChart,
    val numerology: NumerologyProfile,
    val dailyEnergy: DailyEnergyForecast
) {
    fun toAiContextString(): String = buildString {
        appendLine("Name: ${profile.displayName}")
        appendLine("Birth Date: ${profile.birthYear}-${profile.birthMonth}-${profile.birthDay} at ${profile.birthHour}:00")
        appendLine("Western Astrology: Sun ${astrology.sun.sign.displayName} (${astrology.sun.formattedDegree}), Moon ${astrology.moon.sign.displayName}, Rising ${astrology.rising.sign.displayName}, Dominant Element ${astrology.dominantElement.label}, Today's Transit: ${astrology.todayTransit.transitBody} ${astrology.todayTransit.aspectName} ${astrology.todayTransit.natalBody}")
        appendLine("Eastern BaZi: Year ${bazi.yearPillar.title} (${bazi.yearPillar.viTitle}), Month ${bazi.monthPillar.title}, Day Master ${bazi.dayMaster.name} ${bazi.dayMaster.element.label} (${bazi.dayMaster.polarity}), Hour ${bazi.hourPillar.title}, Strongest ${bazi.strongestElement.label}, Balancing Element ${bazi.balancingElement.label}, Tu Vi Main Star: ${bazi.tuViMainStar}, Kua ${bazi.kuaNumber}")
        appendLine("Numerology: Life Path ${numerology.lifePath} (${numerology.lifePathTitle}), Destiny ${numerology.destinyNumber}, Soul Urge ${numerology.soulUrge}, Chaldean ${numerology.chaldeanCompound}/${numerology.chaldeanRoot}, Personal Year ${numerology.personalYear}, Personal Day ${numerology.personalDay}")
        appendLine("Daily Energy Score: ${dailyEnergy.overallScore}/100 (${dailyEnergy.focusHeadline})")
    }
}

class AstralViewModel(
    private val appContext: Context,
    private val repository: AstralRepository,
    private val aiService: AstralAiService,
    private val currentUserId: String,
    private val defaultDisplayName: String
) : ViewModel() {

    private companion object {
        const val TAG = "AstralViewModel"
        const val STOP_TIMEOUT_MS = 5000L
    }

    val isGuestMode: Boolean = currentUserId == LocalGuestStore.GUEST_USER_ID
    private val appContextRef = appContext.applicationContext
    private val byokKeyStore = ByokKeyStore(appContext)
    private val ritualAndPrefs = RitualAndPrefsStore(appContext, currentUserId)
    private val eventLogger = AppEventLogger(appContext, currentUserId)
    val voiceNarrator = VoiceReadingNarrator(appContext)
    private val quotaManager = UsageQuotaManager(
        context = appContext,
        repository = repository,
        userId = currentUserId,
        scope = viewModelScope,
        byokKeyStore = byokKeyStore
    )

    val quotaState: StateFlow<QuotaSnapshot> = quotaManager.state

    private val _talismanState = MutableStateFlow<TalismanGenState>(TalismanGenState.Idle)
    val talismanState: StateFlow<TalismanGenState> = _talismanState.asStateFlow()

    private val _aiLanguage = MutableStateFlow(AiLanguage.resolveForApp(appContext))
    val aiLanguage: StateFlow<AiLanguage> = _aiLanguage.asStateFlow()

    private val _isDeletingAccount = MutableStateFlow(false)
    val isDeletingAccount: StateFlow<Boolean> = _isDeletingAccount.asStateFlow()

    private val _ritualStreakDays = MutableStateFlow(ritualAndPrefs.recordDailyCheckIn())
    val ritualStreakDays: StateFlow<Int> = _ritualStreakDays.asStateFlow()

    private val _byokVerifyStatus = MutableStateFlow<String?>(null)
    val byokVerifyStatus: StateFlow<String?> = _byokVerifyStatus.asStateFlow()

    private val _byokVerifying = MutableStateFlow(false)
    val byokVerifying: StateFlow<Boolean> = _byokVerifying.asStateFlow()

    private val _simulateUpdateAvailable = MutableStateFlow(false)
    val simulateUpdateAvailable: StateFlow<Boolean> = _simulateUpdateAvailable.asStateFlow()

    private val _engagementStats = MutableStateFlow(eventLogger.startSessionIfNeeded(BuildConfig.VERSION_CODE))
    val engagementStats: StateFlow<EngagementStatsSnapshot> = _engagementStats.asStateFlow()

    private val _recentAppEvents = MutableStateFlow(eventLogger.getRecentEvents())
    val recentAppEvents: StateFlow<List<LoggedAppEvent>> = _recentAppEvents.asStateFlow()

    private val _lastSuggestionDecision = MutableStateFlow(SuggestionDecision(globalBlockReason = "app_start_grace"))
    val lastSuggestionDecision: StateFlow<SuggestionDecision> = _lastSuggestionDecision.asStateFlow()

    private val _activeAutoSuggestion = MutableStateFlow<ActiveAutoSuggestion?>(null)
    val activeAutoSuggestion: StateFlow<ActiveAutoSuggestion?> = _activeAutoSuggestion.asStateFlow()

    private val _donationPlacement = MutableStateFlow(DonationPlacementDecision())
    val donationPlacement: StateFlow<DonationPlacementDecision> = _donationPlacement.asStateFlow()

    private val _showDonationAutoPrompt = MutableStateFlow(false)
    val showDonationAutoPrompt: StateFlow<Boolean> = _showDonationAutoPrompt.asStateFlow()

    private val _activeMilestone = MutableStateFlow<Int?>(null)
    val activeMilestone: StateFlow<Int?> = _activeMilestone.asStateFlow()

    private var liveUiContext = SuggestionUiContext(ritualStreakDays = _ritualStreakDays.value)
    private var pendingEvaluationJob: Job? = null
    private var synthesisJob: Job? = null
    private var chatJob: Job? = null
    private var dreamJob: Job? = null
    private var signatureJob: Job? = null
    private var tarotJob: Job? = null
    private var iChingJob: Job? = null
    private var bondJob: Job? = null
    private var talismanJob: Job? = null

    val chartBundleState: StateFlow<DataUiState<HolisticChartBundle>> =
        repository.observeProfile(currentUserId)
            .map<UserProfile?, DataUiState<HolisticChartBundle>> { fetched ->
                val profile = fetched ?: UserProfile(
                    userId = currentUserId,
                    displayName = defaultDisplayName.ifBlank { appContextRef.getString(R.string.default_display_name) },
                    birthYear = 1995,
                    birthMonth = 8,
                    birthDay = 14,
                    birthHour = 10,
                    aiConsentAccepted = true
                )
                DataUiState.Success(buildBundle(profile))
            }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing profile", root)
                emit(DataUiState.Error(root.message ?: appContextRef.getString(R.string.err_load_profile)))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DataUiState.Loading)

    val signatureHistory: StateFlow<DataUiState<List<SignatureReading>>> =
        repository.observeSignatureReadings(currentUserId)
            .map<List<SignatureReading>, DataUiState<List<SignatureReading>>> { DataUiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                emit(DataUiState.Error(root.message ?: appContextRef.getString(R.string.err_load_signatures)))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DataUiState.Loading)

    val oracleHistory: StateFlow<DataUiState<List<OracleReading>>> =
        repository.observeOracleReadings(currentUserId)
            .map<List<OracleReading>, DataUiState<List<OracleReading>>> { DataUiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                emit(DataUiState.Error(root.message ?: appContextRef.getString(R.string.err_load_journal)))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DataUiState.Loading)

    val compatibilityHistory: StateFlow<DataUiState<List<CompatibilityRecord>>> =
        repository.observeCompatibilities(currentUserId)
            .map<List<CompatibilityRecord>, DataUiState<List<CompatibilityRecord>>> { DataUiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                emit(DataUiState.Error(root.message ?: appContextRef.getString(R.string.err_load_bonds)))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DataUiState.Loading)

    val moodCheckIns: StateFlow<List<MoodCheckIn>> =
        repository.observeMoodCheckIns(currentUserId)
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    fun saveDailyMoodCheckIn(moodKey: String, energyScore: Int, note: String) {
        val dateIso = MoodAlignmentEngine.todayIso()
        viewModelScope.launch {
            val res = repository.saveMoodCheckIn(
                dateIso = dateIso,
                moodKey = moodKey,
                energyScore = energyScore,
                note = note
            )
            if (res.isSuccess) {
                val combined = (moodCheckIns.value.filterNot { it.dateIso == dateIso } + MoodCheckIn(
                    dateIso = dateIso,
                    moodKey = moodKey,
                    energyScore = energyScore,
                    note = note
                ))
                val updatedStreak = MoodAlignmentEngine.calculateStreakDays(combined, dateIso)
                DailyEnergyWidgetStore.saveMoodSnapshotAndNotifyWidget(
                    context = appContextRef,
                    moodKey = moodKey,
                    streakDays = updatedStreak
                )
                _snackbarMessage.value = appContextRef.getString(R.string.mood_saved_toast)
            } else {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage
                    ?: appContextRef.getString(R.string.err_load_profile)
            }
        }
    }

    fun restoreBackupBundle(bundle: BackupImportBundle) {
        viewModelScope.launch {
            var restoredCount = 0
            // 0. Restore birth profile when present in backup
            bundle.profile?.let { profile ->
                val res = repository.saveOrUpdateProfile(
                    displayName = profile.displayName,
                    birthYear = profile.birthYear,
                    birthMonth = profile.birthMonth,
                    birthDay = profile.birthDay,
                    birthHour = profile.birthHour,
                    aiConsentAccepted = profile.aiConsentAccepted
                )
                if (res.isSuccess) restoredCount++
            }
            // 1. Restore mood check-ins (idempotent by dateIso)
            bundle.moodCheckIns.forEach { mood ->
                val res = repository.saveMoodCheckIn(
                    dateIso = mood.dateIso,
                    moodKey = mood.moodKey,
                    energyScore = mood.energyScore,
                    note = mood.note
                )
                if (res.isSuccess) restoredCount++
            }
            // 2. Restore saved compatibility bonds (skip exact partner+date+type duplicates)
            val existingBonds = (compatibilityHistory.value as? DataUiState.Success)?.data.orEmpty()
                .mapTo(mutableSetOf()) { "${it.partnerName.lowercase()}|${it.partnerBirthYear}-${it.partnerBirthMonth}-${it.partnerBirthDay}|${it.bondType}" }
            bundle.savedBonds.forEach { bond ->
                val key = "${bond.partnerName.lowercase()}|${bond.partnerBirthYear}-${bond.partnerBirthMonth}-${bond.partnerBirthDay}|${bond.bondType}"
                if (key !in existingBonds) {
                    val res = repository.saveCompatibility(
                        partnerName = bond.partnerName,
                        bondType = bond.bondType,
                        partnerBirthYear = bond.partnerBirthYear,
                        partnerBirthMonth = bond.partnerBirthMonth,
                        partnerBirthDay = bond.partnerBirthDay,
                        overallScore = bond.overallScore,
                        astrologyScore = bond.astrologyScore,
                        baziScore = bond.baziScore,
                        numerologyScore = bond.numerologyScore,
                        resonanceTitle = bond.resonanceTitle,
                        aiInsight = bond.aiInsight
                    )
                    if (res.isSuccess) {
                        restoredCount++
                        existingBonds.add(key)
                    }
                }
            }
            // 3. Restore oracle readings (skip exact mode+question+interpretation prefix duplicates)
            val existingOracle = (oracleHistory.value as? DataUiState.Success)?.data.orEmpty()
                .mapTo(mutableSetOf()) { "${it.mode}|${it.question}|${it.interpretation.take(80)}" }
            bundle.oracleReadings.forEach { reading ->
                val key = "${reading.mode}|${reading.question}|${reading.interpretation.take(80)}"
                if (key !in existingOracle) {
                    val res = repository.saveOracleReading(
                        mode = reading.mode,
                        question = reading.question,
                        drawnSummary = reading.drawnSummary,
                        interpretation = reading.interpretation,
                        favorite = reading.favorite
                    )
                    if (res.isSuccess) {
                        restoredCount++
                        existingOracle.add(key)
                    }
                }
            }
            // 4. Restore signature summaries (skip exact score+summary prefix duplicates)
            val existingSigs = (signatureHistory.value as? DataUiState.Success)?.data.orEmpty()
                .mapTo(mutableSetOf()) { "${it.fengShuiScore}|${it.summary.take(80)}" }
            bundle.signatureReadings.forEach { sig ->
                val key = "${sig.fengShuiScore}|${sig.summary.take(80)}"
                if (key !in existingSigs) {
                    val res = repository.saveSignatureReading(
                        fengShuiScore = sig.fengShuiScore,
                        slantLabel = sig.slantLabel,
                        leadershipStyle = sig.leadershipStyle,
                        summary = sig.summary,
                        energyLeaks = sig.energyLeaks,
                        makeoverTitles = sig.makeoverTitles,
                        strokeCount = sig.strokeCount,
                        avgVelocity = sig.avgVelocity
                    )
                    if (res.isSuccess) {
                        restoredCount++
                        existingSigs.add(key)
                    }
                }
            }
            _snackbarMessage.value = appContextRef.getString(
                R.string.settings_import_success_format,
                restoredCount
            )
        }
    }

    private val _synthesisState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val synthesisState: StateFlow<AiStreamState> = _synthesisState.asStateFlow()

    private val _signatureAiState = MutableStateFlow<SignatureAiState>(SignatureAiState.Idle)
    val signatureAiState: StateFlow<SignatureAiState> = _signatureAiState.asStateFlow()

    private val _drawnTarot = MutableStateFlow<List<DrawnTarotCard>>(emptyList())
    val drawnTarot: StateFlow<List<DrawnTarotCard>> = _drawnTarot.asStateFlow()

    private val _tarotAiState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val tarotAiState: StateFlow<AiStreamState> = _tarotAiState.asStateFlow()

    private val _iChingLines = MutableStateFlow<List<Int>>(emptyList())
    val iChingLines: StateFlow<List<Int>> = _iChingLines.asStateFlow()

    private val _iChingResult = MutableStateFlow<IChingCastResult?>(null)
    val iChingResult: StateFlow<IChingCastResult?> = _iChingResult.asStateFlow()

    private val _iChingAiState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val iChingAiState: StateFlow<AiStreamState> = _iChingAiState.asStateFlow()

    private val _dreamAiState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val dreamAiState: StateFlow<AiStreamState> = _dreamAiState.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<AstralChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<AstralChatMessage>> = _chatMessages.asStateFlow()

    private val _chatLoading = MutableStateFlow(false)
    val chatLoading: StateFlow<Boolean> = _chatLoading.asStateFlow()

    private val _activeBond = MutableStateFlow<MultiLayerCompatibility?>(null)
    val activeBond: StateFlow<MultiLayerCompatibility?> = _activeBond.asStateFlow()

    private val _bondAiState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val bondAiState: StateFlow<AiStreamState> = _bondAiState.asStateFlow()

    private val _quotaRecovery = MutableStateFlow<QuotaRecoveryContext?>(null)
    val quotaRecovery: StateFlow<QuotaRecoveryContext?> = _quotaRecovery.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        refreshTelemetrySnapshot(triggerEvent = AppEventType.APP_SESSION_START)
        viewModelScope.launch {
            repository.observeUsageQuota(currentUserId)
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Quota sync fallback to local mirror", firestoreError ?: error)
                }
                .collect { remote ->
                    quotaManager.syncFromRemote(remote)
                }
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun dismissQuotaRecovery() {
        _quotaRecovery.value = null
    }

    fun currentUpdateAvailability(): AppUpdateAvailability {
        val currentCode = BuildConfig.VERSION_CODE
        val currentName = BuildConfig.VERSION_NAME
        return if (BuildConfig.DEBUG && _simulateUpdateAvailable.value) {
            val major = currentName.substringBefore('.').toIntOrNull() ?: 1
            val minor = currentName.substringAfter('.', "0").toIntOrNull() ?: 0
            AppUpdateAvailability(
                installedVersionCode = currentCode,
                installedVersionName = currentName,
                latestVersionCode = currentCode + 1,
                latestVersionName = "$major.${minor + 1}",
                releaseNotes = appContextRef.getString(R.string.update_release_notes),
                isRecommended = true
            )
        } else {
            AppUpdateAvailability(
                installedVersionCode = currentCode,
                installedVersionName = currentName,
                latestVersionCode = currentCode,
                latestVersionName = currentName
            )
        }
    }

    fun toggleSimulateUpdateAvailable(enabled: Boolean) {
        if (!BuildConfig.DEBUG) return
        _simulateUpdateAvailable.value = enabled
        refreshTelemetrySnapshot(triggerEvent = liveUiContext.triggerEvent)
    }

    fun updateUiEngagementState(
        currentScreen: String? = null,
        isUserDrawing: Boolean? = null,
        hasModalOpen: Boolean? = null,
        isSplashVisible: Boolean? = null
    ) {
        val previousScreen = liveUiContext.currentScreen
        liveUiContext = liveUiContext.copy(
            currentScreen = currentScreen ?: liveUiContext.currentScreen,
            isUserDrawing = isUserDrawing ?: liveUiContext.isUserDrawing,
            hasModalOpen = hasModalOpen ?: liveUiContext.hasModalOpen,
            isSplashVisible = isSplashVisible ?: liveUiContext.isSplashVisible,
            isAiBusy = isAnyAiBusy(),
            ritualStreakDays = _ritualStreakDays.value
        )
        if (currentScreen != null && currentScreen != previousScreen) {
            eventLogger.logEvent(AppEventType.SCREEN_VIEWED, detail = currentScreen)
            refreshTelemetrySnapshot(triggerEvent = AppEventType.SCREEN_VIEWED)
            if (currentScreen == "today") {
                scheduleSuggestionEvaluation(AppEventType.SCREEN_VIEWED, delayMs = 1200L)
            }
        } else {
            refreshTelemetrySnapshot(triggerEvent = liveUiContext.triggerEvent)
        }
    }

    fun recordCardShared(cardType: String) {
        eventLogger.logEvent(AppEventType.CARD_SHARED, detail = cardType)
        refreshTelemetrySnapshot(triggerEvent = AppEventType.CARD_SHARED)
    }

    fun recordMakeoverHighMatch(scorePercent: Int) {
        eventLogger.logEvent(
            AppEventType.SIGNATURE_MAKEOVER_HIGH_MATCH,
            detail = "makeover_practice",
            scoreOrMetric = scorePercent
        )
        scheduleSuggestionEvaluation(AppEventType.SIGNATURE_MAKEOVER_HIGH_MATCH)
    }

    fun runManualSchedulerCheck() {
        val decision = refreshTelemetrySnapshot(triggerEvent = liveUiContext.triggerEvent, recordDiagnostic = true)
        val chosen = decision.selectedSuggestion
        if (chosen != null && _activeAutoSuggestion.value == null) {
            val updateInfo = currentUpdateAvailability()
            eventLogger.recordPromptShown(chosen, updateInfo.latestVersionCode, decision.selectedReason)
            refreshTelemetrySnapshot(triggerEvent = liveUiContext.triggerEvent)
            _activeAutoSuggestion.value = ActiveAutoSuggestion(
                type = chosen,
                updateInfo = updateInfo,
                decisionReason = decision.selectedReason,
                readinessScore = decision.selectedScore
            )
        } else {
            _snackbarMessage.value = appContextRef.getString(
                R.string.snack_scheduler_suppressed,
                decision.globalBlockReason ?: decision.selectedReason
            )
        }
    }

    fun onAutoSuggestionAccepted() {
        val active = _activeAutoSuggestion.value ?: return
        _activeAutoSuggestion.value = null
        eventLogger.recordPromptOutcome(
            type = active.type,
            outcome = PromptOutcome.ACCEPTED,
            targetVersionCode = active.updateInfo.latestVersionCode,
            installedVersionCode = active.updateInfo.installedVersionCode
        )
        refreshTelemetrySnapshot()
    }

    fun onAutoSuggestionDismissed() {
        val active = _activeAutoSuggestion.value ?: return
        _activeAutoSuggestion.value = null
        eventLogger.recordPromptOutcome(
            type = active.type,
            outcome = PromptOutcome.DISMISSED,
            targetVersionCode = active.updateInfo.latestVersionCode,
            installedVersionCode = active.updateInfo.installedVersionCode
        )
        refreshTelemetrySnapshot()
    }

    fun onAutoSuggestionOptedOut() {
        val active = _activeAutoSuggestion.value ?: return
        _activeAutoSuggestion.value = null
        eventLogger.recordPromptOutcome(
            type = active.type,
            outcome = PromptOutcome.OPTED_OUT,
            targetVersionCode = active.updateInfo.latestVersionCode,
            installedVersionCode = active.updateInfo.installedVersionCode
        )
        refreshTelemetrySnapshot()
        _snackbarMessage.value = when (active.type) {
            AutoSuggestionType.UPDATE_APP -> appContextRef.getString(R.string.snack_update_skipped, active.updateInfo.latestVersionName)
            AutoSuggestionType.RATE_APP -> appContextRef.getString(R.string.snack_rate_muted)
            AutoSuggestionType.SHARE_APP -> appContextRef.getString(R.string.snack_share_muted)
        }
    }

    fun recordManualSuggestionAction(type: AutoSuggestionType) {
        val updateInfo = currentUpdateAvailability()
        eventLogger.recordPromptOutcome(
            type = type,
            outcome = PromptOutcome.ACCEPTED,
            targetVersionCode = updateInfo.latestVersionCode,
            installedVersionCode = updateInfo.installedVersionCode,
            isManual = true
        )
        refreshTelemetrySnapshot()
    }

    fun showSnackbarMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun logDonationEvent(type: AppEventType, detail: String = "") {
        eventLogger.logEvent(type, detail = detail)
        refreshTelemetrySnapshot(triggerEvent = type)
    }

    fun dismissHomeDonationBanner() {
        eventLogger.recordDonationBannerDismissed()
        refreshTelemetrySnapshot()
    }

    fun dismissPostOperationSupportNudge() {
        eventLogger.recordDonationPostOpNudgeDismissed()
        refreshTelemetrySnapshot()
    }

    fun dismissMilestoneCelebration() {
        _activeMilestone.value = null
    }

    fun onDonationAutoPromptAccepted() {
        _showDonationAutoPrompt.value = false
        eventLogger.recordDonationAutoPromptOutcome(openedDialog = true)
        refreshTelemetrySnapshot()
    }

    fun onDonationAutoPromptDismissed(optOut: Boolean) {
        _showDonationAutoPrompt.value = false
        eventLogger.recordDonationAutoPromptOutcome(openedDialog = false, optOut = optOut)
        refreshTelemetrySnapshot()
        if (optOut) {
            _snackbarMessage.value = appContextRef.getString(R.string.snack_reminders_muted)
        }
    }

    fun activateActiveSupporter(channel: String) {
        eventLogger.activateActiveSupporter(channel)
        _activeMilestone.value = null
        _showDonationAutoPrompt.value = false
        refreshTelemetrySnapshot()
        _snackbarMessage.value = appContextRef.getString(R.string.support_unlock_feedback)
    }

    private fun isAnyAiBusy(): Boolean =
        _synthesisState.value is AiStreamState.Loading ||
            _synthesisState.value is AiStreamState.Streaming ||
            _signatureAiState.value is SignatureAiState.Loading ||
            _tarotAiState.value is AiStreamState.Loading ||
            _tarotAiState.value is AiStreamState.Streaming ||
            _iChingAiState.value is AiStreamState.Loading ||
            _iChingAiState.value is AiStreamState.Streaming ||
            _dreamAiState.value is AiStreamState.Loading ||
            _dreamAiState.value is AiStreamState.Streaming ||
            _bondAiState.value is AiStreamState.Loading ||
            _bondAiState.value is AiStreamState.Streaming ||
            _chatLoading.value

    private fun refreshTelemetrySnapshot(
        triggerEvent: AppEventType? = null,
        recordDiagnostic: Boolean = false
    ): SuggestionDecision {
        val now = System.currentTimeMillis()
        val stats = eventLogger.getSnapshot()
        liveUiContext = liveUiContext.copy(
            isAiBusy = isAnyAiBusy(),
            ritualStreakDays = _ritualStreakDays.value,
            triggerEvent = triggerEvent
        )
        val decision = AutoSuggestionEngine.evaluate(
            stats = stats,
            ui = liveUiContext,
            updateInfo = currentUpdateAvailability(),
            nowMs = now
        )
        val donationDecision = DonationPlacementEngine.evaluatePlacements(
            stats = stats,
            ui = liveUiContext,
            nowMs = now
        )
        val milestone = donationDecision.activeMilestoneToCelebrate
        if (milestone != null &&
            triggerEvent?.isPositiveSignal == true &&
            !liveUiContext.isSplashVisible &&
            _activeMilestone.value == null
        ) {
            eventLogger.recordMilestoneCelebrated(milestone)
            _activeMilestone.value = milestone
        }
        if (recordDiagnostic) {
            val diag = decision.globalBlockReason ?: "${decision.selectedSuggestion?.key ?: "none"}:${decision.selectedReason}"
            eventLogger.logEvaluationDiagnostic(diag)
        }
        val latestStats = eventLogger.getSnapshot()
        _engagementStats.value = latestStats
        _recentAppEvents.value = eventLogger.getRecentEvents()
        _lastSuggestionDecision.value = decision
        _donationPlacement.value = DonationPlacementEngine.evaluatePlacements(
            stats = latestStats,
            ui = liveUiContext,
            nowMs = now
        )
        return decision
    }

    private fun scheduleSuggestionEvaluation(triggerEvent: AppEventType, delayMs: Long = 1600L) {
        pendingEvaluationJob?.cancel()
        pendingEvaluationJob = viewModelScope.launch {
            delay(delayMs)
            val decision = refreshTelemetrySnapshot(triggerEvent = triggerEvent, recordDiagnostic = false)
            val chosen = decision.selectedSuggestion
            if (chosen != null && _activeAutoSuggestion.value == null && !_showDonationAutoPrompt.value) {
                val updateInfo = currentUpdateAvailability()
                eventLogger.logEvaluationDiagnostic("selected:${chosen.key}(${decision.selectedScore})")
                eventLogger.recordPromptShown(chosen, updateInfo.latestVersionCode, decision.selectedReason)
                refreshTelemetrySnapshot(triggerEvent = triggerEvent)
                _activeAutoSuggestion.value = ActiveAutoSuggestion(
                    type = chosen,
                    updateInfo = updateInfo,
                    decisionReason = decision.selectedReason,
                    readinessScore = decision.selectedScore
                )
                return@launch
            }
            val donationDecision = _donationPlacement.value
            if (donationDecision.showAutoPromptDialog &&
                _activeAutoSuggestion.value == null &&
                !_showDonationAutoPrompt.value
            ) {
                eventLogger.recordDonationAutoPromptShown(donationDecision.autoPromptReason)
                refreshTelemetrySnapshot(triggerEvent = triggerEvent)
                _showDonationAutoPrompt.value = true
            }
        }
    }

    fun setEcoLiteMode(enabled: Boolean) {
        quotaManager.setEcoLiteMode(enabled)
        _snackbarMessage.value = appContextRef.getString(
            if (enabled) R.string.snack_eco_lite_on else R.string.snack_eco_lite_off
        )
    }

    fun claimGraceCreditsAndRetry() {
        val granted = quotaManager.claimGraceCredits()
        val pending = _quotaRecovery.value
        _quotaRecovery.value = null
        if (granted) {
            _snackbarMessage.value = appContextRef.getString(R.string.snack_grace_added)
            pending?.onRetryWithCloud?.invoke()
        } else {
            _snackbarMessage.value = appContextRef.getString(R.string.snack_grace_already_claimed)
        }
    }

    fun setAiLanguage(language: AiLanguage) {
        ritualAndPrefs.setLanguage(language)
        _aiLanguage.value = language
    }

    fun syncAiLanguageFromLocaleTag(tag: String) {
        val resolved = AiLanguage.fromBcp47Tag(tag)
        ritualAndPrefs.setLanguage(resolved)
        _aiLanguage.value = resolved
    }

    fun deleteAccountAndData(onDeleted: () -> Unit) {
        if (_isDeletingAccount.value) return
        viewModelScope.launch {
            _isDeletingAccount.value = true
            voiceNarrator.stop()
            when (val outcome = repository.deleteAllUserDataAndAccount()) {
                AccountDeletionOutcome.Success -> {
                    byokKeyStore.setApiKey(null)
                    ritualAndPrefs.clearAll()
                    DailyBriefingReminderManager.clearAll(appContext)
                    DailyEnergyWidgetStore.clearAll(appContext)
                    AppLockManager.setLockEnabled(appContext, false)
                    synthesisJob?.cancel()
                    chatJob?.cancel()
                    dreamJob?.cancel()
                    signatureJob?.cancel()
                    tarotJob?.cancel()
                    iChingJob?.cancel()
                    bondJob?.cancel()
                    talismanJob?.cancel()
                    _chatMessages.value = emptyList()
                    _talismanState.value = TalismanGenState.Idle
                    _activeBond.value = null
                    _synthesisState.value = AiStreamState.Idle
                    _signatureAiState.value = SignatureAiState.Idle
                    _tarotAiState.value = AiStreamState.Idle
                    _iChingAiState.value = AiStreamState.Idle
                    _dreamAiState.value = AiStreamState.Idle
                    _bondAiState.value = AiStreamState.Idle
                    _isDeletingAccount.value = false
                    _snackbarMessage.value = appContext.getString(R.string.delete_account_success)
                    onDeleted()
                }
                AccountDeletionOutcome.RequiresRecentLogin -> {
                    _isDeletingAccount.value = false
                    _snackbarMessage.value = appContext.getString(R.string.delete_account_reauth_needed)
                }
                is AccountDeletionOutcome.Failure -> {
                    _isDeletingAccount.value = false
                    _snackbarMessage.value = outcome.message
                }
            }
        }
    }

    fun clearByokVerifyStatus() {
        _byokVerifyStatus.value = null
    }

    fun verifyByokKey(rawInput: String?) {
        val candidate = rawInput?.trim()?.takeIf { it.isNotEmpty() } ?: byokKeyStore.getApiKey()
        if (candidate.isNullOrBlank()) {
            _byokVerifyStatus.value = "Paste a Gemini API key first to verify."
            return
        }
        viewModelScope.launch {
            _byokVerifying.value = true
            _byokVerifyStatus.value = null
            val res = aiService.verifyByokKey(candidate)
            _byokVerifyStatus.value = res.fold(
                onSuccess = { it },
                onFailure = { it.localizedMessage ?: "Verification failed." }
            )
            _byokVerifying.value = false
        }
    }

    fun saveByokKey(rawKey: String?) {
        quotaManager.saveByokKey(rawKey)
        _quotaRecovery.value = null
        _byokVerifyStatus.value = null
        _snackbarMessage.value = appContextRef.getString(
            if (rawKey.isNullOrBlank()) R.string.snack_byok_cleared else R.string.snack_byok_saved
        )
    }

    fun updateBirthProfile(
        displayName: String,
        year: Int,
        month: Int,
        day: Int,
        hour: Int
    ) {
        viewModelScope.launch {
            val res = repository.saveOrUpdateProfile(
                displayName = displayName,
                birthYear = year,
                birthMonth = month,
                birthDay = day,
                birthHour = hour,
                aiConsentAccepted = true
            )
            _snackbarMessage.value = if (res.isSuccess) {
                eventLogger.logEvent(AppEventType.PROFILE_SAVED, detail = "birth_chart_updated")
                refreshTelemetrySnapshot(AppEventType.PROFILE_SAVED)
                appContextRef.getString(R.string.snack_profile_saved)
            } else {
                res.exceptionOrNull()?.localizedMessage ?: appContextRef.getString(R.string.snack_profile_error)
            }
        }
    }

    fun runCrossSystemSynthesis(
        focusQuestion: String,
        forceEcoLite: Boolean = false,
        forceLocal: Boolean = false
    ) {
        val bundle = (chartBundleState.value as? DataUiState.Success)?.data ?: return
        val latestSig = (signatureHistory.value as? DataUiState.Success)?.data?.firstOrNull()
        val cleanQuestion = focusQuestion.trim().ifBlank {
            "How can I align my career momentum, energy, and decisions over the next 30 days?"
        }

            if (forceLocal) {
            _quotaRecovery.value = null
            val localText = LocalReflexEngine.generateSynthesis(bundle, cleanQuestion, latestSig, _aiLanguage.value)
            _synthesisState.value = AiStreamState.Success(localText, AiTierUsed.LOCAL_REFLEX)
            eventLogger.logEvent(AppEventType.SYNTHESIS_COMPLETED, detail = "local_reflex")
            scheduleSuggestionEvaluation(AppEventType.SYNTHESIS_COMPLETED)
            viewModelScope.launch {
                repository.saveOracleReading(
                    mode = "SYNTHESIS",
                    question = cleanQuestion,
                    drawnSummary = "${bundle.astrology.sun.sign.displayName} · ${bundle.bazi.dayMaster.name} ${bundle.bazi.dayMaster.element.label} · LP ${bundle.numerology.lifePath} (Local)",
                    interpretation = localText
                )
            }
            return
        }

        if (!quotaManager.canRunCloudCall()) {
            eventLogger.logEvent(AppEventType.QUOTA_LIMIT_HIT, detail = "synthesis_precheck")
            refreshTelemetrySnapshot(AppEventType.QUOTA_LIMIT_HIT)
            _quotaRecovery.value = QuotaRecoveryContext(
                feature = AiFeature.SYNTHESIS,
                reason = "You've reached today's free cloud allowance (${quotaState.value.dailyLimit}/${quotaState.value.dailyLimit}).",
                onRetryWithCloud = { runCrossSystemSynthesis(cleanQuestion) },
                onRetryEcoLite = { runCrossSystemSynthesis(cleanQuestion, forceEcoLite = true) },
                onRunLocalFallback = { runCrossSystemSynthesis(cleanQuestion, forceLocal = true) }
            )
            return
        }

        synthesisJob?.cancel()
        synthesisJob = viewModelScope.launch {
            _quotaRecovery.value = null
            _synthesisState.value = AiStreamState.Loading
            val sigLine = if (latestSig != null) {
                "Latest Signature Graphology: Score ${latestSig.fengShuiScore}/100, Slant ${latestSig.slantLabel}, Leadership: ${latestSig.leadershipStyle}."
            } else {
                "Signature Graphology: Not scanned yet (invite user to try Ink Studio for deeper insight)."
            }

            val prompt = """
                Synthesize ALL active self-discovery systems below into ONE cohesive, grounded consultation answering the user's focus question.
                Do NOT list three isolated generic horoscopes—cross-reference how Western Astrology, Eastern BaZi/Tu Vi, Numerology, and Signature Graphology interact!

                ${bundle.toAiContextString()}
                $sigLine

                User's Focus Question: "$cleanQuestion"

                Structure your response concisely with:
                1. Core Pattern (how your Sun/Moon, BaZi Day Master, and Life Path interact on this question)
                2. Timing & Energy Window (using today's transit + Personal Day/Year)
                3. 3 Concrete Action Steps for this week
                Language requirement: ${_aiLanguage.value.promptInstruction}
            """.trimIndent()

            val preferLite = forceEcoLite || quotaManager.shouldPreferEcoLite()
            val byokKey = byokKeyStore.getApiKey()
            val byokUsed = !byokKey.isNullOrBlank()
            val lease = if (!aiService.isUsingFunctionsProxy) {
                quotaManager.tryReserveQuota(AiFeature.SYNTHESIS, byokUsed = byokUsed)
            } else null
            if (!aiService.isUsingFunctionsProxy && lease == null) {
                _synthesisState.value = AiStreamState.Idle
                eventLogger.logEvent(AppEventType.QUOTA_LIMIT_HIT, detail = "synthesis_atomic_limit")
                refreshTelemetrySnapshot(AppEventType.QUOTA_LIMIT_HIT)
                _quotaRecovery.value = QuotaRecoveryContext(
                    feature = AiFeature.SYNTHESIS,
                    reason = "You've reached today's free cloud allowance (${quotaState.value.dailyLimit}/${quotaState.value.dailyLimit}).",
                    onRetryWithCloud = { runCrossSystemSynthesis(cleanQuestion) },
                    onRetryEcoLite = { runCrossSystemSynthesis(cleanQuestion, forceEcoLite = true) },
                    onRunLocalFallback = { runCrossSystemSynthesis(cleanQuestion, forceLocal = true) }
                )
                return@launch
            }

            var finalText = ""
            var usedTier: AiTierUsed = if (preferLite) AiTierUsed.ECO_LITE_CLOUD else AiTierUsed.PRIMARY_CLOUD
            var cascaded = false
            var fromCache = false

            try {
                aiService.streamSynthesis(
                    prompt = prompt,
                    preferEcoLite = preferLite,
                    byokApiKey = byokKey,
                    feature = AiFeature.SYNTHESIS
                ).collect { update ->
                    finalText = update.text
                    usedTier = update.tierUsed
                    cascaded = cascaded || update.cascadedToLite
                    fromCache = update.fromCache
                    _synthesisState.value = AiStreamState.Streaming(update.text, update.tierUsed)
                }
                _synthesisState.value = AiStreamState.Success(finalText, usedTier)
                if (fromCache) {
                    quotaManager.refundLease(lease)
                } else if (cascaded) {
                    quotaManager.recordCascadeForLease(lease)
                }
                repository.saveOracleReading(
                    mode = "SYNTHESIS",
                    question = cleanQuestion,
                    drawnSummary = "${bundle.astrology.sun.sign.displayName} · ${bundle.bazi.dayMaster.name} ${bundle.bazi.dayMaster.element.label} · LP ${bundle.numerology.lifePath}",
                    interpretation = finalText
                )
                eventLogger.logEvent(AppEventType.SYNTHESIS_COMPLETED, detail = usedTier.name)
                scheduleSuggestionEvaluation(AppEventType.SYNTHESIS_COMPLETED)
            } catch (e: CancellationException) {
                quotaManager.refundLease(lease)
                throw e
            } catch (e: RateLimitOrQuotaException) {
                quotaManager.refundLease(lease)
                _synthesisState.value = AiStreamState.Idle
                eventLogger.logEvent(AppEventType.QUOTA_LIMIT_HIT, detail = "synthesis_429")
                refreshTelemetrySnapshot(AppEventType.QUOTA_LIMIT_HIT)
                _quotaRecovery.value = QuotaRecoveryContext(
                    feature = AiFeature.SYNTHESIS,
                    reason = e.message ?: "Cloud AI rate limit reached.",
                    onRetryWithCloud = { runCrossSystemSynthesis(cleanQuestion) },
                    onRetryEcoLite = { runCrossSystemSynthesis(cleanQuestion, forceEcoLite = true) },
                    onRunLocalFallback = { runCrossSystemSynthesis(cleanQuestion, forceLocal = true) }
                )
            } catch (e: Exception) {
                quotaManager.refundLease(lease)
                Log.e(TAG, "Cross-system synthesis failed", e)
                eventLogger.logEvent(AppEventType.AI_ERROR_OCCURRED, detail = "synthesis")
                refreshTelemetrySnapshot(AppEventType.AI_ERROR_OCCURRED)
                _synthesisState.value = AiStreamState.Error(e.localizedMessage ?: "Synthesis failed. Please retry.")
            }
        }
    }

    fun sendAstralChatMessage(
        message: String,
        forceEcoLite: Boolean = false,
        forceLocal: Boolean = false
    ) {
        val clean = message.trim()
        if (clean.isBlank()) return
        val bundle = (chartBundleState.value as? DataUiState.Success)?.data ?: return

        if (forceLocal) {
            _quotaRecovery.value = null
            val existing = _chatMessages.value
            val needsUserMsg = existing.lastOrNull()?.let { !(it.isUser && it.text == clean) } ?: true
            val withUser = if (needsUserMsg) {
                existing + AstralChatMessage(UUID.randomUUID().toString(), true, clean)
            } else existing
            val localReply = LocalReflexEngine.generateChatReply(clean, bundle, _aiLanguage.value)
            _chatMessages.value = (withUser + AstralChatMessage(UUID.randomUUID().toString(), false, localReply, AiTierUsed.LOCAL_REFLEX)).takeLast(12)
            eventLogger.logEvent(AppEventType.CHAT_TURN_COMPLETED, detail = "local_reflex")
            refreshTelemetrySnapshot(AppEventType.CHAT_TURN_COMPLETED)
            return
        }

        if (!quotaManager.canRunCloudCall()) {
            eventLogger.logEvent(AppEventType.QUOTA_LIMIT_HIT, detail = "chat_precheck")
            refreshTelemetrySnapshot(AppEventType.QUOTA_LIMIT_HIT)
            _quotaRecovery.value = QuotaRecoveryContext(
                feature = AiFeature.CHAT,
                reason = "Daily free AI chat credits used up.",
                onRetryWithCloud = { sendAstralChatMessage(clean) },
                onRetryEcoLite = { sendAstralChatMessage(clean, forceEcoLite = true) },
                onRunLocalFallback = { sendAstralChatMessage(clean, forceLocal = true) }
            )
            return
        }

        val priorHistory = _chatMessages.value
        val needsUserAppend = priorHistory.lastOrNull()?.let { !(it.isUser && it.text == clean) } ?: true
        val historyWithUser = if (needsUserAppend) {
            priorHistory + AstralChatMessage(UUID.randomUUID().toString(), true, clean)
        } else priorHistory
        val historyForPrompt = if (needsUserAppend) priorHistory else priorHistory.dropLast(1)
        val assistantMsgId = UUID.randomUUID().toString()
        _chatMessages.value = historyWithUser.takeLast(12)

        chatJob?.cancel()
        chatJob = viewModelScope.launch {
            _quotaRecovery.value = null
            _chatLoading.value = true
            val preferLite = forceEcoLite || quotaManager.shouldPreferEcoLite()
            val byokKey = byokKeyStore.getApiKey()
            val byokUsed = !byokKey.isNullOrBlank()
            val lease = if (!aiService.isUsingFunctionsProxy) {
                quotaManager.tryReserveQuota(AiFeature.CHAT, byokUsed = byokUsed)
            } else null
            if (!aiService.isUsingFunctionsProxy && lease == null) {
                _chatLoading.value = false
                eventLogger.logEvent(AppEventType.QUOTA_LIMIT_HIT, detail = "chat_atomic_limit")
                refreshTelemetrySnapshot(AppEventType.QUOTA_LIMIT_HIT)
                _quotaRecovery.value = QuotaRecoveryContext(
                    feature = AiFeature.CHAT,
                    reason = "Daily free AI chat credits used up.",
                    onRetryWithCloud = { sendAstralChatMessage(clean) },
                    onRetryEcoLite = { sendAstralChatMessage(clean, forceEcoLite = true) },
                    onRunLocalFallback = { sendAstralChatMessage(clean, forceLocal = true) }
                )
                return@launch
            }

            var finalText = ""
            var usedTier: AiTierUsed = if (preferLite) AiTierUsed.ECO_LITE_CLOUD else AiTierUsed.PRIMARY_CLOUD
            var cascaded = false

            try {
                aiService.streamAstralChat(
                    history = historyForPrompt,
                    userMessage = clean,
                    chartContext = "${bundle.toAiContextString()}\nLanguage requirement: ${_aiLanguage.value.promptInstruction}",
                    preferEcoLite = preferLite,
                    byokApiKey = byokKey
                ).collect { update ->
                    finalText = update.text
                    usedTier = update.tierUsed
                    cascaded = cascaded || update.cascadedToLite
                    val assistantMsg = AstralChatMessage(assistantMsgId, false, finalText, usedTier)
                    _chatMessages.value = (historyWithUser + assistantMsg).takeLast(12)
                }
                if (cascaded) {
                    quotaManager.recordCascadeForLease(lease)
                }
                eventLogger.logEvent(AppEventType.CHAT_TURN_COMPLETED, detail = usedTier.name)
                refreshTelemetrySnapshot(AppEventType.CHAT_TURN_COMPLETED)
            } catch (e: CancellationException) {
                quotaManager.refundLease(lease)
                throw e
            } catch (e: RateLimitOrQuotaException) {
                quotaManager.refundLease(lease)
                eventLogger.logEvent(AppEventType.QUOTA_LIMIT_HIT, detail = "chat_429")
                refreshTelemetrySnapshot(AppEventType.QUOTA_LIMIT_HIT)
                _quotaRecovery.value = QuotaRecoveryContext(
                    feature = AiFeature.CHAT,
                    reason = e.message ?: "Cloud AI rate limit reached.",
                    onRetryWithCloud = { sendAstralChatMessage(clean) },
                    onRetryEcoLite = { sendAstralChatMessage(clean, forceEcoLite = true) },
                    onRunLocalFallback = { sendAstralChatMessage(clean, forceLocal = true) }
                )
            } catch (e: Exception) {
                quotaManager.refundLease(lease)
                Log.e(TAG, "Astral chat failed", e)
                eventLogger.logEvent(AppEventType.AI_ERROR_OCCURRED, detail = "chat")
                refreshTelemetrySnapshot(AppEventType.AI_ERROR_OCCURRED)
                val fallback = LocalReflexEngine.generateChatReply(clean, bundle, _aiLanguage.value)
                _chatMessages.value = (historyWithUser + AstralChatMessage(assistantMsgId, false, fallback, AiTierUsed.LOCAL_REFLEX)).takeLast(12)
                _snackbarMessage.value = appContextRef.getString(R.string.snack_chat_offline_reflex)
            } finally {
                if (chatJob === coroutineContext[Job]) {
                    _chatLoading.value = false
                }
            }
        }
    }

    fun clearAstralChat() {
        chatJob?.cancel()
        _chatLoading.value = false
        _chatMessages.value = emptyList()
    }

    fun interpretDream(
        dreamText: String,
        moodTag: String,
        forceEcoLite: Boolean = false,
        forceLocal: Boolean = false
    ) {
        val cleanDream = dreamText.trim()
        if (cleanDream.length < 8) {
            _dreamAiState.value = AiStreamState.Error("Describe or dictate at least a short sentence from your dream.")
            return
        }
        val bundle = (chartBundleState.value as? DataUiState.Success)?.data ?: return

        if (forceLocal) {
            _quotaRecovery.value = null
            val localText = LocalReflexEngine.generateDream(cleanDream, moodTag, bundle, _aiLanguage.value)
            _dreamAiState.value = AiStreamState.Success(localText, AiTierUsed.LOCAL_REFLEX)
            eventLogger.logEvent(AppEventType.DREAM_COMPLETED, detail = "local_reflex")
            scheduleSuggestionEvaluation(AppEventType.DREAM_COMPLETED)
            viewModelScope.launch {
                repository.saveOracleReading(
                    mode = "DREAM",
                    question = cleanDream.take(380),
                    drawnSummary = "Dream · $moodTag Mood (Local Reflex)",
                    interpretation = localText
                )
            }
            return
        }

        if (!quotaManager.canRunCloudCall()) {
            eventLogger.logEvent(AppEventType.QUOTA_LIMIT_HIT, detail = "dream_precheck")
            refreshTelemetrySnapshot(AppEventType.QUOTA_LIMIT_HIT)
            _quotaRecovery.value = QuotaRecoveryContext(
                feature = AiFeature.DREAM,
                reason = "Daily free AI credits reached. Claim +3 Grace Credits or decode your dream locally for 0 credits.",
                onRetryWithCloud = { interpretDream(cleanDream, moodTag) },
                onRetryEcoLite = { interpretDream(cleanDream, moodTag, forceEcoLite = true) },
                onRunLocalFallback = { interpretDream(cleanDream, moodTag, forceLocal = true) }
            )
            return
        }

        dreamJob?.cancel()
        dreamJob = viewModelScope.launch {
            _quotaRecovery.value = null
            _dreamAiState.value = AiStreamState.Loading
            val prompt = """
                Interpret this dream using Jungian depth psychology, Eastern folklore symbolism, and the dreamer's Astrology Moon Sign & BaZi Day Master.
                Keep the tone warm, thoughtful, psychologically grounded, and non-fatalistic.

                Dream Narrative: "$cleanDream"
                Waking Mood: $moodTag

                Dreamer Chart Context:
                ${bundle.toAiContextString()}

                Structure concisely:
                1. Core Symbols & Archetypes (Jungian + Eastern lens)
                2. Subconscious Link to Your Moon Sign & BaZi Balance
                3. One Grounded Waking Reflection Prompt
                Language requirement: ${_aiLanguage.value.promptInstruction}
            """.trimIndent()

            val preferLite = forceEcoLite || quotaManager.shouldPreferEcoLite()
            val byokKey = byokKeyStore.getApiKey()
            val byokUsed = !byokKey.isNullOrBlank()
            val lease = if (!aiService.isUsingFunctionsProxy) {
                quotaManager.tryReserveQuota(AiFeature.DREAM, byokUsed = byokUsed)
            } else null
            if (!aiService.isUsingFunctionsProxy && lease == null) {
                _dreamAiState.value = AiStreamState.Idle
                eventLogger.logEvent(AppEventType.QUOTA_LIMIT_HIT, detail = "dream_atomic_limit")
                refreshTelemetrySnapshot(AppEventType.QUOTA_LIMIT_HIT)
                _quotaRecovery.value = QuotaRecoveryContext(
                    feature = AiFeature.DREAM,
                    reason = "Daily free AI credits reached. Claim +3 Grace Credits or decode your dream locally for 0 credits.",
                    onRetryWithCloud = { interpretDream(cleanDream, moodTag) },
                    onRetryEcoLite = { interpretDream(cleanDream, moodTag, forceEcoLite = true) },
                    onRunLocalFallback = { interpretDream(cleanDream, moodTag, forceLocal = true) }
                )
                return@launch
            }

            var finalText = ""
            var usedTier: AiTierUsed = if (preferLite) AiTierUsed.ECO_LITE_CLOUD else AiTierUsed.PRIMARY_CLOUD
            var cascaded = false
            var fromCache = false

            try {
                aiService.streamSynthesis(
                    prompt = prompt,
                    preferEcoLite = preferLite,
                    byokApiKey = byokKey,
                    feature = AiFeature.DREAM
                ).collect { update ->
                    finalText = update.text
                    usedTier = update.tierUsed
                    cascaded = cascaded || update.cascadedToLite
                    fromCache = update.fromCache
                    _dreamAiState.value = AiStreamState.Streaming(update.text, update.tierUsed)
                }
                _dreamAiState.value = AiStreamState.Success(finalText, usedTier)
                if (fromCache) {
                    quotaManager.refundLease(lease)
                } else if (cascaded) {
                    quotaManager.recordCascadeForLease(lease)
                }
                repository.saveOracleReading(
                    mode = "DREAM",
                    question = cleanDream.take(380),
                    drawnSummary = "Dream · $moodTag Mood · ${bundle.astrology.moon.sign.displayName} Moon",
                    interpretation = finalText
                )
                eventLogger.logEvent(AppEventType.DREAM_COMPLETED, detail = usedTier.name)
                scheduleSuggestionEvaluation(AppEventType.DREAM_COMPLETED)
            } catch (e: CancellationException) {
                quotaManager.refundLease(lease)
                throw e
            } catch (e: RateLimitOrQuotaException) {
                quotaManager.refundLease(lease)
                _dreamAiState.value = AiStreamState.Idle
                eventLogger.logEvent(AppEventType.QUOTA_LIMIT_HIT, detail = "dream_429")
                refreshTelemetrySnapshot(AppEventType.QUOTA_LIMIT_HIT)
                _quotaRecovery.value = QuotaRecoveryContext(
                    feature = AiFeature.DREAM,
                    reason = e.message ?: "Cloud AI rate limit reached.",
                    onRetryWithCloud = { interpretDream(cleanDream, moodTag) },
                    onRetryEcoLite = { interpretDream(cleanDream, moodTag, forceEcoLite = true) },
                    onRunLocalFallback = { interpretDream(cleanDream, moodTag, forceLocal = true) }
                )
            } catch (e: Exception) {
                quotaManager.refundLease(lease)
                Log.e(TAG, "Dream AI failed", e)
                eventLogger.logEvent(AppEventType.AI_ERROR_OCCURRED, detail = "dream")
                refreshTelemetrySnapshot(AppEventType.AI_ERROR_OCCURRED)
                _dreamAiState.value = AiStreamState.Error(e.localizedMessage ?: "Dream interpretation failed.")
            }
        }
    }

    fun analyzeSignature(
        strokes: List<List<TimedStrokePoint>>,
        canvasWidth: Float,
        canvasHeight: Float,
        forceEcoLite: Boolean = false,
        forceLocal: Boolean = false
    ) {
        val telemetry = SignatureCanvasEngine.extractTelemetry(strokes)
        if (telemetry.strokeCount == 0) {
            _signatureAiState.value = SignatureAiState.Error("Draw your signature on the canvas first.")
            return
        }
        val bundle = (chartBundleState.value as? DataUiState.Success)?.data
        val chartContext = bundle?.toAiContextString() ?: "Standard profile"

        if (forceLocal) {
            _quotaRecovery.value = null
            val localResult = LocalReflexEngine.generateSignatureFallback(telemetry, bundle)
            _signatureAiState.value = SignatureAiState.Success(localResult, telemetry)
            eventLogger.logEvent(
                AppEventType.SIGNATURE_ANALYZED,
                detail = "local_reflex",
                scoreOrMetric = localResult.fengShuiScore
            )
            scheduleSuggestionEvaluation(AppEventType.SIGNATURE_ANALYZED)
            viewModelScope.launch {
                repository.saveSignatureReading(
                    fengShuiScore = localResult.fengShuiScore,
                    slantLabel = telemetry.slantLabel,
                    leadershipStyle = localResult.leadershipStyle,
                    summary = localResult.summary,
                    energyLeaks = localResult.energyLeaks,
                    makeoverTitles = localResult.makeovers.map { it.title },
                    strokeCount = telemetry.strokeCount,
                    avgVelocity = telemetry.averageVelocityPxPerSec
                )
            }
            return
        }

        if (!quotaManager.canRunCloudCall()) {
            eventLogger.logEvent(AppEventType.QUOTA_LIMIT_HIT, detail = "signature_precheck")
            refreshTelemetrySnapshot(AppEventType.QUOTA_LIMIT_HIT)
            _quotaRecovery.value = QuotaRecoveryContext(
                feature = AiFeature.VISION,
                reason = "Daily free AI credits reached. Claim +3 Grace Credits or run instant on-device Graphology Reflex (0 credits).",
                onRetryWithCloud = { analyzeSignature(strokes, canvasWidth, canvasHeight) },
                onRetryEcoLite = { analyzeSignature(strokes, canvasWidth, canvasHeight, forceEcoLite = true) },
                onRunLocalFallback = { analyzeSignature(strokes, canvasWidth, canvasHeight, forceLocal = true) }
            )
            return
        }

        signatureJob?.cancel()
        signatureJob = viewModelScope.launch {
            _quotaRecovery.value = null
            _signatureAiState.value = SignatureAiState.Loading
            val preferLite = forceEcoLite || quotaManager.shouldPreferEcoLite()
            val byokKey = byokKeyStore.getApiKey()
            val byokUsed = !byokKey.isNullOrBlank()
            val lease = if (!aiService.isUsingFunctionsProxy) {
                quotaManager.tryReserveQuota(AiFeature.VISION, byokUsed = byokUsed)
            } else null
            if (!aiService.isUsingFunctionsProxy && lease == null) {
                _signatureAiState.value = SignatureAiState.Idle
                eventLogger.logEvent(AppEventType.QUOTA_LIMIT_HIT, detail = "signature_atomic_limit")
                refreshTelemetrySnapshot(AppEventType.QUOTA_LIMIT_HIT)
                _quotaRecovery.value = QuotaRecoveryContext(
                    feature = AiFeature.VISION,
                    reason = "Daily free AI credits reached. Claim +3 Grace Credits or run instant on-device Graphology Reflex (0 credits).",
                    onRetryWithCloud = { analyzeSignature(strokes, canvasWidth, canvasHeight) },
                    onRetryEcoLite = { analyzeSignature(strokes, canvasWidth, canvasHeight, forceEcoLite = true) },
                    onRunLocalFallback = { analyzeSignature(strokes, canvasWidth, canvasHeight, forceLocal = true) }
                )
                return@launch
            }
            var bitmap: android.graphics.Bitmap? = null
            try {
                bitmap = withContext(Dispatchers.Default) {
                    SignatureCanvasEngine.renderToVisionBitmap(strokes, canvasWidth, canvasHeight)
                }
                val result = aiService.analyzeSignature(
                    signatureBitmap = bitmap,
                    telemetrySummary = telemetry.toPromptSummary(),
                    chartContext = "$chartContext\nLanguage requirement: ${_aiLanguage.value.promptInstruction}",
                    preferEcoLite = preferLite,
                    byokApiKey = byokKey
                )
                _signatureAiState.value = SignatureAiState.Success(result, telemetry)
                if (!preferLite && result.tierUsed == AiTierUsed.ECO_LITE_CLOUD) {
                    quotaManager.recordCascadeForLease(lease)
                }
                repository.saveSignatureReading(
                    fengShuiScore = result.fengShuiScore,
                    slantLabel = telemetry.slantLabel,
                    leadershipStyle = result.leadershipStyle,
                    summary = result.summary,
                    energyLeaks = result.energyLeaks,
                    makeoverTitles = result.makeovers.map { it.title },
                    strokeCount = telemetry.strokeCount,
                    avgVelocity = telemetry.averageVelocityPxPerSec
                )
                eventLogger.logEvent(
                    AppEventType.SIGNATURE_ANALYZED,
                    detail = result.tierUsed.name,
                    scoreOrMetric = result.fengShuiScore
                )
                scheduleSuggestionEvaluation(AppEventType.SIGNATURE_ANALYZED)
            } catch (e: CancellationException) {
                quotaManager.refundLease(lease)
                throw e
            } catch (e: RateLimitOrQuotaException) {
                quotaManager.refundLease(lease)
                _signatureAiState.value = SignatureAiState.Idle
                eventLogger.logEvent(AppEventType.QUOTA_LIMIT_HIT, detail = "signature_429")
                refreshTelemetrySnapshot(AppEventType.QUOTA_LIMIT_HIT)
                _quotaRecovery.value = QuotaRecoveryContext(
                    feature = AiFeature.VISION,
                    reason = e.message ?: "Vision AI rate limit reached.",
                    onRetryWithCloud = { analyzeSignature(strokes, canvasWidth, canvasHeight) },
                    onRetryEcoLite = { analyzeSignature(strokes, canvasWidth, canvasHeight, forceEcoLite = true) },
                    onRunLocalFallback = { analyzeSignature(strokes, canvasWidth, canvasHeight, forceLocal = true) }
                )
            } catch (e: Exception) {
                quotaManager.refundLease(lease)
                Log.e(TAG, "Signature AI failed", e)
                eventLogger.logEvent(AppEventType.AI_ERROR_OCCURRED, detail = "signature")
                refreshTelemetrySnapshot(AppEventType.AI_ERROR_OCCURRED)
                _signatureAiState.value = SignatureAiState.Error(
                    e.localizedMessage ?: "Could not analyze signature. Please try again."
                )
            } finally {
                bitmap?.let { if (!it.isRecycled) it.recycle() }
            }
        }
    }

    fun analyzeSignaturePhoto(
        uri: Uri,
        forceEcoLite: Boolean = false,
        forceLocal: Boolean = false
    ) {
        val bundle = (chartBundleState.value as? DataUiState.Success)?.data
        val chartContext = bundle?.toAiContextString() ?: "Standard profile"

        if (!forceLocal && !quotaManager.canRunCloudCall()) {
            eventLogger.logEvent(AppEventType.QUOTA_LIMIT_HIT, detail = "signature_photo_precheck")
            refreshTelemetrySnapshot(AppEventType.QUOTA_LIMIT_HIT)
            _quotaRecovery.value = QuotaRecoveryContext(
                feature = AiFeature.VISION,
                reason = "Daily free AI credits reached. Claim +3 Grace Credits or run instant on-device Graphology Reflex (0 credits).",
                onRetryWithCloud = { analyzeSignaturePhoto(uri) },
                onRetryEcoLite = { analyzeSignaturePhoto(uri, forceEcoLite = true) },
                onRunLocalFallback = { analyzeSignaturePhoto(uri, forceLocal = true) }
            )
            return
        }

        signatureJob?.cancel()
        signatureJob = viewModelScope.launch {
            _quotaRecovery.value = null
            _signatureAiState.value = SignatureAiState.Loading

            val bitmap = withContext(Dispatchers.IO) {
                runCatching { SignatureCanvasEngine.decodeScaledSignatureBitmap(appContextRef, uri) }.getOrNull()
            }
            if (bitmap == null) {
                _signatureAiState.value = SignatureAiState.Error("Could not read the selected photo. Please pick another clear signature image.")
                return@launch
            }
            try {
                val telemetry = SignatureCanvasEngine.buildPhotoTelemetry(bitmap)

                if (forceLocal) {
                    val localResult = LocalReflexEngine.generateSignatureFallback(telemetry, bundle)
                    _signatureAiState.value = SignatureAiState.Success(localResult, telemetry)
                    eventLogger.logEvent(
                        AppEventType.SIGNATURE_ANALYZED,
                        detail = "photo_local_reflex",
                        scoreOrMetric = localResult.fengShuiScore
                    )
                    scheduleSuggestionEvaluation(AppEventType.SIGNATURE_ANALYZED)
                    repository.saveSignatureReading(
                        fengShuiScore = localResult.fengShuiScore,
                        slantLabel = telemetry.slantLabel,
                        leadershipStyle = localResult.leadershipStyle,
                        summary = localResult.summary,
                        energyLeaks = localResult.energyLeaks,
                        makeoverTitles = localResult.makeovers.map { it.title },
                        strokeCount = telemetry.strokeCount,
                        avgVelocity = telemetry.averageVelocityPxPerSec
                    )
                    return@launch
                }

                val preferLite = forceEcoLite || quotaManager.shouldPreferEcoLite()
                val byokKey = byokKeyStore.getApiKey()
                val byokUsed = !byokKey.isNullOrBlank()
                val lease = if (!aiService.isUsingFunctionsProxy) {
                    quotaManager.tryReserveQuota(AiFeature.VISION, byokUsed = byokUsed)
                } else null
                if (!aiService.isUsingFunctionsProxy && lease == null) {
                    _signatureAiState.value = SignatureAiState.Idle
                    eventLogger.logEvent(AppEventType.QUOTA_LIMIT_HIT, detail = "signature_photo_atomic_limit")
                    refreshTelemetrySnapshot(AppEventType.QUOTA_LIMIT_HIT)
                    _quotaRecovery.value = QuotaRecoveryContext(
                        feature = AiFeature.VISION,
                        reason = "Daily free AI credits reached. Claim +3 Grace Credits or run instant on-device Graphology Reflex (0 credits).",
                        onRetryWithCloud = { analyzeSignaturePhoto(uri) },
                        onRetryEcoLite = { analyzeSignaturePhoto(uri, forceEcoLite = true) },
                        onRunLocalFallback = { analyzeSignaturePhoto(uri, forceLocal = true) }
                    )
                    return@launch
                }

                try {
                    val photoPromptSummary = buildString {
                        appendLine("Input source: Photographed handwritten signature on paper (no live stylus velocity available; rely primarily on visual ink strokes, baseline slant, pen pressure shading, letter proportions, spacing, and closing flourish).")
                        append(telemetry.toPromptSummary())
                    }
                    val result = aiService.analyzeSignature(
                        signatureBitmap = bitmap,
                        telemetrySummary = photoPromptSummary,
                        chartContext = "$chartContext\nLanguage requirement: ${_aiLanguage.value.promptInstruction}",
                        preferEcoLite = preferLite,
                        byokApiKey = byokKey
                    )
                    _signatureAiState.value = SignatureAiState.Success(result, telemetry)
                    if (!preferLite && result.tierUsed == AiTierUsed.ECO_LITE_CLOUD) {
                        quotaManager.recordCascadeForLease(lease)
                    }
                    repository.saveSignatureReading(
                        fengShuiScore = result.fengShuiScore,
                        slantLabel = telemetry.slantLabel,
                        leadershipStyle = result.leadershipStyle,
                        summary = result.summary,
                        energyLeaks = result.energyLeaks,
                        makeoverTitles = result.makeovers.map { it.title },
                        strokeCount = telemetry.strokeCount,
                        avgVelocity = telemetry.averageVelocityPxPerSec
                    )
                    eventLogger.logEvent(
                        AppEventType.SIGNATURE_ANALYZED,
                        detail = "photo_${result.tierUsed.name}",
                        scoreOrMetric = result.fengShuiScore
                    )
                    scheduleSuggestionEvaluation(AppEventType.SIGNATURE_ANALYZED)
                } catch (e: CancellationException) {
                    quotaManager.refundLease(lease)
                    throw e
                } catch (e: RateLimitOrQuotaException) {
                    quotaManager.refundLease(lease)
                    _signatureAiState.value = SignatureAiState.Idle
                    eventLogger.logEvent(AppEventType.QUOTA_LIMIT_HIT, detail = "signature_photo_429")
                    refreshTelemetrySnapshot(AppEventType.QUOTA_LIMIT_HIT)
                    _quotaRecovery.value = QuotaRecoveryContext(
                        feature = AiFeature.VISION,
                        reason = e.message ?: "Vision AI rate limit reached.",
                        onRetryWithCloud = { analyzeSignaturePhoto(uri) },
                        onRetryEcoLite = { analyzeSignaturePhoto(uri, forceEcoLite = true) },
                        onRunLocalFallback = { analyzeSignaturePhoto(uri, forceLocal = true) }
                    )
                } catch (e: Exception) {
                    quotaManager.refundLease(lease)
                    Log.e(TAG, "Signature photo AI failed", e)
                    eventLogger.logEvent(AppEventType.AI_ERROR_OCCURRED, detail = "signature_photo")
                    refreshTelemetrySnapshot(AppEventType.AI_ERROR_OCCURRED)
                    _signatureAiState.value = SignatureAiState.Error(
                        e.localizedMessage ?: "Could not analyze signature photo. Please try again."
                    )
                }
            } finally {
                if (!bitmap.isRecycled) {
                    bitmap.recycle()
                }
            }
        }
    }

    fun resetSignatureAnalysis() {
        signatureJob?.cancel()
        _signatureAiState.value = SignatureAiState.Idle
    }

    fun drawTarotSpread() {
        tarotJob?.cancel()
        _drawnTarot.value = OracleCatalog.drawThreeCardSpread()
        _tarotAiState.value = AiStreamState.Idle
    }

    fun interpretTarot(
        dilemma: String,
        forceEcoLite: Boolean = false,
        forceLocal: Boolean = false
    ) {
        val spread = _drawnTarot.value
        if (spread.isEmpty()) {
            _tarotAiState.value = AiStreamState.Error("Draw a 3-card spread first.")
            return
        }
        val bundle = (chartBundleState.value as? DataUiState.Success)?.data
        val cleanQuestion = dilemma.trim().ifBlank { "What should I focus on right now?" }

        if (forceLocal) {
            _quotaRecovery.value = null
            val localText = LocalReflexEngine.generateTarot(spread, cleanQuestion, bundle, _aiLanguage.value)
            _tarotAiState.value = AiStreamState.Success(localText, AiTierUsed.LOCAL_REFLEX)
            val summary = spread.joinToString(" · ") { "${it.card.name}${if (it.reversed) " (R)" else ""}" }
            viewModelScope.launch { repository.saveOracleReading("TAROT", cleanQuestion, summary, localText) }
            eventLogger.logEvent(AppEventType.TAROT_COMPLETED, detail = "local_reflex")
            scheduleSuggestionEvaluation(AppEventType.TAROT_COMPLETED)
            return
        }

        if (!quotaManager.canRunCloudCall()) {
            eventLogger.logEvent(AppEventType.QUOTA_LIMIT_HIT, detail = "tarot_precheck")
            refreshTelemetrySnapshot(AppEventType.QUOTA_LIMIT_HIT)
            _quotaRecovery.value = QuotaRecoveryContext(
                feature = AiFeature.ORACLE,
                reason = "Daily free AI credits reached.",
                onRetryWithCloud = { interpretTarot(cleanQuestion) },
                onRetryEcoLite = { interpretTarot(cleanQuestion, forceEcoLite = true) },
                onRunLocalFallback = { interpretTarot(cleanQuestion, forceLocal = true) }
            )
            return
        }

        tarotJob?.cancel()
        tarotJob = viewModelScope.launch {
            _quotaRecovery.value = null
            _tarotAiState.value = AiStreamState.Loading
            val spreadText = spread.joinToString("\n") { d ->
                val orient = if (d.reversed) "Reversed" else "Upright"
                val kw = if (d.reversed) d.card.reversedKeywords else d.card.uprightKeywords
                "- ${d.position}: ${d.card.roman} ${d.card.name} ($orient) — $kw"
            }
            val prompt = """
                Interpret this 3-card Tarot spread STRICTLY through the lens of the user's real-life dilemma and their active Astrology/BaZi/Numerology chart.
                Avoid generic card dictionary recitations—speak directly to their decision.

                User Dilemma: "$cleanQuestion"
                Drawn Spread:
                $spreadText

                User Chart Context:
                ${bundle?.toAiContextString() ?: "Not provided"}

                Provide:
                1. Direct Answer & Core Tension
                2. Card-by-Card Lens on Your Dilemma
                3. Next Practical Step (within 48 hours)
                Language requirement: ${_aiLanguage.value.promptInstruction}
            """.trimIndent()

            val preferLite = forceEcoLite || quotaManager.shouldPreferEcoLite()
            val byokKey = byokKeyStore.getApiKey()
            val byokUsed = !byokKey.isNullOrBlank()
            val lease = if (!aiService.isUsingFunctionsProxy) {
                quotaManager.tryReserveQuota(AiFeature.ORACLE, byokUsed = byokUsed)
            } else null
            if (!aiService.isUsingFunctionsProxy && lease == null) {
                _tarotAiState.value = AiStreamState.Idle
                eventLogger.logEvent(AppEventType.QUOTA_LIMIT_HIT, detail = "tarot_atomic_limit")
                refreshTelemetrySnapshot(AppEventType.QUOTA_LIMIT_HIT)
                _quotaRecovery.value = QuotaRecoveryContext(
                    feature = AiFeature.ORACLE,
                    reason = "Daily free AI credits reached.",
                    onRetryWithCloud = { interpretTarot(cleanQuestion) },
                    onRetryEcoLite = { interpretTarot(cleanQuestion, forceEcoLite = true) },
                    onRunLocalFallback = { interpretTarot(cleanQuestion, forceLocal = true) }
                )
                return@launch
            }

            var finalText = ""
            var usedTier: AiTierUsed = if (preferLite) AiTierUsed.ECO_LITE_CLOUD else AiTierUsed.PRIMARY_CLOUD
            var cascaded = false
            var fromCache = false

            try {
                aiService.streamSynthesis(
                    prompt = prompt,
                    preferEcoLite = preferLite,
                    byokApiKey = byokKey,
                    feature = AiFeature.ORACLE
                ).collect { update ->
                    finalText = update.text
                    usedTier = update.tierUsed
                    cascaded = cascaded || update.cascadedToLite
                    fromCache = update.fromCache
                    _tarotAiState.value = AiStreamState.Streaming(update.text, update.tierUsed)
                }
                _tarotAiState.value = AiStreamState.Success(finalText, usedTier)
                if (fromCache) {
                    quotaManager.refundLease(lease)
                } else if (cascaded) {
                    quotaManager.recordCascadeForLease(lease)
                }
                val summary = spread.joinToString(" · ") { "${it.card.name}${if (it.reversed) " (R)" else ""}" }
                repository.saveOracleReading("TAROT", cleanQuestion, summary, finalText)
                eventLogger.logEvent(AppEventType.TAROT_COMPLETED, detail = usedTier.name)
                scheduleSuggestionEvaluation(AppEventType.TAROT_COMPLETED)
            } catch (e: CancellationException) {
                quotaManager.refundLease(lease)
                throw e
            } catch (e: RateLimitOrQuotaException) {
                quotaManager.refundLease(lease)
                _tarotAiState.value = AiStreamState.Idle
                eventLogger.logEvent(AppEventType.QUOTA_LIMIT_HIT, detail = "tarot_429")
                refreshTelemetrySnapshot(AppEventType.QUOTA_LIMIT_HIT)
                _quotaRecovery.value = QuotaRecoveryContext(
                    feature = AiFeature.ORACLE,
                    reason = e.message ?: "Cloud AI rate limit reached.",
                    onRetryWithCloud = { interpretTarot(cleanQuestion) },
                    onRetryEcoLite = { interpretTarot(cleanQuestion, forceEcoLite = true) },
                    onRunLocalFallback = { interpretTarot(cleanQuestion, forceLocal = true) }
                )
            } catch (e: Exception) {
                quotaManager.refundLease(lease)
                Log.e(TAG, "Tarot AI failed", e)
                eventLogger.logEvent(AppEventType.AI_ERROR_OCCURRED, detail = "tarot")
                refreshTelemetrySnapshot(AppEventType.AI_ERROR_OCCURRED)
                _tarotAiState.value = AiStreamState.Error(e.localizedMessage ?: "Tarot reading failed.")
            }
        }
    }

    fun castIChingCoinLine() {
        iChingJob?.cancel()
        val current = _iChingLines.value
        if (current.size >= 6) {
            _iChingLines.value = listOf(OracleCatalog.tossThreeCoins())
            _iChingResult.value = null
            _iChingAiState.value = AiStreamState.Idle
            return
        }
        val updated = current + OracleCatalog.tossThreeCoins()
        _iChingLines.value = updated
        if (updated.size == 6) {
            _iChingResult.value = OracleCatalog.buildCastResult(updated)
            _iChingAiState.value = AiStreamState.Idle
        }
    }

    fun castFullIChingHexagram() {
        iChingJob?.cancel()
        val lines = List(6) { OracleCatalog.tossThreeCoins() }
        _iChingLines.value = lines
        _iChingResult.value = OracleCatalog.buildCastResult(lines)
        _iChingAiState.value = AiStreamState.Idle
    }

    fun resetIChing() {
        iChingJob?.cancel()
        _iChingLines.value = emptyList()
        _iChingResult.value = null
        _iChingAiState.value = AiStreamState.Idle
    }

    fun interpretIChing(
        dilemma: String,
        forceEcoLite: Boolean = false,
        forceLocal: Boolean = false
    ) {
        val cast = _iChingResult.value ?: run {
            _iChingAiState.value = AiStreamState.Error("Cast all 6 lines first (shake phone or tap Cast Coins).")
            return
        }
        val bundle = (chartBundleState.value as? DataUiState.Success)?.data
        val cleanQuestion = dilemma.trim().ifBlank { "What is the wisest course of action in my current phase?" }

        if (forceLocal) {
            _quotaRecovery.value = null
            val localText = LocalReflexEngine.generateIChing(cast, cleanQuestion, bundle, _aiLanguage.value)
            _iChingAiState.value = AiStreamState.Success(localText, AiTierUsed.LOCAL_REFLEX)
            val summary = "#${cast.primaryHexagram.number} ${cast.primaryHexagram.name}" +
                (cast.relatingHexagram?.let { " → #${it.number} ${it.name}" } ?: "")
            viewModelScope.launch { repository.saveOracleReading("ICHING", cleanQuestion, summary, localText) }
            eventLogger.logEvent(AppEventType.ICHING_COMPLETED, detail = "local_reflex")
            scheduleSuggestionEvaluation(AppEventType.ICHING_COMPLETED)
            return
        }

        if (!quotaManager.canRunCloudCall()) {
            eventLogger.logEvent(AppEventType.QUOTA_LIMIT_HIT, detail = "iching_precheck")
            refreshTelemetrySnapshot(AppEventType.QUOTA_LIMIT_HIT)
            _quotaRecovery.value = QuotaRecoveryContext(
                feature = AiFeature.ORACLE,
                reason = "Daily free AI credits reached.",
                onRetryWithCloud = { interpretIChing(cleanQuestion) },
                onRetryEcoLite = { interpretIChing(cleanQuestion, forceEcoLite = true) },
                onRunLocalFallback = { interpretIChing(cleanQuestion, forceLocal = true) }
            )
            return
        }

        iChingJob?.cancel()
        iChingJob = viewModelScope.launch {
            _quotaRecovery.value = null
            _iChingAiState.value = AiStreamState.Loading
            val relatingLine = cast.relatingHexagram?.let {
                "Relating (Future) Hexagram: #${it.number} ${it.name} (${it.viName}) — ${it.essence}"
            } ?: "No changing lines (Stable Hexagram)"
            val prompt = """
                Interpret this authentic I Ching (Kinh Dịch) casting strictly for the user's real-life dilemma, weaving in their BaZi Day Master and Western Astrology context.

                User Dilemma: "$cleanQuestion"
                Primary Hexagram: #${cast.primaryHexagram.number} ${cast.primaryHexagram.unicode} ${cast.primaryHexagram.name} (${cast.primaryHexagram.viName}) — ${cast.primaryHexagram.essence}
                Changing Lines: ${if (cast.changingLineIndices.isEmpty()) "None" else cast.changingLineIndices.joinToString(", ")}
                $relatingLine

                User Chart Context:
                ${bundle?.toAiContextString() ?: "Not provided"}

                Provide clear, calm strategic counsel:
                1. The Energy of the Moment (Primary Hexagram)
                2. The Pivot Point (Changing Lines & Trajectory)
                3. Grounded Decision Strategy
                Language requirement: ${_aiLanguage.value.promptInstruction}
            """.trimIndent()

            val preferLite = forceEcoLite || quotaManager.shouldPreferEcoLite()
            val byokKey = byokKeyStore.getApiKey()
            val byokUsed = !byokKey.isNullOrBlank()
            val lease = if (!aiService.isUsingFunctionsProxy) {
                quotaManager.tryReserveQuota(AiFeature.ORACLE, byokUsed = byokUsed)
            } else null
            if (!aiService.isUsingFunctionsProxy && lease == null) {
                _iChingAiState.value = AiStreamState.Idle
                eventLogger.logEvent(AppEventType.QUOTA_LIMIT_HIT, detail = "iching_atomic_limit")
                refreshTelemetrySnapshot(AppEventType.QUOTA_LIMIT_HIT)
                _quotaRecovery.value = QuotaRecoveryContext(
                    feature = AiFeature.ORACLE,
                    reason = "Daily free AI credits reached.",
                    onRetryWithCloud = { interpretIChing(cleanQuestion) },
                    onRetryEcoLite = { interpretIChing(cleanQuestion, forceEcoLite = true) },
                    onRunLocalFallback = { interpretIChing(cleanQuestion, forceLocal = true) }
                )
                return@launch
            }

            var finalText = ""
            var usedTier: AiTierUsed = if (preferLite) AiTierUsed.ECO_LITE_CLOUD else AiTierUsed.PRIMARY_CLOUD
            var cascaded = false
            var fromCache = false

            try {
                aiService.streamSynthesis(
                    prompt = prompt,
                    preferEcoLite = preferLite,
                    byokApiKey = byokKey,
                    feature = AiFeature.ORACLE
                ).collect { update ->
                    finalText = update.text
                    usedTier = update.tierUsed
                    cascaded = cascaded || update.cascadedToLite
                    fromCache = update.fromCache
                    _iChingAiState.value = AiStreamState.Streaming(update.text, update.tierUsed)
                }
                _iChingAiState.value = AiStreamState.Success(finalText, usedTier)
                if (fromCache) {
                    quotaManager.refundLease(lease)
                } else if (cascaded) {
                    quotaManager.recordCascadeForLease(lease)
                }
                val summary = "#${cast.primaryHexagram.number} ${cast.primaryHexagram.name}" +
                    (cast.relatingHexagram?.let { " → #${it.number} ${it.name}" } ?: "")
                repository.saveOracleReading("ICHING", cleanQuestion, summary, finalText)
                eventLogger.logEvent(AppEventType.ICHING_COMPLETED, detail = usedTier.name)
                scheduleSuggestionEvaluation(AppEventType.ICHING_COMPLETED)
            } catch (e: CancellationException) {
                quotaManager.refundLease(lease)
                throw e
            } catch (e: RateLimitOrQuotaException) {
                quotaManager.refundLease(lease)
                _iChingAiState.value = AiStreamState.Idle
                eventLogger.logEvent(AppEventType.QUOTA_LIMIT_HIT, detail = "iching_429")
                refreshTelemetrySnapshot(AppEventType.QUOTA_LIMIT_HIT)
                _quotaRecovery.value = QuotaRecoveryContext(
                    feature = AiFeature.ORACLE,
                    reason = e.message ?: "Cloud AI rate limit reached.",
                    onRetryWithCloud = { interpretIChing(cleanQuestion) },
                    onRetryEcoLite = { interpretIChing(cleanQuestion, forceEcoLite = true) },
                    onRunLocalFallback = { interpretIChing(cleanQuestion, forceLocal = true) }
                )
            } catch (e: Exception) {
                quotaManager.refundLease(lease)
                Log.e(TAG, "I Ching AI failed", e)
                eventLogger.logEvent(AppEventType.AI_ERROR_OCCURRED, detail = "iching")
                refreshTelemetrySnapshot(AppEventType.AI_ERROR_OCCURRED)
                _iChingAiState.value = AiStreamState.Error(e.localizedMessage ?: "I Ching reading failed.")
            }
        }
    }

    fun evaluateBond(
        partnerName: String,
        partnerYear: Int,
        partnerMonth: Int,
        partnerDay: Int,
        bondType: BondType,
        requestAiSynthesis: Boolean,
        forceEcoLite: Boolean = false,
        forceLocal: Boolean = false
    ) {
        val bundle = (chartBundleState.value as? DataUiState.Success)?.data ?: return
        val result = CompatibilityEngine.evaluate(
            userName = bundle.profile.displayName,
            userYear = bundle.profile.birthYear,
            userMonth = bundle.profile.birthMonth,
            userDay = bundle.profile.birthDay,
            partnerName = partnerName,
            partnerYear = partnerYear,
            partnerMonth = partnerMonth,
            partnerDay = partnerDay,
            bondType = bondType
        )
        _activeBond.value = result
        _bondAiState.value = AiStreamState.Idle

        if (!requestAiSynthesis) {
            viewModelScope.launch {
                repository.saveCompatibility(
                    partnerName = result.partnerName,
                    bondType = bondType.name,
                    partnerBirthYear = partnerYear,
                    partnerBirthMonth = partnerMonth,
                    partnerBirthDay = partnerDay,
                    overallScore = result.overallScore,
                    astrologyScore = result.astrologyScore,
                    baziScore = result.baziScore,
                    numerologyScore = result.numerologyScore,
                    resonanceTitle = result.resonanceTitle,
                    aiInsight = ""
                )
            }
            return
        }

        if (forceLocal) {
            _quotaRecovery.value = null
            val localInsight = LocalReflexEngine.generateCompatibility(result, bundle, _aiLanguage.value)
            _bondAiState.value = AiStreamState.Success(localInsight, AiTierUsed.LOCAL_REFLEX)
            eventLogger.logEvent(
                AppEventType.COMPATIBILITY_EVALUATED,
                detail = bondType.name,
                scoreOrMetric = result.overallScore
            )
            scheduleSuggestionEvaluation(AppEventType.COMPATIBILITY_EVALUATED)
            viewModelScope.launch {
                repository.saveCompatibility(
                    partnerName = result.partnerName,
                    bondType = bondType.name,
                    partnerBirthYear = partnerYear,
                    partnerBirthMonth = partnerMonth,
                    partnerBirthDay = partnerDay,
                    overallScore = result.overallScore,
                    astrologyScore = result.astrologyScore,
                    baziScore = result.baziScore,
                    numerologyScore = result.numerologyScore,
                    resonanceTitle = result.resonanceTitle,
                    aiInsight = localInsight
                )
            }
            return
        }

        if (!quotaManager.canRunCloudCall()) {
            eventLogger.logEvent(AppEventType.QUOTA_LIMIT_HIT, detail = "bond_precheck")
            refreshTelemetrySnapshot(AppEventType.QUOTA_LIMIT_HIT)
            _quotaRecovery.value = QuotaRecoveryContext(
                feature = AiFeature.ORACLE,
                reason = "Your deterministic scores are ready above! Claim +3 Grace Credits or generate a Local Playbook (0 credits).",
                onRetryWithCloud = { evaluateBond(partnerName, partnerYear, partnerMonth, partnerDay, bondType, true) },
                onRetryEcoLite = { evaluateBond(partnerName, partnerYear, partnerMonth, partnerDay, bondType, true, forceEcoLite = true) },
                onRunLocalFallback = { evaluateBond(partnerName, partnerYear, partnerMonth, partnerDay, bondType, true, forceLocal = true) }
            )
            return
        }

        bondJob?.cancel()
        bondJob = viewModelScope.launch {
            _quotaRecovery.value = null
            _bondAiState.value = AiStreamState.Loading
            val prompt = """
                Provide a multi-layer ${bondType.label} compatibility briefing between ${bundle.profile.displayName} and ${result.partnerName}.
                Deterministic Scores:
                - Overall Multi-Layer Score: ${result.overallScore}% (${result.resonanceTitle})
                - Western Astrology Synastry: ${result.astrologyScore}% (${bundle.astrology.sun.sign.displayName} × ${result.partnerSunSign})
                - Eastern BaZi & Zodiac: ${result.baziScore}% (${bundle.bazi.yearPillar.title} × ${result.partnerBaZiAnimal})
                - Numerology Synergy: ${result.numerologyScore}% (Life Path ${bundle.numerology.lifePath} × Life Path ${result.partnerLifePath})

                Give concise, practical, empowering insights:
                1. Core Superpower Together
                2. Potential Blind Spot / Friction
                3. Communication & Collaboration Playbook (2 habits)
                Language requirement: ${_aiLanguage.value.promptInstruction}
            """.trimIndent()

            val preferLite = forceEcoLite || quotaManager.shouldPreferEcoLite()
            val byokKey = byokKeyStore.getApiKey()
            val byokUsed = !byokKey.isNullOrBlank()
            val lease = if (!aiService.isUsingFunctionsProxy) {
                quotaManager.tryReserveQuota(AiFeature.ORACLE, byokUsed = byokUsed)
            } else null
            if (!aiService.isUsingFunctionsProxy && lease == null) {
                _bondAiState.value = AiStreamState.Idle
                eventLogger.logEvent(AppEventType.QUOTA_LIMIT_HIT, detail = "bond_atomic_limit")
                refreshTelemetrySnapshot(AppEventType.QUOTA_LIMIT_HIT)
                _quotaRecovery.value = QuotaRecoveryContext(
                    feature = AiFeature.ORACLE,
                    reason = "Your deterministic scores are ready above! Claim +3 Grace Credits or generate a Local Playbook (0 credits).",
                    onRetryWithCloud = { evaluateBond(partnerName, partnerYear, partnerMonth, partnerDay, bondType, true) },
                    onRetryEcoLite = { evaluateBond(partnerName, partnerYear, partnerMonth, partnerDay, bondType, true, forceEcoLite = true) },
                    onRunLocalFallback = { evaluateBond(partnerName, partnerYear, partnerMonth, partnerDay, bondType, true, forceLocal = true) }
                )
                return@launch
            }

            var finalText = ""
            var usedTier: AiTierUsed = if (preferLite) AiTierUsed.ECO_LITE_CLOUD else AiTierUsed.PRIMARY_CLOUD
            var cascaded = false
            var fromCache = false

            try {
                aiService.streamSynthesis(
                    prompt = prompt,
                    preferEcoLite = preferLite,
                    byokApiKey = byokKey,
                    feature = AiFeature.ORACLE
                ).collect { update ->
                    finalText = update.text
                    usedTier = update.tierUsed
                    cascaded = cascaded || update.cascadedToLite
                    fromCache = update.fromCache
                    _bondAiState.value = AiStreamState.Streaming(update.text, update.tierUsed)
                }
                _bondAiState.value = AiStreamState.Success(finalText, usedTier)
                if (fromCache) {
                    quotaManager.refundLease(lease)
                } else if (cascaded) {
                    quotaManager.recordCascadeForLease(lease)
                }
                repository.saveCompatibility(
                    partnerName = result.partnerName,
                    bondType = bondType.name,
                    partnerBirthYear = partnerYear,
                    partnerBirthMonth = partnerMonth,
                    partnerBirthDay = partnerDay,
                    overallScore = result.overallScore,
                    astrologyScore = result.astrologyScore,
                    baziScore = result.baziScore,
                    numerologyScore = result.numerologyScore,
                    resonanceTitle = result.resonanceTitle,
                    aiInsight = finalText
                )
                eventLogger.logEvent(
                    AppEventType.COMPATIBILITY_EVALUATED,
                    detail = bondType.name,
                    scoreOrMetric = result.overallScore
                )
                scheduleSuggestionEvaluation(AppEventType.COMPATIBILITY_EVALUATED)
            } catch (e: CancellationException) {
                quotaManager.refundLease(lease)
                throw e
            } catch (e: RateLimitOrQuotaException) {
                quotaManager.refundLease(lease)
                _bondAiState.value = AiStreamState.Idle
                eventLogger.logEvent(AppEventType.QUOTA_LIMIT_HIT, detail = "bond_429")
                refreshTelemetrySnapshot(AppEventType.QUOTA_LIMIT_HIT)
                _quotaRecovery.value = QuotaRecoveryContext(
                    feature = AiFeature.ORACLE,
                    reason = e.message ?: "Cloud AI rate limit reached.",
                    onRetryWithCloud = { evaluateBond(partnerName, partnerYear, partnerMonth, partnerDay, bondType, true) },
                    onRetryEcoLite = { evaluateBond(partnerName, partnerYear, partnerMonth, partnerDay, bondType, true, forceEcoLite = true) },
                    onRunLocalFallback = { evaluateBond(partnerName, partnerYear, partnerMonth, partnerDay, bondType, true, forceLocal = true) }
                )
            } catch (e: Exception) {
                quotaManager.refundLease(lease)
                Log.e(TAG, "Bond AI synthesis failed", e)
                eventLogger.logEvent(AppEventType.AI_ERROR_OCCURRED, detail = "bond")
                refreshTelemetrySnapshot(AppEventType.AI_ERROR_OCCURRED)
                _bondAiState.value = AiStreamState.Error(e.localizedMessage ?: "Compatibility synthesis failed.")
            }
        }
    }

    fun loadSavedBond(record: CompatibilityRecord) {
        bondJob?.cancel()
        val bundle = (chartBundleState.value as? DataUiState.Success)?.data ?: return
        val bondType = BondType.entries.firstOrNull { it.name == record.bondType } ?: BondType.ROMANTIC
        val evaluated = CompatibilityEngine.evaluate(
            userName = bundle.profile.displayName,
            userYear = bundle.profile.birthYear,
            userMonth = bundle.profile.birthMonth,
            userDay = bundle.profile.birthDay,
            partnerName = record.partnerName,
            partnerYear = record.partnerBirthYear,
            partnerMonth = record.partnerBirthMonth,
            partnerDay = record.partnerBirthDay,
            bondType = bondType
        )
        _activeBond.value = evaluated
        _bondAiState.value = if (record.aiInsight.isNotBlank()) {
            AiStreamState.Success(record.aiInsight)
        } else {
            AiStreamState.Idle
        }
    }

    fun deleteCompatibility(bondId: String) {
        viewModelScope.launch {
            val res = repository.deleteCompatibility(bondId)
            _snackbarMessage.value = appContextRef.getString(
                if (res.isSuccess) R.string.snack_bond_removed else R.string.snack_bond_remove_error
            )
        }
    }

    fun toggleOracleFavorite(readingId: String, favorite: Boolean) {
        viewModelScope.launch {
            val res = repository.setOracleFavorite(readingId, favorite)
            if (res.isFailure) _snackbarMessage.value = appContextRef.getString(R.string.snack_favorite_error)
        }
    }

    fun deleteOracleReading(readingId: String) {
        viewModelScope.launch {
            val res = repository.deleteOracleReading(readingId)
            if (res.isFailure) _snackbarMessage.value = appContextRef.getString(R.string.snack_oracle_delete_error)
        }
    }

    fun deleteSignatureReading(readingId: String) {
        viewModelScope.launch {
            val res = repository.deleteSignatureReading(readingId)
            _snackbarMessage.value = appContextRef.getString(
                if (res.isSuccess) R.string.snack_signature_removed else R.string.snack_signature_remove_error
            )
        }
    }

    fun submitAiFlag(featureSource: String, reason: String, excerpt: String) {
        eventLogger.logEvent(AppEventType.AI_CONTENT_FLAGGED, detail = featureSource)
        refreshTelemetrySnapshot(AppEventType.AI_CONTENT_FLAGGED)
        viewModelScope.launch {
            val res = repository.flagAiContent(featureSource, reason, excerpt)
            _snackbarMessage.value = appContextRef.getString(
                if (res.isSuccess) R.string.snack_ai_flag_sent else R.string.snack_ai_flag_error
            )
        }
    }

    fun generateVisualTalisman(intention: String, style: String) {
        val bundle = (chartBundleState.value as? DataUiState.Success)?.data ?: return
        val apiKey = byokKeyStore.getApiKey()
        if (apiKey.isNullOrBlank()) {
            _talismanState.value = TalismanGenState.Error(
                "Add your personal Gemini API key in AI Plan & BYOK Settings to unlock custom artwork."
            )
            return
        }

        val prompt = buildString {
            append("Create a refined, museum-grade mystical square talisman artwork in $style aesthetic ")
            append("representing '$intention'. ")
            append("Infuse subtle symbolic motifs for ${bundle.astrology.sun.sign.displayName} zodiac energy, ")
            append("${bundle.bazi.balancingElement.label} element (${bundle.bazi.balancingElement.luckyColor} accents), ")
            append("and sacred geometric balance inspired by Life Path ${bundle.numerology.lifePath}. ")
            append("Deep midnight obsidian backdrop, luminous metallic gold filigree, symmetrical composition, ")
            append("zero text, zero letters, zero watermarks.")
        }

        talismanJob?.cancel()
        talismanJob = viewModelScope.launch {
            _talismanState.value = TalismanGenState.Loading
            try {
                val bitmap = aiService.generateTalismanImageByok(apiKey = apiKey, prompt = prompt)
                val caption = "Infused with ${bundle.astrology.sun.sign.displayName} Sun · ${bundle.bazi.balancingElement.label} (${bundle.bazi.balancingElement.viLabel}) · Life Path ${bundle.numerology.lifePath}"
                _talismanState.value = TalismanGenState.Success(
                    bitmap = bitmap,
                    intention = intention,
                    style = style,
                    caption = caption
                )
                eventLogger.logEvent(AppEventType.TALISMAN_GENERATED, detail = "talisman_byok")
                scheduleSuggestionEvaluation(AppEventType.TALISMAN_GENERATED)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "BYOK Visual Talisman generation failed", e)
                eventLogger.logEvent(AppEventType.AI_ERROR_OCCURRED, detail = "talisman_byok")
                refreshTelemetrySnapshot(AppEventType.AI_ERROR_OCCURRED)
                _talismanState.value = TalismanGenState.Error(
                    e.localizedMessage ?: "Visual Talisman generation failed. Check your BYOK key and network."
                )
            }
        }
    }

    private fun buildBundle(profile: UserProfile): HolisticChartBundle {
        DailyEnergyWidgetStore.saveProfileAndNotifyWidget(appContextRef, profile)
        val astro = AstrologyEngine.calculateChart(
            profile.birthYear, profile.birthMonth, profile.birthDay, profile.birthHour
        )
        val bazi = BaZiEngine.calculateChart(
            profile.birthYear, profile.birthMonth, profile.birthDay, profile.birthHour
        )
        val num = NumerologyEngine.calculateProfile(
            profile.displayName, profile.birthYear, profile.birthMonth, profile.birthDay
        )
        val daily = NumerologyEngine.calculateDailyEnergy(
            profile.birthYear, profile.birthMonth, profile.birthDay, astro, bazi, num
        )
        return HolisticChartBundle(profile, astro, bazi, num, daily)
    }

    override fun onCleared() {
        voiceNarrator.shutdown()
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
}
