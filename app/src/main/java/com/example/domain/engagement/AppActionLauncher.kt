package com.example.domain.engagement

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.R

object AppActionLauncher {

    fun openPlayStoreListing(context: Context): Boolean {
        val packageName = context.packageName
        val marketIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("market://details?id=$packageName")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_HISTORY or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
        }
        return try {
            context.startActivity(marketIntent)
            true
        } catch (_: ActivityNotFoundException) {
            openPlayStoreWebFallback(context, packageName)
        } catch (_: Exception) {
            openPlayStoreWebFallback(context, packageName)
        }
    }

    private fun openPlayStoreWebFallback(context: Context, packageName: String): Boolean {
        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(webIntent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun shareApp(context: Context): Boolean {
        val appName = context.getString(R.string.app_name)
        val packageName = context.packageName
        val shareText = "Explore $appName — combining Western Astrology, Solar-Term BaZi, Numerology, AI Signature Graphology, and Tarot & I Ching for daily clarity.\nhttps://play.google.com/store/apps/details?id=$packageName"
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Try $appName")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        return try {
            val chooser = Intent.createChooser(sendIntent, "Share $appName").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }
}
