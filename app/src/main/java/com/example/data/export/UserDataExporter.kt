package com.example.data.export

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.model.CompatibilityRecord
import com.example.data.model.MoodCheckIn
import com.example.data.model.OracleReading
import com.example.data.model.SignatureReading
import com.example.data.model.UserProfile
import com.example.domain.engine.MoodAlignmentEngine
import java.io.File

object UserDataExporter {

    const val SCHEMA_VERSION = 1

    fun buildExportJson(
        profile: UserProfile,
        moodCheckIns: List<MoodCheckIn>,
        savedBonds: List<CompatibilityRecord>,
        oracleReadings: List<OracleReading>,
        signatureReadings: List<SignatureReading>,
        exportedAtIso: String = MoodAlignmentEngine.todayIso()
    ): String = buildString {
        appendLine("{")
        appendLine("""  "app": "Astral Ink",""")
        appendLine("""  "schemaVersion": $SCHEMA_VERSION,""")
        appendLine("""  "exportedDate": ${jsonStr(exportedAtIso)},""")
        appendLine("""  "profile": {""")
        appendLine("""    "displayName": ${jsonStr(profile.displayName)},""")
        appendLine("""    "birthYear": ${profile.birthYear},""")
        appendLine("""    "birthMonth": ${profile.birthMonth},""")
        appendLine("""    "birthDay": ${profile.birthDay},""")
        appendLine("""    "birthHour": ${profile.birthHour}""")
        appendLine("  },")

        appendLine("""  "moodCheckIns": [""")
        val sortedMoods = moodCheckIns.sortedByDescending { it.dateIso }
        sortedMoods.forEachIndexed { idx, entry ->
            val comma = if (idx < sortedMoods.lastIndex) "," else ""
            appendLine("    {")
            appendLine("""      "dateIso": ${jsonStr(entry.dateIso)},""")
            appendLine("""      "moodKey": ${jsonStr(entry.moodKey)},""")
            appendLine("""      "energyScore": ${entry.energyScore},""")
            appendLine("""      "note": ${jsonStr(entry.note)}""")
            appendLine("    }$comma")
        }
        appendLine("  ],")

        appendLine("""  "savedBonds": [""")
        savedBonds.forEachIndexed { idx, bond ->
            val comma = if (idx < savedBonds.lastIndex) "," else ""
            appendLine("    {")
            appendLine("""      "id": ${jsonStr(bond.id)},""")
            appendLine("""      "partnerName": ${jsonStr(bond.partnerName)},""")
            appendLine("""      "partnerBirthYear": ${bond.partnerBirthYear},""")
            appendLine("""      "partnerBirthMonth": ${bond.partnerBirthMonth},""")
            appendLine("""      "partnerBirthDay": ${bond.partnerBirthDay},""")
            appendLine("""      "bondType": ${jsonStr(bond.bondType)},""")
            appendLine("""      "overallScore": ${bond.overallScore},""")
            appendLine("""      "astrologyScore": ${bond.astrologyScore},""")
            appendLine("""      "baziScore": ${bond.baziScore},""")
            appendLine("""      "numerologyScore": ${bond.numerologyScore},""")
            appendLine("""      "resonanceTitle": ${jsonStr(bond.resonanceTitle)},""")
            appendLine("""      "aiInsight": ${jsonStr(bond.aiInsight)}""")
            appendLine("    }$comma")
        }
        appendLine("  ],")

        appendLine("""  "oracleReadings": [""")
        oracleReadings.forEachIndexed { idx, entry ->
            val comma = if (idx < oracleReadings.lastIndex) "," else ""
            appendLine("    {")
            appendLine("""      "id": ${jsonStr(entry.id)},""")
            appendLine("""      "mode": ${jsonStr(entry.mode)},""")
            appendLine("""      "question": ${jsonStr(entry.question)},""")
            appendLine("""      "drawnSummary": ${jsonStr(entry.drawnSummary)},""")
            appendLine("""      "interpretation": ${jsonStr(entry.interpretation)},""")
            appendLine("""      "favorite": ${entry.favorite}""")
            appendLine("    }$comma")
        }
        appendLine("  ],")

        appendLine("""  "signatureReadings": [""")
        signatureReadings.forEachIndexed { idx, sig ->
            val comma = if (idx < signatureReadings.lastIndex) "," else ""
            val leaksJson = sig.energyLeaks.joinToString(", ") { jsonStr(it) }
            appendLine("    {")
            appendLine("""      "id": ${jsonStr(sig.id)},""")
            appendLine("""      "fengShuiScore": ${sig.fengShuiScore},""")
            appendLine("""      "leadershipStyle": ${jsonStr(sig.leadershipStyle)},""")
            appendLine("""      "slantLabel": ${jsonStr(sig.slantLabel)},""")
            appendLine("""      "summary": ${jsonStr(sig.summary)},""")
            appendLine("""      "strokeCount": ${sig.strokeCount},""")
            appendLine("""      "energyLeaks": [$leaksJson]""")
            appendLine("    }$comma")
        }
        appendLine("  ]")
        append("}")
    }

    private fun jsonStr(value: String): String = buildString(value.length + 2) {
        append('"')
        for (ch in value) {
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) {
                    append("\\u%04x".format(ch.code))
                } else {
                    append(ch)
                }
            }
        }
        append('"')
    }

    fun writeExportFile(
        context: Context,
        jsonContent: String,
        dateIso: String = MoodAlignmentEngine.todayIso()
    ): Uri? {
        return runCatching {
            val safeDate = dateIso.trim().takeIf { it.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$")) } ?: "backup"
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, "astral_ink_export_$safeDate.json")
            require(file.canonicalFile.parentFile == dir.canonicalFile) { "Invalid export path" }
            file.writeText(jsonContent, Charsets.UTF_8)
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        }.getOrNull()
    }

    fun launchShareChooser(
        context: Context,
        uri: Uri,
        chooserTitle: String,
        dateIso: String = MoodAlignmentEngine.todayIso()
    ): Boolean {
        val safeDate = dateIso.trim().takeIf { it.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$")) } ?: "backup"
        val activity = unwrapActivity(context)
        return runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Astral Ink Data Export ($safeDate)")
                clipData = ClipData.newRawUri(chooserTitle, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, chooserTitle).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (activity == null) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            if (activity != null) activity.startActivity(chooser) else context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun exportAndShare(
        context: Context,
        jsonContent: String,
        chooserTitle: String,
        dateIso: String = MoodAlignmentEngine.todayIso()
    ): Boolean {
        val uri = writeExportFile(context, jsonContent, dateIso) ?: return false
        return launchShareChooser(context, uri, chooserTitle, dateIso)
    }

    private fun unwrapActivity(context: Context): Activity? {
        var current: Context? = context
        while (current is ContextWrapper) {
            if (current is Activity) return current
            val next = current.baseContext
            if (next === current) return null
            current = next
        }
        return null
    }
}
