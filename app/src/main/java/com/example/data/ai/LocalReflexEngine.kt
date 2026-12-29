package com.example.data.ai

import com.example.data.model.SignatureReading
import com.example.domain.engine.DrawnTarotCard
import com.example.domain.engine.IChingCastResult
import com.example.domain.engine.MultiLayerCompatibility
import com.example.domain.graphology.SignatureTelemetry
import com.example.ui.viewmodel.HolisticChartBundle
import kotlin.math.roundToInt

/**
 * Tier 3 Zero-Cost Local Reflex Engine.
 * Produces structured, chart-grounded reflections using 0 cloud tokens whenever the user is offline
 * or chooses the Zero-Quota Local Alternative.
 */
object LocalReflexEngine {

    fun generateSynthesis(
        bundle: HolisticChartBundle,
        question: String,
        latestSig: SignatureReading?,
        language: AiLanguage = AiLanguage.EN
    ): String {
        val sun = bundle.astrology.sun.sign.displayName
        val moon = bundle.astrology.moon.sign.displayName
        val dm = "${bundle.bazi.dayMaster.name} ${bundle.bazi.dayMaster.element.label}"
        val dmVi = "${bundle.bazi.dayMaster.viName} ${bundle.bazi.dayMaster.element.viLabel}"
        val bal = bundle.bazi.balancingElement
        val lp = bundle.numerology.lifePath
        val pd = bundle.numerology.personalDay
        if (language == AiLanguage.VI) {
            val sigLine = if (latestSig != null) {
                "Chữ ký gần nhất của bạn (độ nghiêng ${latestSig.slantLabel}, điểm Phong Thủy ${latestSig.fengShuiScore}/100) củng cố phong thái ${latestSig.leadershipStyle}."
            } else {
                "Hãy ký thử trong Xưởng Chữ Ký (Ink Studio) để bổ sung dữ liệu nét bút vào bản đồ tổng hợp."
            }
            return buildString {
                appendLine("1. Mô Thức Tổng Hợp 5 Hệ Thống")
                appendLine("Với câu hỏi \"$question\", Mặt Trời $sun và Mặt Trăng $moon kết hợp Nhật Chủ Bát Tự $dmVi cùng Con Số Chủ Đạo $lp (${bundle.numerology.lifePathTitle}). Hãy nương theo hành cân bằng ${bal.viLabel} (${bal.luckyColor}) để giữ sự điềm tĩnh khi ra quyết định. $sigLine")
                appendLine()
                appendLine("2. Nhịp Năng Lượng & Thời Điểm Hôm Nay")
                appendLine("Hôm nay đạt ${bundle.dailyEnergy.overallScore}/100 (${bundle.dailyEnergy.focusHeadline}) trong Ngày Cá Nhân $pd. Khung giờ tập trung sâu lý tưởng: ${bundle.dailyEnergy.deepWorkWindow}.")
                appendLine()
                appendLine("3. Ba Bước Hành Động Thực Tế Tuần Này")
                appendLine("• Chốt quyết định quan trọng nhất trong khung giờ ${bundle.dailyEnergy.deepWorkWindow}.")
                appendLine("• Cân bằng hành ${bundle.bazi.strongestElement.viLabel} đang vượng bằng thói quen thuộc hành ${bal.viLabel} (sắc ${bal.luckyColor} và nhịp nghỉ chủ động).")
                appendLine("• Ưu tiên hướng ${bundle.bazi.luckyDirections.firstOrNull() ?: "Đông"} khi lập kế hoạch sâu và quay lại phân tích AI đám mây khi hạn mức miễn phí làm mới.")
            }
        }
        val sigLine = if (latestSig != null) {
            "Your latest signature telemetry (${latestSig.slantLabel}, Feng Shui ${latestSig.fengShuiScore}/100) reinforces your ${latestSig.leadershipStyle} presence."
        } else {
            "Scanning your signature in Ink Studio will add behavioral stroke metrics to this chart."
        }

        return buildString {
            appendLine("1. Core Multi-System Pattern")
            appendLine("Regarding \"$question\", your $sun Sun and $moon Moon pair with a $dm BaZi Day Master and Life Path $lp (${bundle.numerology.lifePathTitle}). Lean into your balancing element—${bal.label} (${bal.luckyColor})—to steady decisions without over-forcing outcomes. $sigLine")
            appendLine()
            appendLine("2. Timing & Energy Window")
            appendLine("Today registers ${bundle.dailyEnergy.overallScore}/100 (${bundle.dailyEnergy.focusHeadline}) under Personal Day $pd and ${bundle.astrology.todayTransit.transitBody} ${bundle.astrology.todayTransit.aspectName} ${bundle.astrology.todayTransit.natalBody}. Peak clarity window: ${bundle.dailyEnergy.deepWorkWindow}.")
            appendLine()
            appendLine("3. Three Grounded Steps This Week")
            appendLine("• Anchor your primary decision inside your ${bundle.dailyEnergy.deepWorkWindow} focus block.")
            appendLine("• Counterbalance excess ${bundle.bazi.strongestElement.label} energy by adding ${bal.label} habits (structured pauses & ${bal.luckyColor} workspace cues).")
            appendLine("• Use ${bundle.bazi.luckyDirections.firstOrNull() ?: "East"} orientation for deep planning and revisit this reading when cloud credits reset.")
        }
    }

