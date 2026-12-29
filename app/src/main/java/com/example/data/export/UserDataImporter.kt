package com.example.data.export

import com.example.data.model.CompatibilityRecord
import com.example.data.model.MoodCheckIn
import com.example.data.model.OracleReading
import com.example.data.model.SignatureReading
import com.example.data.model.UserProfile

data class BackupImportBundle(
    val schemaVersion: Int,
    val exportedDate: String,
    val profile: UserProfile?,
    val moodCheckIns: List<MoodCheckIn>,
    val savedBonds: List<CompatibilityRecord>,
    val oracleReadings: List<OracleReading>,
    val signatureReadings: List<SignatureReading>
) {
    val totalRecords: Int
        get() = moodCheckIns.size + savedBonds.size + oracleReadings.size + signatureReadings.size
}

/**
 * Pure-Kotlin RFC-8259 JSON parser and validator for Astral Ink backup files.
 * Works identically on Android and plain JVM unit tests with zero external dependencies.
 */
object UserDataImporter {

    private val VALID_MOODS = setOf("RADIANT", "FOCUSED", "BALANCED", "REFLECTIVE", "DRAINED")
    private val VALID_BONDS = setOf("ROMANTIC", "COFOUNDER", "FRIENDSHIP", "FAMILY")
    private val VALID_MODES = setOf("TAROT", "ICHING", "SYNTHESIS", "DREAM", "CHAT")
    private val ISO_DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    fun parseBackupJson(rawJson: String): Result<BackupImportBundle> = runCatching {
        require(rawJson.isNotBlank()) { "Backup file is empty." }
        require(rawJson.length <= 4_000_000) { "Backup file is too large." }
        val parser = MiniJsonParser(rawJson)
        val root = parser.parseRoot() as? Map<*, *>
            ?: throw IllegalArgumentException("Invalid JSON backup root object.")

        val appName = root["app"] as? String
        if (appName != null && !appName.equals("Astral Ink", ignoreCase = true)) {
            throw IllegalArgumentException("File is not an Astral Ink backup.")
        }
        val knownKeys = setOf("app", "profile", "moodCheckIns", "savedBonds", "oracleReadings", "signatureReadings")
        if (root.keys.none { it in knownKeys }) {
            throw IllegalArgumentException("File is not an Astral Ink backup.")
        }

        val schemaVersion = (root["schemaVersion"] as? Number)?.toInt() ?: 1
        val exportedDate = (root["exportedDate"] as? String).orEmpty()

        val profileObj = root["profile"] as? Map<*, *>
        val profile = profileObj?.let { p ->
            val y = (p["birthYear"] as? Number)?.toInt()?.coerceIn(1900, 2100) ?: 1995
            val m = (p["birthMonth"] as? Number)?.toInt()?.coerceIn(1, 12) ?: 1
            val d = (p["birthDay"] as? Number)?.toInt()?.coerceIn(1, 31) ?: 1
            val h = (p["birthHour"] as? Number)?.toInt()?.coerceIn(0, 23) ?: 12
            val name = (p["displayName"] as? String)?.trim()?.take(80).orEmpty()
            UserProfile(
                displayName = name,
                birthYear = y,
                birthMonth = m,
                birthDay = d,
                birthHour = h
            )
        }

        val moods = (root["moodCheckIns"] as? List<*>).orEmpty()
            .mapNotNull { item ->
                val obj = item as? Map<*, *> ?: return@mapNotNull null
                val dateIso = (obj["dateIso"] as? String)?.trim().orEmpty()
                if (!isValidIsoDate(dateIso)) return@mapNotNull null
                val moodKey = (obj["moodKey"] as? String)?.uppercase()?.takeIf { it in VALID_MOODS } ?: "BALANCED"
                val energy = (obj["energyScore"] as? Number)?.toInt()?.coerceIn(0, 100) ?: 50
                val note = (obj["note"] as? String)?.trim()?.take(200).orEmpty()
                MoodCheckIn(
                    dateIso = dateIso,
                    moodKey = moodKey,
                    energyScore = energy,
                    note = note
                )
            }
            .distinctBy { it.dateIso }
            .take(120)

        val bonds = (root["savedBonds"] as? List<*>).orEmpty()
            .mapNotNull { item ->
                val obj = item as? Map<*, *> ?: return@mapNotNull null
                val partnerName = (obj["partnerName"] as? String)?.trim()?.take(80).orEmpty()
                if (partnerName.isBlank()) return@mapNotNull null
                val bondType = (obj["bondType"] as? String)?.uppercase()?.takeIf { it in VALID_BONDS } ?: "ROMANTIC"
                CompatibilityRecord(
                    id = (obj["id"] as? String).orEmpty(),
                    partnerName = partnerName,
                    partnerBirthYear = (obj["partnerBirthYear"] as? Number)?.toInt()?.coerceIn(1900, 2100) ?: 1995,
                    partnerBirthMonth = (obj["partnerBirthMonth"] as? Number)?.toInt()?.coerceIn(1, 12) ?: 1,
                    partnerBirthDay = (obj["partnerBirthDay"] as? Number)?.toInt()?.coerceIn(1, 31) ?: 1,
                    bondType = bondType,
                    overallScore = (obj["overallScore"] as? Number)?.toInt()?.coerceIn(0, 100) ?: 70,
                    astrologyScore = (obj["astrologyScore"] as? Number)?.toInt()?.coerceIn(0, 100) ?: 70,
                    baziScore = (obj["baziScore"] as? Number)?.toInt()?.coerceIn(0, 100) ?: 70,
                    numerologyScore = (obj["numerologyScore"] as? Number)?.toInt()?.coerceIn(0, 100) ?: 70,
                    resonanceTitle = (obj["resonanceTitle"] as? String)?.trim()?.ifBlank { "Harmonic Bond" }?.take(80) ?: "Harmonic Bond",
                    aiInsight = (obj["aiInsight"] as? String)?.trim()?.take(4000).orEmpty()
                )
            }
            .take(50)

        val oracleReadings = (root["oracleReadings"] as? List<*>).orEmpty()
            .mapNotNull { item ->
                val obj = item as? Map<*, *> ?: return@mapNotNull null
                val mode = (obj["mode"] as? String)?.uppercase()?.takeIf { it in VALID_MODES } ?: "TAROT"
                val interpretation = (obj["interpretation"] as? String)?.trim()?.take(5000).orEmpty()
                if (interpretation.isBlank()) return@mapNotNull null
                OracleReading(
                    id = (obj["id"] as? String).orEmpty(),
                    mode = mode,
                    question = (obj["question"] as? String)?.trim()?.ifBlank { "General guidance" }?.take(400) ?: "General guidance",
                    drawnSummary = (obj["drawnSummary"] as? String)?.trim()?.ifBlank { mode }?.take(400) ?: mode,
                    interpretation = interpretation,
                    favorite = obj["favorite"] as? Boolean ?: false
                )
            }
            .take(100)

        val signatures = (root["signatureReadings"] as? List<*>).orEmpty()
            .mapNotNull { item ->
                val obj = item as? Map<*, *> ?: return@mapNotNull null
                val summary = (obj["summary"] as? String)?.trim()?.take(2000).orEmpty()
                if (summary.isBlank()) return@mapNotNull null
                val leaks = (obj["energyLeaks"] as? List<*>).orEmpty()
                    .mapNotNull { (it as? String)?.trim()?.take(180)?.takeIf(String::isNotBlank) }
                    .take(8)
                SignatureReading(
                    id = (obj["id"] as? String).orEmpty(),
                    fengShuiScore = (obj["fengShuiScore"] as? Number)?.toInt()?.coerceIn(0, 100) ?: 65,
                    leadershipStyle = (obj["leadershipStyle"] as? String)?.trim()?.ifBlank { "Adaptive Leader" }?.take(120) ?: "Adaptive Leader",
                    slantLabel = (obj["slantLabel"] as? String)?.trim()?.ifBlank { "Balanced" }?.take(40) ?: "Balanced",
                    summary = summary,
                    strokeCount = (obj["strokeCount"] as? Number)?.toInt()?.coerceIn(1, 500) ?: 1,
                    energyLeaks = leaks
                )
            }
            .take(50)

        BackupImportBundle(
            schemaVersion = schemaVersion,
            exportedDate = exportedDate,
            profile = profile,
            moodCheckIns = moods,
            savedBonds = bonds,
            oracleReadings = oracleReadings,
            signatureReadings = signatures
        )
    }

