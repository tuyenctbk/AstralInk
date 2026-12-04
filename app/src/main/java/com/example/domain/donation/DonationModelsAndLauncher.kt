package com.example.domain.donation

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import com.example.BuildConfig
import com.example.R

enum class DonationMethod(val key: String, val displayName: String) {
    PAYPAL("paypal", "PayPal & QR"),
    KOFI("kofi", "Ko-fi Tip Jar"),
    GOOGLE_PLAY("google_play", "Google Play Support")
}

enum class PayPalPreset(val label: String, val amountUsd: Int?) {
    THREE("$3", 3),
    FIVE("$5", 5),
    TEN("$10", 10),
    ANY("Any Amount", null)
}

data class DonationLaunchOutcome(
    val launched: Boolean,
    val copiedFallback: Boolean = false,
    val message: String
)

object DonationConfig {
    val PAYPAL_USERNAME: String
        get() = BuildConfig.DONATION_PAYPAL_USERNAME.trim()
    val KOFI_HANDLE: String
        get() = BuildConfig.DONATION_KOFI_HANDLE.trim()

    val isPayPalConfigured: Boolean
        get() = PAYPAL_USERNAME.isNotBlank()

    val isKofiConfigured: Boolean
        get() = KOFI_HANDLE.isNotBlank()

    val availableMethods: List<DonationMethod>
        get() = buildList {
            if (isPayPalConfigured) add(DonationMethod.PAYPAL)
            if (isKofiConfigured) add(DonationMethod.KOFI)
            add(DonationMethod.GOOGLE_PLAY)
        }

    fun buildPayPalUrl(
        preset: PayPalPreset,
        customUsd: Int? = null,
        username: String = PAYPAL_USERNAME
    ): String {
        val cleanUser = username.trim()
        if (cleanUser.isEmpty()) return ""
        val amount = when (preset) {
            PayPalPreset.ANY -> customUsd?.takeIf { it in 1..500 }
            else -> preset.amountUsd
        }
        return if (amount != null) {
            "https://paypal.me/$cleanUser/${amount}USD"
        } else {
            "https://paypal.me/$cleanUser"
        }
    }

    fun buildKofiUrl(handle: String = KOFI_HANDLE): String {
        val cleanHandle = handle.trim()
        if (cleanHandle.isEmpty()) return ""
        return "https://ko-fi.com/$cleanHandle"
    }

    fun buildPlayListingWebUrl(packageName: String): String =
        "https://play.google.com/store/apps/details?id=$packageName"
}

/**
 * Unwraps Compose / ContextWrapper chains cleanly to recover the live Activity session.
 * Prevents Activity-session lookup failures when store/billing intents are triggered from dialogs.
 */
tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

object DonationLauncher {

    fun copyToClipboard(context: Context, label: String, text: String): Boolean {
        return runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return false
            clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
            true
        }.getOrDefault(false)
    }

    fun openExternalUrl(
        context: Context,
        url: String,
        clipboardLabel: String,
        platformName: String
    ): DonationLaunchOutcome {
        val activity = context.findActivity()
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            if (activity == null) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        return try {
            if (activity != null) {
                activity.startActivity(intent)
            } else {
                context.startActivity(intent)
            }
            DonationLaunchOutcome(
                launched = true,
                copiedFallback = false,
                message = "Opened $platformName in your browser or app."
            )
        } catch (_: ActivityNotFoundException) {
            val copied = copyToClipboard(context, clipboardLabel, url)
            DonationLaunchOutcome(
                launched = false,
                copiedFallback = copied,
                message = if (copied) {
                    "No browser app available — $platformName link copied to clipboard."
                } else {
                    "Unable to open $platformName link on this device."
                }
            )
        } catch (_: Exception) {
            val copied = copyToClipboard(context, clipboardLabel, url)
            DonationLaunchOutcome(
                launched = false,
                copiedFallback = copied,
                message = if (copied) {
                    "Could not open $platformName directly — link copied to clipboard."
                } else {
                    "Unable to launch $platformName right now."
                }
            )
        }
    }

    fun shareDonationLink(context: Context, url: String): DonationLaunchOutcome {
        val appName = context.getString(R.string.app_name)
        val activity = context.findActivity()
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Support $appName")
            putExtra(
                Intent.EXTRA_TEXT,
                "Support indie development of $appName (100% ad-free & calm by design):\n$url"
            )
        }
        return try {
            val chooser = Intent.createChooser(sendIntent, "Share support link").apply {
                if (activity == null) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            if (activity != null) {
                activity.startActivity(chooser)
            } else {
                context.startActivity(chooser)
            }
            DonationLaunchOutcome(launched = true, message = "Opened share sheet.")
        } catch (_: Exception) {
            val copied = copyToClipboard(context, "PayPal Support Link", url)
            DonationLaunchOutcome(
                launched = false,
                copiedFallback = copied,
                message = if (copied) "Support link copied to clipboard." else "Unable to share link."
            )
        }
    }

    /**
     * Launches Google Play Support cleanly using an unwrapped Activity session.
     * Avoids the classic "Billing Activity requires an Activity session" error by explicitly
     * resolving `Context.findActivity()` and safely routing through Google Play Store / web fallback.
     */
    fun openGooglePlaySupport(context: Context): DonationLaunchOutcome {
        val activity = context.findActivity()
        val packageName = context.packageName
        val marketIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("market://details?id=$packageName")
        ).apply {
            if (activity == null) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        return try {
            if (activity != null) {
                activity.startActivity(marketIntent)
            } else {
                context.startActivity(marketIntent)
            }
            DonationLaunchOutcome(
                launched = true,
                copiedFallback = false,
                message = "Opened Google Play with an active session."
            )
        } catch (_: Exception) {
            val webUrl = DonationConfig.buildPlayListingWebUrl(packageName)
            openExternalUrl(context, webUrl, "Google Play Link", "Google Play")
        }
    }
}