    fun generateTarot(
        spread: List<DrawnTarotCard>,
        dilemma: String,
        bundle: HolisticChartBundle?,
        language: AiLanguage = AiLanguage.EN
    ): String {
        val first = spread.getOrNull(0)
        val second = spread.getOrNull(1)
        val third = spread.getOrNull(2)
        val sun = bundle?.astrology?.sun?.sign?.displayName ?: "your chart"
        if (language == AiLanguage.VI) {
            return buildString {
                appendLine("1. Góc Nhìn Trực Tiếp Cho \"$dilemma\"")
                appendLine("Trải bài 3 lá đi từ ${first?.card?.name ?: "hiện tại"} qua thử thách ${second?.card?.name ?: "cốt lõi"} đến định hướng ${third?.card?.name ?: "chuyển hóa"}, cộng hưởng trực tiếp với năng lượng $sun của bạn.")
                appendLine()
                appendLine("2. Giải Mã Từng Lá Bài")
                spread.forEach { d ->
                    val orient = if (d.reversed) "Ngược" else "Xuôi"
                    val kw = if (d.reversed) d.card.reversedKeywords else d.card.uprightKeywords
                    appendLine("• ${d.position} — ${d.card.roman} ${d.card.name} ($orient): $kw.")
                }
                appendLine()
                appendLine("3. Gợi Ý 48 Giờ Tới")
                appendLine("Hãy đặt một ranh giới rõ ràng từ thông điệp của lá ${second?.card?.name ?: "Thử Thách"} và thực hiện một bước nhỏ có thể điều chỉnh theo hướng lá ${third?.card?.name ?: "Định Hướng"}.")
            }
        }
        return buildString {
            appendLine("1. Direct Lens on \"$dilemma\"")
            appendLine("This 3-card arc moves from ${first?.card?.name ?: "current momentum"} through ${second?.card?.name ?: "core friction"} toward ${third?.card?.name ?: "grounded resolution"}, resonating directly with $sun.")
            appendLine()
            appendLine("2. Card-by-Card Reflection")
            spread.forEach { d ->
                val orient = if (d.reversed) "Reversed" else "Upright"
                val kw = if (d.reversed) d.card.reversedKeywords else d.card.uprightKeywords
                appendLine("• ${d.position} — ${d.card.roman} ${d.card.name} ($orient): $kw.")
            }
            appendLine()
            appendLine("3. Practical Next 48 Hours")
            appendLine("Write down one concrete boundary inspired by ${second?.card?.name ?: "your Challenge card"} and take one small, reversible action aligned with ${third?.card?.name ?: "your Guidance card"}.")
        }
    }

