package com.example.domain.engine

import kotlin.random.Random

data class TarotCard(
    val number: Int,
    val roman: String,
    val name: String,
    val astrologyRef: String,
    val uprightKeywords: String,
    val reversedKeywords: String
)

data class DrawnTarotCard(
    val position: String,
    val card: TarotCard,
    val reversed: Boolean
)

data class IChingHexagram(
    val number: Int,
    val unicode: String,
    val name: String,
    val viName: String,
    val essence: String
)

data class IChingCastResult(
    val lines: List<Int>, // 6 lines from bottom (0) to top (5): 6=Old Yin, 7=Young Yang, 8=Young Yin, 9=Old Yang
    val primaryHexagram: IChingHexagram,
    val relatingHexagram: IChingHexagram?,
    val changingLineIndices: List<Int> // 1-based line numbers
)

object OracleCatalog {

    val majorArcana: List<TarotCard> = listOf(
        TarotCard(0, "0", "The Fool", "Uranus · Air", "Beginnings, leap of faith, open curiosity", "Hesitation, recklessness, ignoring signals"),
        TarotCard(1, "I", "The Magician", "Mercury · Air", "Resourcefulness, clear will, mastery", "Scattered focus, untapped potential"),
        TarotCard(2, "II", "The High Priestess", "Moon · Water", "Intuition, hidden knowledge, stillness", "Second-guessing, surface noise"),
        TarotCard(3, "III", "The Empress", "Venus · Earth", "Abundance, creativity, organic growth", "Creative block, overextending energy"),
        TarotCard(4, "IV", "The Emperor", "Aries · Fire", "Structure, authority, clear boundaries", "Rigidity, control friction"),
        TarotCard(5, "V", "The Hierophant", "Taurus · Earth", "Tradition, mentorship, principled alignment", "Challenging convention, independent path"),
        TarotCard(6, "VI", "The Lovers", "Gemini · Air", "Values alignment, conscious choice, resonance", "Indecision, competing priorities"),
        TarotCard(7, "VII", "The Chariot", "Cancer · Water", "Focused momentum, determination, victory", "Loss of traction, forcing speed"),
        TarotCard(8, "VIII", "Strength", "Leo · Fire", "Quiet courage, composure, compassionate mastery", "Self-doubt, reactive tension"),
        TarotCard(9, "IX", "The Hermit", "Virgo · Earth", "Solitude, discernment, inner lantern", "Isolation, over-analysis"),
        TarotCard(10, "X", "Wheel of Fortune", "Jupiter · Fire", "Turning point, timing, cyclical expansion", "Resisting change, temporary delay"),
        TarotCard(11, "XI", "Justice", "Libra · Air", "Clarity, fair exchange, objective truth", "Unbalanced terms, avoiding accountability"),
        TarotCard(12, "XII", "The Hanged Man", "Neptune · Water", "Fresh perspective, strategic pause, surrender", "Stalling, clinging to old frames"),
        TarotCard(13, "XIII", "Death", "Scorpio · Water", "Clean closure, metamorphosis, renewal", "Prolonging what has ended"),
        TarotCard(14, "XIV", "Temperance", "Sagittarius · Fire", "Alchemy, pacing, calm synthesis", "Imbalance, extremes, impatience"),
        TarotCard(15, "XV", "The Devil", "Capricorn · Earth", "Ambition, attachment awareness, shadow power", "Reclaiming freedom, breaking habits"),
        TarotCard(16, "XVI", "The Tower", "Mars · Fire", "Sudden breakthrough, truth revealed, reset", "Postponed shake-up, rebuilding steadily"),
        TarotCard(17, "XVII", "The Star", "Aquarius · Air", "Hope, quiet renewal, guiding vision", "Fatigue, rekindling trust"),
        TarotCard(18, "XVIII", "The Moon", "Pisces · Water", "Subconscious dreams, nuance, navigating fog", "Clarity emerging, dispelling illusion"),
        TarotCard(19, "XIX", "The Sun", "Sun · Fire", "Vitality, radiance, unambiguous success", "Delayed recognition, dimming your light"),
        TarotCard(20, "XX", "Judgement", "Pluto · Fire", "Calling, awakening, decisive elevation", "Self-criticism, hesitating to answer"),
        TarotCard(21, "XXI", "The World", "Saturn · Earth", "Completion, wholeness, mastery achieved", "Final loose ends before graduation")
    )