    private fun isValidIsoDate(dateIso: String): Boolean {
        if (!ISO_DATE_REGEX.matches(dateIso)) return false
        val year = dateIso.substring(0, 4).toIntOrNull() ?: return false
        val month = dateIso.substring(5, 7).toIntOrNull() ?: return false
        val day = dateIso.substring(8, 10).toIntOrNull() ?: return false
        if (year !in 1900..2100 || month !in 1..12) return false
        val isLeap = (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
        val maxDay = when (month) {
            2 -> if (isLeap) 29 else 28
            4, 6, 9, 11 -> 30
            else -> 31
        }
        return day in 1..maxDay
    }

    private class MiniJsonParser(private val src: String) {
        private var pos = 0

        fun parseRoot(): Any? {
            val value = parseValue(depth = 0)
            skipWs()
            if (pos != src.length) {
                throw IllegalArgumentException("Unexpected trailing JSON content at $pos")
            }
            return value
        }

        private fun parseValue(depth: Int): Any? {
            if (depth > MAX_DEPTH) {
                throw IllegalArgumentException("JSON nesting exceeds maximum depth ($MAX_DEPTH)")
            }
            skipWs()
            if (pos >= src.length) throw IllegalArgumentException("Unexpected end of JSON")
            return when (src[pos]) {
                '{' -> parseObject(depth + 1)
                '[' -> parseArray(depth + 1)
                '"' -> parseString()
                't' -> parseLiteral("true", true)
                'f' -> parseLiteral("false", false)
                'n' -> parseLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected character '${src[pos]}' at $pos")
            }
        }

        private fun parseObject(depth: Int): Map<String, Any?> {
            pos++ // '{'
            val map = LinkedHashMap<String, Any?>()
            skipWs()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            }
            while (true) {
                skipWs()
                if (pos >= src.length || src[pos] != '"') {
                    throw IllegalArgumentException("Expected object key at $pos")
                }
                val key = parseString()
                skipWs()
                if (pos >= src.length || src[pos] != ':') {
                    throw IllegalArgumentException("Expected ':' at $pos")
                }
                pos++
                map[key] = parseValue(depth)
                skipWs()
                when {
                    pos >= src.length -> throw IllegalArgumentException("Unterminated JSON object")
                    src[pos] == ',' -> pos++
                    src[pos] == '}' -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at $pos")
                }
            }
        }

        private fun parseArray(depth: Int): List<Any?> {
            pos++ // '['
            val list = ArrayList<Any?>()
            skipWs()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            }
            while (true) {
                list.add(parseValue(depth))
                skipWs()
                when {
                    pos >= src.length -> throw IllegalArgumentException("Unterminated JSON array")
                    src[pos] == ',' -> pos++
                    src[pos] == ']' -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at $pos")
                }
            }
        }