    fun generateIChing(
        cast: IChingCastResult,
        dilemma: String,
        bundle: HolisticChartBundle?,
        language: AiLanguage = AiLanguage.EN
    ): String {
        val hex = cast.primaryHexagram
        val rel = cast.relatingHexagram
        val dm = bundle?.bazi?.dayMaster?.element?.label ?: "inner"
        val dmVi = bundle?.bazi?.dayMaster?.element?.viLabel ?: "nội tâm"
        if (language == AiLanguage.VI) {
            return buildString {
                appendLine("1. Khí Thế Hiện Tại — Quẻ #${hex.number} ${hex.viName} (${hex.name})")
                appendLine("Với câu hỏi \"$dilemma\", quẻ ${hex.unicode} ${hex.viName} nhấn mạnh tinh thần: ${hex.essence}. Hãy giữ sự vững vàng của hành $dmVi thay vì vội vã cưỡng cầu.")
                appendLine()
                appendLine("2. Hào Động & Quẻ Biến")
                if (rel != null) {
                    appendLine("Các hào động (${cast.changingLineIndices.joinToString(", ")}) báo hiệu sự chuyển dịch sang quẻ #${rel.number} ${rel.unicode} ${rel.viName} (${rel.name}): ${rel.essence}.")
                } else {
                    appendLine("Không có hào động — tình thế đang ổn định, sự kiên định và nhất quán sẽ mang lại kết quả tốt hơn thay đổi đột ngột.")
                }
                appendLine()
                appendLine("3. Chiến Lược Ứng Xử")
                appendLine("Thuận thời hơn gắng sức: xác định một ưu tiên cốt lõi trong hôm nay, cắt bỏ một việc gây xao nhãng và để tiến trình tự chín muồi.")
            }
        }
        return buildString {
            appendLine("1. Energy of the Moment — #${hex.number} ${hex.name} (${hex.viName})")
            appendLine("For \"$dilemma\", ${hex.unicode} ${hex.name} centers on: ${hex.essence}. Meet this phase with steady $dm composure rather than urgency.")
            appendLine()
            appendLine("2. Changing Lines & Trajectory")
            if (rel != null) {
                appendLine("Changing lines (${cast.changingLineIndices.joinToString(", ")}) indicate active transition toward #${rel.number} ${rel.unicode} ${rel.name} (${rel.viName}): ${rel.essence}.")
            } else {
                appendLine("No changing lines appeared—this signals a stable situation where consistency outperforms sudden pivots.")
            }
            appendLine()
            appendLine("3. Grounded Strategy")
            appendLine("Honor timing over force: clarify your top non-negotiable today, trim one low-leverage distraction, and let the shift unfold cleanly.")
        }
    }

    fun generateCompatibility(
        bond: MultiLayerCompatibility,
        bundle: HolisticChartBundle,
        language: AiLanguage = AiLanguage.EN
    ): String = if (language == AiLanguage.VI) {
        buildString {
            appendLine("1. Điểm Mạnh Cộng Hưởng (${bond.overallScore}% · ${bond.resonanceTitle})")
            appendLine("${bundle.profile.displayName} và ${bond.partnerName} đạt Chiêm Tinh ${bond.astrologyScore}%, Ngũ Hành Bát Tự ${bond.baziScore}% và Thần Số Học ${bond.numerologyScore}% — tạo nên sự kết nối giàu thấu cảm.")
            appendLine()
            appendLine("2. Điểm Cần Lưu Ý")
            val lowest = listOf(
                "nhịp cảm xúc Chiêm Tinh" to bond.astrologyScore,
                "nhịp Ngũ Hành Bát Tự" to bond.baziScore,
                "mục tiêu đường đời Thần Số Học" to bond.numerologyScore
            ).minByOrNull { it.second }
            appendLine("Nên chú ý lắng nghe nhiều hơn ở khía cạnh ${lowest?.first ?: "nhịp giao tiếp"} (${lowest?.second ?: 75}%), nhất là trong giai đoạn áp lực.")
            appendLine()
            appendLine("3. Thói Quen Gắn Kết")
            appendLine("• Thống nhất kỳ vọng rõ ràng ngay từ đầu trước khi cam kết chung.")
            appendLine("• Dành 15 phút mỗi tuần ghi nhận điểm tích cực của nhau trước khi trao đổi bất đồng.")
        }
    } else {
        buildString {
            appendLine("1. Core Superpower Together (${bond.overallScore}% · ${bond.resonanceTitle})")
            appendLine("${bundle.profile.displayName} and ${bond.partnerName} combine Western Astrology (${bond.astrologyScore}%), BaZi Element flow (${bond.baziScore}%), and Numerology (${bond.numerologyScore}%) for a ${bond.bondType.label.lowercase()} dynamic built on mutual curiosity.")
            appendLine()
            appendLine("2. Key Friction to Watch")
            val lowest = listOf(
                "Western emotional pacing" to bond.astrologyScore,
                "BaZi elemental rhythm" to bond.baziScore,
                "Numerology life priorities" to bond.numerologyScore
            ).minByOrNull { it.second }
            appendLine("Pay extra attention to ${lowest?.first ?: "communication pacing"} (${lowest?.second ?: 75}%), especially during high-stress weeks.")
            appendLine()
            appendLine("3. Communication Habits")
            appendLine("• State expectations clearly upfront before making shared commitments.")
            appendLine("• Schedule a short weekly check-in to celebrate wins before solving friction points.")
        }
    }