    fun drawThreeCardSpread(random: Random = Random.Default): List<DrawnTarotCard> {
        val picked = majorArcana.shuffled(random).take(3)
        val positions = listOf("Situation", "Hidden Challenge", "Actionable Guidance")
        return picked.mapIndexed { idx, card ->
            DrawnTarotCard(
                position = positions[idx],
                card = card,
                reversed = random.nextFloat() < 0.28f
            )
        }
    }

    // Trigram binary encoding (bottom to top, yang=1, yin=0):
    // 7=Heaven(111), 0=Earth(000), 1=Thunder(001), 2=Water(010), 4=Mountain(100), 6=Wind(110), 5=Fire(101), 3=Lake(011)
    private val kingWenMatrix: Array<IntArray> = arrayOf(
        // lower \ upper: 0(Earth) 1(Thun) 2(Wat) 3(Lake) 4(Mtn) 5(Fire) 6(Wind) 7(Heav)
        intArrayOf(2, 16, 8, 45, 23, 35, 20, 12),   // 0 Earth
        intArrayOf(24, 51, 3, 17, 27, 21, 42, 25),  // 1 Thunder
        intArrayOf(7, 40, 29, 47, 4, 64, 59, 6),    // 2 Water
        intArrayOf(19, 54, 60, 58, 41, 38, 61, 10), // 3 Lake
        intArrayOf(15, 62, 39, 31, 52, 56, 53, 33), // 4 Mountain
        intArrayOf(36, 55, 63, 49, 22, 30, 37, 13), // 5 Fire
        intArrayOf(46, 32, 48, 28, 18, 50, 57, 44), // 6 Wind
        intArrayOf(11, 34, 5, 43, 26, 14, 9, 1)     // 7 Heaven
    )

