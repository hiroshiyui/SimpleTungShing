package org.ghostsinthelab.app.simpletungshing.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * App-derived solar terms (節氣): the date the sun reaches a given apparent
 * ecliptic longitude, from the largest terms of the VSOP87D series for the
 * Earth (Bretagnon & Francou 1988). Between 2022 and 2050 the computed moment
 * is within about 1.5 minutes, while no term falls closer than 4 minutes to
 * midnight, so every date is right; outside those years that is not checked.
 *
 * Dates are taken in Taiwan time, matching the CWA lunar calendar.
 */
object SolarTerms {
    const val QINGMING = 15.0 // 清明
    const val XIAZHI = 90.0 // 夏至
    const val LIQIU = 135.0 // 立秋
    const val DONGZHI = 270.0 // 冬至

    /** The 24 terms in order of longitude, 0° (春分) to 345° (驚蟄). */
    private val NAMES = listOf(
        "春分", "清明", "穀雨", "立夏", "小滿", "芒種", "夏至", "小暑", "大暑", "立秋", "處暑", "白露",
        "秋分", "寒露", "霜降", "立冬", "小雪", "大雪", "冬至", "小寒", "大寒", "立春", "雨水", "驚蟄",
    )

    private val ZONE: ZoneId = ZoneId.of("Asia/Taipei")
    private val termsByYear = ConcurrentHashMap<Int, Map<LocalDate, String>>()
    private val jieByYear = ConcurrentHashMap<Int, List<Pair<LocalDate, Int>>>()
    private const val TROPICAL_YEAR = 365.2422
    private const val MILLIS_PER_DAY = 86_400_000.0

    /** TT minus UT in days: about 70 s in the 2020s, and close enough for the years covered. */
    private const val DELTA_T_DAYS = 70 / 86_400.0

    /**
     * Terms of the Earth's heliocentric longitude in VSOP87D, as amplitude (rad), phase (rad)
     * and frequency (rad per Julian millennium). Kept are those reaching 2e-6 rad by 2050;
     * [LONGITUDE_1] is multiplied by the time.
     */
    private val LONGITUDE_0 = doubleArrayOf(
        1.75347046, 0.00000, 0.0000,
        0.03341656, 4.66926, 6283.0758,
        0.00034894, 4.62610, 12566.1517,
        0.00003418, 2.82887, 3.5231,
        0.00003497, 2.74412, 5753.3849,
        0.00003136, 3.62767, 77713.7715,
        0.00002676, 4.41808, 7860.4194,
        0.00002343, 6.13516, 3930.2097,
        0.00001273, 2.03710, 529.6910,
        0.00001324, 0.74246, 11506.7698,
        0.00000902, 2.04505, 26.2983,
        0.00001199, 1.10963, 1577.3435,
        0.00000857, 3.50849, 398.1490,
        0.00000780, 1.17883, 5223.6939,
        0.00000990, 5.23268, 5884.9268,
        0.00000753, 2.53339, 5507.5532,
        0.00000505, 4.58293, 18849.2275,
        0.00000492, 4.20507, 775.5226,
        0.00000357, 2.91954, 0.0673,
        0.00000284, 1.89869, 796.2980,
        0.00000243, 0.34481, 5486.7778,
        0.00000317, 5.84902, 11790.6291,
        0.00000271, 0.31489, 10977.0788,
        0.00000206, 4.80647, 2544.3144,
        0.00000205, 1.86948, 5573.1428,
        0.00000202, 2.45768, 6069.7768,
    )
    private val LONGITUDE_1 = doubleArrayOf(
        6283.31966747, 0.00000, 0.0000,
        0.00206059, 2.67823, 6283.0758,
        0.00004303, 2.63513, 12566.1517,
    )

    /** The name of the solar term falling on [date], if any. */
    fun termOn(date: LocalDate): String? =
        termsByYear.getOrPut(date.year) {
            NAMES.withIndex().associate { (i, name) -> dateOf(date.year, i * 15.0) to name }
        }[date]

    /**
     * The 月建 of [date], the earthly branch (0 = 子 … 11 = 亥) of the solar
     * month, which changes on each 節 (小寒 → 丑, 立春 → 寅, … 大雪 → 子),
     * starting on the day of the term itself.
     */
    fun monthBranch(date: LocalDate): Int {
        val jie = jieByYear.getOrPut(date.year) {
            // 小寒 (285°) starts 丑, then every 30° starts the next branch.
            (0 until 12).map { i -> dateOf(date.year, (285.0 + 30 * i) % 360) to (i + 1) % 12 }
        }
        return jie.lastOrNull { (day, _) -> !day.isAfter(date) }?.second ?: 0 // before 小寒: still 子月
    }

    /** The date in [year] on which the sun reaches [longitude] degrees. */
    fun dateOf(year: Int, longitude: Double): LocalDate {
        // Start from the mean position: 0° near March 20, with the early-year terms in January to March.
        val march20 = LocalDate.of(year, 3, 20).atStartOfDay(ZONE).toInstant().toEpochMilli()
        val offsetDays = (if (longitude >= 285) longitude - 360 else longitude) / 360 * TROPICAL_YEAR
        var millis = march20 + offsetDays * MILLIS_PER_DAY
        repeat(5) {
            val behind = ((longitude - sunLongitude(millis)) % 360 + 540) % 360 - 180
            millis += behind / 360 * TROPICAL_YEAR * MILLIS_PER_DAY
        }
        return Instant.ofEpochMilli(millis.toLong()).atZone(ZONE).toLocalDate()
    }

    /** The sun's apparent geocentric longitude in degrees at [epochMillis]. */
    internal fun sunLongitude(epochMillis: Double): Double {
        // Julian centuries of Terrestrial Time since J2000.0.
        val t = (epochMillis / MILLIS_PER_DAY + DELTA_T_DAYS + 2440587.5 - 2451545.0) / 36525.0
        val earth = series(LONGITUDE_0, t / 10) + series(LONGITUDE_1, t / 10) * (t / 10)
        // Nutation in longitude, in arcseconds: the moon's node, then the mean sun and moon.
        val node = 125.04452 - 1934.136261 * t
        val nutation = -17.20 * sinDeg(node) + 0.21 * sinDeg(2 * node) -
            1.32 * sinDeg(2 * (280.4665 + 36000.7698 * t)) -
            0.23 * sinDeg(2 * (218.3165 + 481267.8813 * t))
        // Aberration depends on the distance to the sun, in au.
        val distance = 1.00014 - 0.01671 * cos((357.52911 + 35999.05029 * t) * PI / 180)
        val aberration = -20.4898 / distance
        // The sun is opposite the Earth; -0.09033" moves VSOP87's frame to FK5.
        val apparent = earth * 180 / PI + 180 + (nutation + aberration - 0.09033) / 3600
        return (apparent % 360 + 360) % 360
    }

    /** Sums the amplitude, phase and frequency triples of [terms] at [tau], in Julian millennia since J2000.0. */
    private fun series(terms: DoubleArray, tau: Double): Double {
        var sum = 0.0
        for (i in terms.indices step 3) sum += terms[i] * cos(terms[i + 1] + terms[i + 2] * tau)
        return sum
    }

    private fun sinDeg(degrees: Double): Double = sin(degrees * PI / 180)
}
