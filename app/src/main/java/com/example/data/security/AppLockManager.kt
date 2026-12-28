package com.example.data.security

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent

/**
 * Manages optional device-credential app privacy lock (PIN, pattern, password, or biometric)
 * using Android's built-in KeyguardManager with zero extra permissions or SDK dependencies.
 */
object AppLockManager {
    private const val PREFS_NAME = "astral_security_prefs"
    private const val KEY_LOCK_ENABLED = "app_lock_enabled"

    fun isLockEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_LOCK_ENABLED, false)
    }

    fun setLockEnabled(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_LOCK_ENABLED, enabled).apply()
    }

    fun isDeviceSecure(context: Context): Boolean {
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager ?: return false
        return km.isDeviceSecure
    }

    @Suppress("DEPRECATION")
    fun createUnlockIntent(
        context: Context,
        title: String,
        description: String
    ): Intent? {
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager ?: return null
        if (!km.isDeviceSecure) return null
        // Intentional zero-dependency fallback compatible with API 24+ using system PIN/pattern/biometric prompt
        return km.createConfirmDeviceCredentialIntent(title, description)
    }
}