    private val hexagramInfo: Map<Int, Triple<String, String, String>> = mapOf(
        1 to Triple("The Creative", "Thuần Càn", "Pure initiative, clarity of purpose, and steady ascent."),
        2 to Triple("The Receptive", "Thuần Khôn", "Grounded receptivity, patience, and quiet strength."),
        3 to Triple("Difficulty at the Beginning", "Thủy Lôi Truân", "Early friction that rewards structure and persistence."),
        4 to Triple("Youthful Folly", "Sơn Thủy Mông", "Beginner's mind—ask wise questions and stay teachable."),
        5 to Triple("Waiting", "Thủy Thiên Nhu", "Strategic timing; nourish readiness before moving."),
        6 to Triple("Conflict", "Thiên Thủy Tụng", "Seek fair mediation rather than forcing a win."),
        7 to Triple("The Army", "Địa Thủy Sư", "Disciplined leadership and unified execution."),
        8 to Triple("Holding Together", "Thủy Địa Tỷ", "Authentic alliance built on shared commitment."),
        9 to Triple("Small Taming", "Phong Thiên Tiểu Súc", "Refine details gently while momentum builds."),
        10 to Triple("Treading", "Thiên Trạch Lý", "Move with poised diplomacy around powerful forces."),
        11 to Triple("Peace", "Địa Thiên Thái", "Rare harmony—bridge opposing sides and plant boldly."),
        12 to Triple("Standstill", "Thiên Địa Bĩ", "Conserve resources and build inner value during pause."),
        13 to Triple("Fellowship", "Thiên Hỏa Đồng Nhân", "Open collaboration beyond narrow circles."),
        14 to Triple("Great Possession", "Hỏa Thiên Đại Hữu", "Abundance sustained by humility and clear ethics."),
        15 to Triple("Modesty", "Địa Sơn Khiêm", "Quiet competence carries farther than display."),
        16 to Triple("Enthusiasm", "Lôi Địa Dự", "Harness inspiration with grounded preparation."),
        17 to Triple("Following", "Trạch Lôi Tùy", "Adapt smoothly to the natural current of timing."),
        18 to Triple("Work on the Decayed", "Sơn Phong Cổ", "Repair root patterns to unlock fresh vitality."),
        19 to Triple("Approach", "Địa Trạch Lâm", "Rising opportunity—step forward with generosity."),
        20 to Triple("Contemplation", "Phong Địa Quan", "Step back to observe the whole pattern clearly."),
        21 to Triple("Biting Through", "Hỏa Lôi Phệ Hạp", "Resolve ambiguity with clear, fair decisiveness."),
        22 to Triple("Grace", "Sơn Hỏa Bí", "Polish form and presentation without losing substance."),
        23 to Triple("Splitting Apart", "Sơn Địa Bác", "Let obsolete structures fall away gracefully."),
        24 to Triple("Return", "Địa Lôi Phục", "A quiet turning point—fresh energy returns."),
        25 to Triple("Innocence", "Thiên Lôi Vô Vọng", "Act cleanly without hidden agendas."),
        26 to Triple("Great Taming", "Sơn Thiên Đại Súc", "Accumulate mastery before crossing the great water."),
        27 to Triple("Nourishment", "Sơn Lôi Di", "Watch what feeds your mind, words, and energy."),
        28 to Triple("Great Preponderance", "Trạch Phong Đại Quá", "High pressure calls for a decisive structural shift."),
        29 to Triple("The Abysmal", "Thuần Khảm", "Move like water—stay sincere and steady through depth."),
        30 to Triple("The Clinging", "Thuần Ly", "Clarity and luminous focus sustain your vision."),
        31 to Triple("Influence", "Trạch Sơn Hàm", "Mutual resonance works through openness, not force."),
        32 to Triple("Duration", "Lôi Phong Hằng", "Consistency compounds into lasting mastery."),
        33 to Triple("Retreat", "Thiên Sơn Độn", "Tactical withdrawal preserves strength and leverage."),
        34 to Triple("Great Power", "Lôi Thiên Đại Tráng", "Channel strength through restraint and integrity."),
        35 to Triple("Progress", "Hỏa Địa Tấn", "Steady visibility and recognition rising like dawn."),
        36 to Triple("Darkening of the Light", "Địa Hỏa Minh Di", "Protect your inner clarity in noisy environments."),
        37 to Triple("The Family", "Phong Hỏa Gia Nhân", "Inner order and clear roles create outer harmony."),
        38 to Triple("Opposition", "Hỏa Trạch Khuê", "Respect differences while finding small common ground."),
        39 to Triple("Obstruction", "Thủy Sơn Kiển", "Pause, seek counsel, and turn inward to refine strategy."),
        40 to Triple("Deliverance", "Lôi Thủy Giải", "Tension releases—act cleanly on the opening."),
        41 to Triple("Decrease", "Sơn Trạch Tổn", "Simplify the non-essential to fortify what matters."),
        42 to Triple("Increase", "Phong Lôi Ích", "Favorable tailwinds—invest in bold growth."),
        43 to Triple("Breakthrough", "Trạch Thiên Quải", "Speak truth calmly and resolve lingering hesitation."),
        44 to Triple("Coming to Meet", "Thiên Phong Cấu", "Stay grounded when unexpected temptations appear."),
        45 to Triple("Gathering Together", "Trạch Địa Tụy", "Unite people around a worthy shared center."),
        46 to Triple("Pushing Upward", "Địa Phong Thăng", "Step-by-step ascent backed by trusted mentors."),
        47 to Triple("Oppression", "Trạch Thủy Khốn", "Quiet resilience transforms constraint into depth."),
        48 to Triple("The Well", "Thủy Phong Tỉnh", "Return to timeless skills and renewable sources."),
        49 to Triple("Revolution", "Trạch Hỏa Cách", "When the time is ripe, commit to full renewal."),
        50 to Triple("The Cauldron", "Hỏa Phong Đỉnh", "Alchemize talent and vision into lasting culture."),
        51 to Triple("The Arousing", "Thuần Chấn", "A sudden spark awakens clarity and poise."),
        52 to Triple("Keeping Still", "Thuần Cấn", "Stillness of mind reveals the exact right action."),
        53 to Triple("Development", "Phong Sơn Tiệm", "Gradual, organic progress endures longest."),
        54 to Triple("The Marrying Maiden", "Lôi Trạch Quy Muội", "Know your boundaries before entering secondary roles."),
        55 to Triple("Abundance", "Lôi Hỏa Phong", "Peak brilliance—act decisively while the sun is high."),
        56 to Triple("The Wanderer", "Hỏa Sơn Lữ", "Travel lightly, stay courteous, and observe keenly."),
        57 to Triple("The Gentle", "Thuần Tốn", "Gentle, persistent influence reshapes stone."),
        58 to Triple("The Joyous", "Thuần Đoài", "Warm dialogue and shared joy open doors."),
        59 to Triple("Dispersion", "Phong Thủy Hoán", "Dissolve rigid walls to restore creative flow."),
        60 to Triple("Limitation", "Thủy Trạch Tiết", "Healthy structure creates sustainable freedom."),
        61 to Triple("Inner Truth", "Phong Trạch Trung Phu", "Sincerity bridges distance and earns deep trust."),
        62 to Triple("Small Exceeding", "Lôi Sơn Tiểu Quá", "Honor humble details rather than chasing grand gestures."),
        63 to Triple("After Completion", "Thủy Hỏa Ký Tế", "Guard success with attentive maintenance."),
        64 to Triple("Before Completion", "Hỏa Thủy Vị Tế", "Almost across—stay alert through the final step.")
    )