    fun generateDream(
        dreamText: String,
        moodTag: String,
        bundle: HolisticChartBundle,
        language: AiLanguage = AiLanguage.EN
    ): String {
        val lower = dreamText.lowercase()
        if (language == AiLanguage.VI) {
            return buildString {
                appendLine("1. Biểu Tượng Tiềm Thức (Cảm xúc: $moodTag)")
                appendLine("• Giấc mơ này phản ánh cách tiềm thức sắp xếp những chuyển biến gần đây thành tín hiệu trực giác rõ ràng hơn.")
                appendLine()
                appendLine("2. Liên Hệ Bản Đồ Cá Nhân")
                appendLine("Với Mặt Trăng ${bundle.astrology.moon.sign.displayName} và Nhật Chủ ${bundle.bazi.dayMaster.viName} ${bundle.bazi.dayMaster.element.viLabel}, hãy giữ cân bằng qua hành ${bundle.bazi.balancingElement.viLabel} (${bundle.bazi.balancingElement.luckyColor}).")
                appendLine()
                appendLine("3. Câu Hỏi Chiêm Nghiệm")
                appendLine("Hôm nay, cảm xúc nào từ giấc mơ mang sắc thái $moodTag này xứng đáng được bạn dành 10 phút viết xuống hoặc trò chuyện thẳng thắn?")
            }
        }
        val motifs = buildList {
            if (lower.contains("water") || lower.contains("ocean") || lower.contains("river") || lower.contains("rain")) {
                add("Water / Ocean — Jungian mirror of emotional depth and your subconscious flow")
            }
            if (lower.contains("fly") || lower.contains("sky") || lower.contains("bird") || lower.contains("float")) {
                add("Flight / Elevation — desire for perspective, creative autonomy, and breaking limits")
            }
            if (lower.contains("fall") || lower.contains("slip") || lower.contains("drop")) {
                add("Falling — recalibrating control where life feels overextended")
            }
            if (lower.contains("chase") || lower.contains("run") || lower.contains("escape")) {
                add("Pursuit — an unaddressed decision or boundary asking for calm daylight focus")
            }
            if (lower.contains("house") || lower.contains("room") || lower.contains("door") || lower.contains("stairs")) {
                add("Architecture / Rooms — evolving chambers of identity and new opportunities")
            }
            if (lower.contains("light") || lower.contains("sun") || lower.contains("moon") || lower.contains("star")) {
                add("Celestial Light — emerging clarity and intuitive synthesis")
            }
            if (lower.contains("snake") || lower.contains("dragon") || lower.contains("animal")) {
                add("Living Archetype — instinctual transformation and vitality in Eastern folklore")
            }
        }.ifEmpty {
            listOf("Personal Threshold Symbol — your subconscious sorting recent transitions into usable meaning")
        }

        return buildString {
            appendLine("1. Jungian & Folklore Archetypes ($moodTag mood)")
            motifs.forEach { appendLine("• $it") }
            appendLine()
            appendLine("2. Connection to Your Chart")
            appendLine("With your ${bundle.astrology.moon.sign.displayName} Moon and ${bundle.bazi.dayMaster.name} ${bundle.bazi.dayMaster.element.label} Day Master, this dream invites grounding through your ${bundle.bazi.balancingElement.label} element (${bundle.bazi.balancingElement.luckyColor}).")
            appendLine()
            appendLine("3. Waking Reflection Prompt")
            appendLine("Ask yourself today: what one feeling from this $moodTag dream deserves a 10-minute honest conversation or journal note?")
        }
    }

