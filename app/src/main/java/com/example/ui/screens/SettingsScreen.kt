package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.StarRate
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.ai.QuotaSnapshot
import com.example.data.export.BackupImportBundle
import com.example.data.export.UserDataImporter
import com.example.data.locale.AppLocaleManager
import com.example.data.model.UserProfile
import com.example.data.security.AppLockManager
import com.example.domain.reminder.DailyBriefingReminderManager
import com.example.ui.components.CelestialCard
import com.example.ui.components.DeleteAccountConfirmDialog
import com.example.ui.components.LanguagePickerDialog
import com.example.ui.components.ObsidianAccentPickerCard
import com.example.ui.components.PrivacyPolicyDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import com.example.ui.components.QuotaStatusPill
import com.example.ui.components.SettingsSupportDevelopmentCard
import com.example.ui.theme.AstralAccentPalette
import com.example.ui.theme.BorderGoldSubtle
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepBronze
import com.example.ui.theme.IvoryInk
import com.example.ui.theme.JadeEmerald
import com.example.ui.theme.LuminousAmber
import com.example.ui.theme.MutedStarlight
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.RoseQuartz
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    profile: UserProfile,
    userEmail: String?,
    quota: QuotaSnapshot,
    isActiveSupporter: Boolean,
    supporterChannel: String,
    isDeletingAccount: Boolean,
    onBack: () -> Unit,
    onLocaleSelected: (String) -> Unit,
    selectedAccent: AstralAccentPalette = AstralAccentPalette.GOLD,
    onSelectAccent: (AstralAccentPalette) -> Unit = {},
    onOpenAiPlan: () -> Unit,
    onEditProfile: () -> Unit,
    onPinDailyWidget: () -> Unit,
    onCheckUpdate: () -> Unit,
    onShareApp: () -> Unit,
    onRateApp: () -> Unit,
    onOpenEngagementInspector: () -> Unit,
    onOpenDonationDialog: () -> Unit,
    onStatusMessage: (String) -> Unit,
    onExportData: () -> Unit,
    onRestoreBackup: (BackupImportBundle) -> Unit = {},
    onDeleteAccount: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    var selectedLocaleTag by remember {
        mutableStateOf(AppLocaleManager.getSelectedLocaleTag(context))
    }
    var reminderConfig by remember {
        mutableStateOf(DailyBriefingReminderManager.getConfig(context))
    }
    var appLockEnabled by remember {
        mutableStateOf(AppLockManager.isLockEnabled(context))
    }
    val deviceSecure = remember(context) { AppLockManager.isDeviceSecure(context) }
    var showLanguagePicker by rememberSaveable { mutableStateOf(false) }
    var showPrivacyPolicy by rememberSaveable { mutableStateOf(false) }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    var wasDeletingAccount by remember { mutableStateOf(false) }
    var pendingRestoreBundle by remember { mutableStateOf<BackupImportBundle?>(null) }

    LaunchedEffect(isDeletingAccount) {
        if (wasDeletingAccount && !isDeletingAccount) {
            showDeleteConfirm = false
        }
        wasDeletingAccount = isDeletingAccount
    }

    val importDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val maxBytes = 4_000_000
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val out = ByteArrayOutputStream()
                        val buf = ByteArray(8192)
                        var total = 0
                        while (true) {
                            val read = stream.read(buf)
                            if (read == -1) break
                            total += read
                            if (total > maxBytes) return@use null
                            out.write(buf, 0, read)
                        }
                        out.toString(Charsets.UTF_8.name())
                    }
                }.getOrNull()
            }
            if (raw.isNullOrBlank()) {
                onStatusMessage(resources.getString(R.string.settings_import_error))
                return@launch
            }
            val parsed = withContext(Dispatchers.Default) {
                UserDataImporter.parseBackupJson(raw)
            }
            parsed
                .onSuccess { bundle -> pendingRestoreBundle = bundle }
                .onFailure { onStatusMessage(resources.getString(R.string.settings_import_error)) }
        }
    }

    val activeLanguageLabel = remember(selectedLocaleTag) {
        AppLocaleManager.findOptionByTag(selectedLocaleTag)?.nativeName
    } ?: stringResource(R.string.settings_language_system)

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            reminderConfig = DailyBriefingReminderManager.enableReminder(
                context = context,
                hour = reminderConfig.hour,
                minute = reminderConfig.minute
            )
            onStatusMessage(
                resources.getString(R.string.reminder_enabled_toast, reminderConfig.formattedTime())
            )
        } else {
            reminderConfig = DailyBriefingReminderManager.disableReminder(context)
            onStatusMessage(resources.getString(R.string.reminder_permission_denied))
        }
    }

    val confirmLockEnableLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            AppLockManager.setLockEnabled(context, true)
            appLockEnabled = true
            onStatusMessage(resources.getString(R.string.app_lock_enabled_toast))
        } else {
            AppLockManager.setLockEnabled(context, false)
            appLockEnabled = false
        }
    }

    val confirmLockDisableLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            AppLockManager.setLockEnabled(context, false)
            appLockEnabled = false
            onStatusMessage(resources.getString(R.string.app_lock_disabled_toast))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ),
            windowInsets = WindowInsets(0, 0, 0, 0)
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Account & Birth Blueprint
            item {
                CelestialCard(modifier = Modifier.widthIn(max = 620.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                        Text(
                            text = stringResource(R.string.settings_account_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = LuminousAmber
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = profile.displayName.ifBlank { userEmail.orEmpty() },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = IvoryInk
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.settings_signed_in, userEmail ?: profile.displayName),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedStarlight
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = String.format(
                            Locale.US,
                            "%04d-%02d-%02d · %02d:00",
                            profile.birthYear,
                            profile.birthMonth,
                            profile.birthDay,
                            profile.birthHour
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = ChampagneGold
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onEditProfile,
                            border = BorderStroke(1.dp, BorderGoldSubtle),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("account_edit_profile_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.settings_edit_chart))
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            border = BorderStroke(1.dp, BorderGoldSubtle),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sign_out_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                tint = IvoryInk,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.sign_out), color = IvoryInk)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExportData,
                            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_export_data_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = ChampagneGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.settings_export_data),
                                style = MaterialTheme.typography.labelMedium,
                                color = LuminousAmber
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                importDocumentLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            border = BorderStroke(1.dp, JadeEmerald.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_import_data_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Upload,
                                contentDescription = null,
                                tint = JadeEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.settings_import_data),
                                style = MaterialTheme.typography.labelMedium,
                                color = JadeEmerald
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        enabled = !isDeletingAccount,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_delete_account_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteForever,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.delete_account_title),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // 2. 20-Language App, AI & Voice Picker
            item {
                CelestialCard(modifier = Modifier.widthIn(max = 620.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showLanguagePicker = true }
                            .padding(vertical = 6.dp)
                            .testTag("open_language_picker_button"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                color = DeepBronze.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.45f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Language,
                                    contentDescription = null,
                                    tint = LuminousAmber,
                                    modifier = Modifier
                                        .padding(10.dp)
                                        .size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = stringResource(R.string.settings_language_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = LuminousAmber
                                )
                                Text(
                                    text = activeLanguageLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IvoryInk
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.settings_language_title),
                            tint = ChampagneGold,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // 2b. Selectable Obsidian Color Accents
            item {
                ObsidianAccentPickerCard(
                    selectedAccent = selectedAccent,
                    onSelectAccent = onSelectAccent,
                    modifier = Modifier.widthIn(max = 620.dp)
                )
            }

            // 3. Optional Daily Briefing Reminder
            item {
                CelestialCard(modifier = Modifier.widthIn(max = 620.dp)) {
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
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = ChampagneGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.reminder_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = LuminousAmber
                                )
                                Text(
                                    text = stringResource(R.string.reminder_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedStarlight
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = reminderConfig.enabled,
                            onCheckedChange = { wantEnabled ->
                                if (wantEnabled) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !DailyBriefingReminderManager.hasNotificationPermission(context)
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        reminderConfig = DailyBriefingReminderManager.enableReminder(
                                            context = context,
                                            hour = reminderConfig.hour,
                                            minute = reminderConfig.minute
                                        )
                                        onStatusMessage(
                                            resources.getString(R.string.reminder_enabled_toast, reminderConfig.formattedTime())
                                        )
                                    }
                                } else {
                                    reminderConfig = DailyBriefingReminderManager.disableReminder(context)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianNight,
                                checkedTrackColor = JadeEmerald
                            ),
                            modifier = Modifier.testTag("daily_reminder_switch")
                        )
                    }

                    if (reminderConfig.enabled) {
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DailyBriefingReminderManager.timePresets.forEach { preset ->
                                val selected = reminderConfig.hour == preset.hour && reminderConfig.minute == preset.minute
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        reminderConfig = DailyBriefingReminderManager.enableReminder(
                                            context = context,
                                            hour = preset.hour,
                                            minute = preset.minute
                                        )
                                        onStatusMessage(
                                            resources.getString(R.string.reminder_enabled_toast, preset.label)
                                        )
                                    },
                                    label = { Text(preset.label, style = MaterialTheme.typography.labelMedium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ChampagneGold.copy(alpha = 0.24f),
                                        selectedLabelColor = LuminousAmber
                                    ),
                                    modifier = Modifier.testTag("reminder_preset_${preset.label}")
                                )
                            }
                        }
                    }
                }
            }

            // 3b. Optional Device PIN / Biometric Privacy Lock
            item {
                CelestialCard(modifier = Modifier.widthIn(max = 620.dp)) {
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
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = stringResource(R.string.cd_privacy_lock),
                                tint = ChampagneGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.app_lock_setting_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = LuminousAmber
                                )
                                Text(
                                    text = stringResource(
                                        if (deviceSecure) R.string.app_lock_setting_desc
                                        else R.string.app_lock_no_credential_hint
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedStarlight
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = appLockEnabled && deviceSecure,
                            enabled = deviceSecure,
                            onCheckedChange = { wantLock ->
                                if (wantLock) {
                                    val intent = AppLockManager.createUnlockIntent(
                                        context = context,
                                        title = resources.getString(R.string.app_lock_prompt_title),
                                        description = resources.getString(R.string.app_lock_prompt_desc)
                                    )
                                    if (intent != null) {
                                        runCatching { confirmLockEnableLauncher.launch(intent) }
                                    } else {
                                        onStatusMessage(resources.getString(R.string.app_lock_no_credential_hint))
                                    }
                                } else {
                                    val intent = AppLockManager.createUnlockIntent(
                                        context = context,
                                        title = resources.getString(R.string.app_lock_prompt_title),
                                        description = resources.getString(R.string.app_lock_prompt_desc)
                                    )
                                    if (intent != null) {
                                        runCatching { confirmLockDisableLauncher.launch(intent) }
                                    } else {
                                        AppLockManager.setLockEnabled(context, false)
                                        appLockEnabled = false
                                        onStatusMessage(resources.getString(R.string.app_lock_disabled_toast))
                                    }
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianNight,
                                checkedTrackColor = JadeEmerald
                            ),
                            modifier = Modifier.testTag("settings_app_lock_switch")
                        )
                    }
                }
            }

            // 4. AI Plan, Eco Lite & BYOK
            item {
                CelestialCard(modifier = Modifier.widthIn(max = 620.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                            Text(
                                text = stringResource(R.string.plan_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = LuminousAmber
                            )
                        }
                        QuotaStatusPill(quota = quota, onClick = onOpenAiPlan)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${quota.valueReceiptSummary()} · ${quota.resetCountdownLabel()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = JadeEmerald
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenAiPlan,
                        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("account_open_ai_plan_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.settings_manage_ai), color = LuminousAmber)
                    }
                }
            }

            // 5. Home Screen Widget
            item {
                CelestialCard(modifier = Modifier.widthIn(max = 620.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Widgets, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                        Text(
                            text = stringResource(R.string.widget_daily_energy_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = LuminousAmber
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.widget_daily_energy_description),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedStarlight
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onPinDailyWidget,
                        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pin_daily_energy_widget_button")
                    ) {
                        Icon(Icons.Rounded.Widgets, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.settings_add_widget), color = LuminousAmber)
                    }
                }
            }

            // 6. Updates, Share & Rate
            item {
                CelestialCard(modifier = Modifier.widthIn(max = 620.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.StarRate, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                        Text(
                            text = stringResource(R.string.settings_community_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = LuminousAmber
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onCheckUpdate,
                            border = BorderStroke(1.dp, BorderGoldSubtle),
                            modifier = Modifier.testTag("settings_check_update_button")
                        ) {
                            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = JadeEmerald, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.inspector_check_update), color = IvoryInk)
                        }
                        OutlinedButton(
                            onClick = onShareApp,
                            border = BorderStroke(1.dp, BorderGoldSubtle),
                            modifier = Modifier.testTag("settings_share_app_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, tint = RoseQuartz, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.suggest_share_cta), color = IvoryInk)
                        }
                        OutlinedButton(
                            onClick = onRateApp,
                            border = BorderStroke(1.dp, BorderGoldSubtle),
                            modifier = Modifier.testTag("settings_rate_app_button")
                        ) {
                            Icon(Icons.Rounded.StarRate, contentDescription = null, tint = LuminousAmber, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.suggest_rate_cta), color = IvoryInk)
                        }
                    }
                    if (BuildConfig.DEBUG) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onOpenEngagementInspector,
                            border = BorderStroke(1.dp, BorderGoldSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_engagement_inspector_button")
                        ) {
                            Icon(Icons.Rounded.Analytics, contentDescription = null, tint = JadeEmerald, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.settings_engagement), color = IvoryInk)
                        }
                    }
                }
            }

            // 7. Dedicated Support Development Card
            item {
                SettingsSupportDevelopmentCard(
                    isActiveSupporter = isActiveSupporter,
                    supporterChannel = supporterChannel,
                    onOpenDonationDialog = onOpenDonationDialog,
                    modifier = Modifier.widthIn(max = 620.dp)
                )
            }

            // 8. About, Privacy Policy & Disclaimer
            item {
                CelestialCard(modifier = Modifier.widthIn(max = 620.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                            Text(
                                text = stringResource(R.string.settings_about_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = LuminousAmber
                            )
                        }
                        Text(
                            text = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                            style = MaterialTheme.typography.labelMedium,
                            color = ChampagneGold
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showPrivacyPolicy = true },
                        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_privacy_policy_button")
                    ) {
                        Icon(Icons.Rounded.PrivacyTip, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.privacy_policy_title), color = LuminousAmber)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.disclaimer_short),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedStarlight
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "tuyenctbk@gmail.com",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold.copy(alpha = 0.85f)
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showLanguagePicker) {
        LanguagePickerDialog(
            selectedTag = selectedLocaleTag,
            onSelectLocale = { tag ->
                selectedLocaleTag = tag
                showLanguagePicker = false
                onLocaleSelected(tag)
            },
            onDismiss = { showLanguagePicker = false }
        )
    }

    if (showPrivacyPolicy) {
        PrivacyPolicyDialog(onDismiss = { showPrivacyPolicy = false })
    }

    if (showDeleteConfirm || isDeletingAccount) {
        DeleteAccountConfirmDialog(
            isDeleting = isDeletingAccount,
            onConfirmDelete = {
                onDeleteAccount()
            },
            onDismiss = {
                if (!isDeletingAccount) {
                    showDeleteConfirm = false
                }
            }
        )
    }

    pendingRestoreBundle?.let { bundle ->
        AlertDialog(
            onDismissRequest = { pendingRestoreBundle = null },
            containerColor = ObsidianNight,
            titleContentColor = LuminousAmber,
            textContentColor = IvoryInk,
            title = { Text(stringResource(R.string.settings_import_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.settings_import_confirm_body,
                        bundle.moodCheckIns.size,
                        bundle.savedBonds.size,
                        bundle.oracleReadings.size,
                        bundle.signatureReadings.size
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRestoreBundle = null
                        onRestoreBackup(bundle)
                    },
                    modifier = Modifier.testTag("settings_import_confirm_button")
                ) {
                    Text(stringResource(R.string.settings_import_confirm_cta), color = JadeEmerald)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreBundle = null }) {
                    Text(stringResource(R.string.action_cancel), color = MutedStarlight)
                }
            }
        )
    }
}