    fun hexagramFromBits(bits: List<Int>): IChingHexagram {
        val lower = bits[0] + (bits[1] shl 1) + (bits[2] shl 2)
        val upper = bits[3] + (bits[4] shl 1) + (bits[5] shl 2)
        val number = kingWenMatrix[lower][upper]
        val unicodeChar = (0x4DC0 + (number - 1)).toChar().toString()
        val info = hexagramInfo[number] ?: Triple("Hexagram $number", "Quẻ $number", "Contemplate timing and balance.")
        return IChingHexagram(number, unicodeChar, info.first, info.second, info.third)
    }

    fun tossThreeCoins(random: Random = Random.Default): Int {
        // Heads = 3, Tails = 2 -> sum is 6, 7, 8, or 9
        var sum = 0
        repeat(3) { sum += if (random.nextBoolean()) 3 else 2 }
        return sum
    }

    fun buildCastResult(lines: List<Int>): IChingCastResult {
        val safeLines = if (lines.size == 6) lines else List(6) { 7 }
        val primaryBits = safeLines.map { if (it == 7 || it == 9) 1 else 0 }
        val changingIndices = safeLines.mapIndexedNotNull { idx, value ->
            if (value == 6 || value == 9) idx + 1 else null
        }
        val primary = hexagramFromBits(primaryBits)
        val relating = if (changingIndices.isNotEmpty()) {
            val transformedBits = safeLines.map {
                when (it) {
                    6 -> 1
                    9 -> 0
                    7 -> 1
                    else -> 0
                }
            }
            hexagramFromBits(transformedBits)
        } else null

        return IChingCastResult(
            lines = safeLines,
            primaryHexagram = primary,
            relatingHexagram = relating,
            changingLineIndices = changingIndices
        )
    }
}