        private fun parseString(): String {
            pos++ // '"'
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) throw IllegalArgumentException("Unterminated escape sequence")
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > src.length) throw IllegalArgumentException("Invalid unicode escape")
                                val hex = src.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> throw IllegalArgumentException("Unknown escape '\\$esc'")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("Unterminated JSON string")
        }

        private fun parseLiteral(literal: String, value: Any?): Any? {
            if (!src.startsWith(literal, pos)) {
                throw IllegalArgumentException("Invalid literal at $pos")
            }
            pos += literal.length
            return value
        }

        private fun parseNumber(): Number {
            val start = pos
            if (src[pos] == '-') pos++
            val intStart = pos
            while (pos < src.length && src[pos].isDigit()) pos++
            if (pos == intStart) {
                throw IllegalArgumentException("Invalid number at $start")
            }
            var isFloat = false
            if (pos < src.length && src[pos] == '.') {
                isFloat = true
                pos++
                val fracStart = pos
                while (pos < src.length && src[pos].isDigit()) pos++
                if (pos == fracStart) {
                    throw IllegalArgumentException("Invalid fractional number at $start")
                }
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                val expStart = pos
                while (pos < src.length && src[pos].isDigit()) pos++
                if (pos == expStart) {
                    throw IllegalArgumentException("Invalid exponent in number at $start")
                }
            }
            val token = src.substring(start, pos)
            return if (isFloat) {
                token.toDoubleOrNull()?.takeIf { it.isFinite() }
                    ?: throw IllegalArgumentException("Invalid float number: $token")
            } else {
                token.toLongOrNull() ?: token.toDoubleOrNull()?.takeIf { it.isFinite() }
                    ?: throw IllegalArgumentException("Invalid integer number: $token")
            }
        }

        private companion object {
            const val MAX_DEPTH = 64
        }

        private fun skipWs() {
            while (pos < src.length && (src[pos] == ' ' || src[pos] == '\n' || src[pos] == '\r' || src[pos] == '\t')) {
                pos++
            }
        }
    }
}
