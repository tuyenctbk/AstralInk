package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val birthYear: Int = 0,
    val birthMonth: Int = 0,
    val birthDay: Int = 0,
    val birthHour: Int = 0,
    val aiConsentAccepted: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isConfigured: Boolean
        get() = birthYear in 1900..2100 &&
            birthMonth in 1..12 &&
            birthDay in 1..31 &&
            birthHour in 0..23
}

@Keep
@IgnoreExtraProperties
data class SignatureReading(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fengShuiScore: Int = 0,
    val slantLabel: String = "",
    val leadershipStyle: String = "",
    val summary: String = "",
    val energyLeaks: List<String> = emptyList(),
    val makeoverTitles: List<String> = emptyList(),
    val strokeCount: Int = 1,
    val avgVelocity: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OracleReading(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mode: String = "TAROT", // TAROT, ICHING, SYNTHESIS
    val question: String = "",
    val drawnSummary: String = "",
    val interpretation: String = "",
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CompatibilityRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val partnerName: String = "",
    val bondType: String = "ROMANTIC", // ROMANTIC, COFOUNDER, FRIENDSHIP, FAMILY
    val partnerBirthYear: Int = 0,
    val partnerBirthMonth: Int = 0,
    val partnerBirthDay: Int = 0,
    val overallScore: Int = 0,
    val astrologyScore: Int = 0,
    val baziScore: Int = 0,
    val numerologyScore: Int = 0,
    val resonanceTitle: String = "",
    val aiInsight: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiContentFlag(
    @DocumentId val id: String = "",
    val userId: String = "",
    val featureSource: String = "SYNTHESIS",
    val reason: String = "",
    val excerpt: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UsageQuotaRecord(
    @DocumentId val id: String = "daily",
    val userId: String = "",
    val dateIso: String = "",
    val synthesisUsed: Int = 0,
    val visionUsed: Int = 0,
    val oracleUsed: Int = 0,
    val chatUsed: Int = 0,
    val dreamUsed: Int = 0,
    val bonusGraceCredits: Int = 0,
    val graceClaimed: Boolean = false,
    val ecoLiteMode: Boolean = false,
    val fallbackCascadeCount: Int = 0,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val totalUsed: Int
        get() = synthesisUsed + visionUsed + oracleUsed + chatUsed + dreamUsed
}

@Keep
@IgnoreExtraProperties
data class MoodCheckIn(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateIso: String = "",
    val moodKey: String = "BALANCED",
    val energyScore: Int = 70,
    val note: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)