    fun generateChatReply(
        userMessage: String,
        bundle: HolisticChartBundle,
        language: AiLanguage = AiLanguage.EN
    ): String {
        val lower = userMessage.lowercase()
        val sun = bundle.astrology.sun.sign.displayName
        val moon = bundle.astrology.moon.sign.displayName
        val dm = "${bundle.bazi.dayMaster.name} ${bundle.bazi.dayMaster.element.label}"
        val dmVi = "${bundle.bazi.dayMaster.viName} ${bundle.bazi.dayMaster.element.viLabel}"
        val bal = bundle.bazi.balancingElement
        val energy = bundle.dailyEnergy

        if (language == AiLanguage.VI) {
            return "Dựa trên Mặt Trời $sun, Mặt Trăng $moon, Nhật Chủ $dmVi và Ngày Cá Nhân ${bundle.numerology.personalDay}: hôm nay năng lượng đạt ${energy.overallScore}/100. Với câu hỏi \"$userMessage\", hãy ưu tiên khung giờ tập trung ${energy.deepWorkWindow} và giữ sự điềm tĩnh theo hành ${bal.viLabel} (${bal.luckyColor})."
        }

        return when {
            lower.contains("career") || lower.contains("job") || lower.contains("work") || lower.contains("money") ->
                "Looking at your $sun Sun, $dm Day Master, and Life Path ${bundle.numerology.lifePath} (${bundle.numerology.lifePathTitle}): your sharpest work window today is ${energy.deepWorkWindow} (Energy ${energy.overallScore}/100). Focus on one high-leverage deliverable and draw on ${bal.label} poise (${bal.luckyColor}) before negotiating."
            lower.contains("love") || lower.contains("partner") || lower.contains("relationship") ->
                "Your $moon Moon seeks genuine emotional resonance while your $dm BaZi pillar values steady reciprocity. Today's transit (${bundle.astrology.todayTransit.transitBody} ${bundle.astrology.todayTransit.aspectName} ${bundle.astrology.todayTransit.natalBody}) favors clear, warm listening over assumptions. Try checking the Bonds tab for a full 3-layer synastry score."
            lower.contains("lucky") || lower.contains("today") || lower.contains("energy") ->
                "Today's deterministic Energy Score is ${energy.overallScore}/100 (${energy.focusHeadline}). Day Pillar: ${energy.todayBaZiPillar.hanziPair} ${energy.todayBaZiPillar.title}. Favorable cue: ${energy.luckyColor} accents, desk facing ${bundle.bazi.luckyDirections.firstOrNull() ?: "East"}, deep focus during ${energy.deepWorkWindow}."
            else ->
                "Grounded in your $sun Sun / $moon Moon, $dm Day Master, and Personal Day ${bundle.numerology.personalDay}: approach \"$userMessage\" in two small steps—protect your ${energy.deepWorkWindow} window for clarity, and balance excess ${bundle.bazi.strongestElement.label} drive with ${bal.label} steadiness."
        }
    }

    fun generateSignatureFallback(
        telemetry: SignatureTelemetry,
        bundle: HolisticChartBundle?
    ): SignatureAnalysisResult {
        val slantBonus = when {
            telemetry.baselineSlantDeg in 3.0..12.0 -> 14
            telemetry.baselineSlantDeg > 0.0 -> 8
            else -> 0
        }
        val flowBonus = if (telemetry.averageVelocityPxPerSec in 250.0..1200.0) 10 else 5
        val score = (68 + slantBonus + flowBonus).coerceIn(52, 94)

        val openness = (70 + (telemetry.aspectRatio * 5.0).roundToInt()).coerceIn(55, 92)
        val conscientiousness = (68 + (telemetry.strokeCount * 2)).coerceIn(58, 92)
        val extraversion = (64 + (telemetry.averageVelocityPxPerSec / 45.0).roundToInt()).coerceIn(50, 90)
        val agreeableness = (72 + (if (telemetry.liftOffCount <= 4) 6 else 2)).coerceIn(56, 90)
        val stability = (70 + slantBonus / 2).coerceIn(58, 92)

        val style = when {
            telemetry.baselineSlantDeg >= 5.0 -> "Ascending Catalyst"
            telemetry.averageVelocityPxPerSec >= 650.0 -> "Decisive Executor"
            else -> "Grounded Architect"
        }

        val leaks = buildList {
            if (telemetry.baselineSlantDeg < 2.0) {
                add("Flat or descending baseline (${String.format(java.util.Locale.US, "%.1f", telemetry.baselineSlantDeg)}°)—lift the closing glide 5°–8° upward for career momentum.")
            }
            if (telemetry.liftOffCount > 6) {
                add("Frequent pen lift-offs (${telemetry.liftOffCount})—connecting 2–3 letters smoothly builds executive flow.")
            }
            if (telemetry.aspectRatio < 1.8) {
                add("Compact horizontal spread—widening your middle zone invites broader visibility and openness.")
            }
            if (isEmpty()) {
                add("Strong natural rhythm—adding a subtle horizontal anchor underline can lock in long-term stability.")
            }
        }

        val sunNote = bundle?.astrology?.sun?.sign?.displayName?.let { "paired with your $it Sun" } ?: ""
        val slantArticle = indefiniteArticle(telemetry.slantLabel)
        val styleArticle = indefiniteArticle(style)
        return SignatureAnalysisResult(
            fengShuiScore = score,
            leadershipStyle = style,
            emotionalOpenness = "Measured warmth with clear personal boundaries ($sunNote).".replace("()", "").trim(),
            opennessScore = openness,
            conscientiousnessScore = conscientiousness,
            extraversionScore = extraversion,
            agreeablenessScore = agreeableness,
            stabilityScore = stability,
            summary = "Local Graphology Reflex analyzed ${telemetry.strokeCount} strokes at ${telemetry.averageVelocityPxPerSec.roundToInt()} px/s with $slantArticle ${telemetry.slantLabel} baseline. Your pacing reflects $styleArticle $style approach with balanced forward intention.",
            energyLeaks = leaks,
            makeovers = listOf(
                SignatureMakeoverBlueprint(
                    title = "Rising Phoenix Tail",
                    fengShuiRationale = "A gentle 7° upward finale signals optimism and upward career trajectory.",
                    strokeInstruction = "Keep your first initial bold and sweep the last stroke slightly above the baseline.",
                    targetSlantDeg = 7f,
                    addUnderlineAnchor = false,
                    liftFinaleTail = true
                ),
                SignatureMakeoverBlueprint(
                    title = "Grounded Sovereign Anchor",
                    fengShuiRationale = "A clean underline beneath your signature creates a solid Earth-element foundation.",
                    strokeInstruction = "Add one brisk, uncrossed left-to-right underline beneath the core letters.",
                    targetSlantDeg = 5f,
                    addUnderlineAnchor = true,
                    liftFinaleTail = false
                ),
                SignatureMakeoverBlueprint(
                    title = "Open Horizon Flow",
                    fengShuiRationale = "Wider spacing with an ascending glide balances charisma and executive poise.",
                    strokeInstruction = "Relax grip pressure, connect middle letters smoothly, and exit upward at 9°.",
                    targetSlantDeg = 9f,
                    addUnderlineAnchor = true,
                    liftFinaleTail = true
                )
            ),
            tierUsed = AiTierUsed.LOCAL_REFLEX
        )
    }

    private fun indefiniteArticle(phrase: String): String {
        val first = phrase.trim().firstOrNull()?.lowercaseChar() ?: return "a"
        return if (first in setOf('a', 'e', 'i', 'o', 'u')) "an" else "a"
    }
}
