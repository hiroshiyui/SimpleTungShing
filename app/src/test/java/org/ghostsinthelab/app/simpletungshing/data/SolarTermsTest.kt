package org.ghostsinthelab.app.simpletungshing.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/**
 * [SolarTerms] against published dates for every year of the dataset. A few terms fall
 * within minutes of midnight, where a slightly coarse solar longitude names the wrong day.
 */
class SolarTermsTest {
    /**
     * Day of the month of each term, 小寒 to 冬至, two per month from January. From the
     * Hong Kong Observatory's calendar conversion tables, whose UTC+8 matches Taiwan time:
     * https://www.hko.gov.hk/tc/gts/time/conversion.htm
     */
    private val published = mapOf(
        2022 to "5 20 4 19 5 20 5 20 5 21 6 21 7 23 7 23 7 23 8 23 7 22 7 22",
        2023 to "5 20 4 19 6 21 5 20 6 21 6 21 7 23 8 23 8 23 8 24 8 22 7 22",
        2024 to "6 20 4 19 5 20 4 19 5 20 5 21 6 22 7 22 7 22 8 23 7 22 6 21",
        2025 to "5 20 3 18 5 20 4 20 5 21 5 21 7 22 7 23 7 23 8 23 7 22 7 21",
        2026 to "5 20 4 18 5 20 5 20 5 21 5 21 7 23 7 23 7 23 8 23 7 22 7 22",
        2027 to "5 20 4 19 6 21 5 20 6 21 6 21 7 23 8 23 8 23 8 23 7 22 7 22",
        2028 to "6 20 4 19 5 20 4 19 5 20 5 21 6 22 7 22 7 22 8 23 7 22 6 21",
        2029 to "5 20 3 18 5 20 4 20 5 21 5 21 7 22 7 23 7 23 8 23 7 22 7 21",
        2030 to "5 20 4 18 5 20 5 20 5 21 5 21 7 23 7 23 7 23 8 23 7 22 7 22",
        2031 to "5 20 4 19 6 21 5 20 6 21 6 21 7 23 8 23 8 23 8 23 7 22 7 22",
        2032 to "6 20 4 19 5 20 4 19 5 20 5 21 6 22 7 22 7 22 8 23 7 22 6 21",
        2033 to "5 20 3 18 5 20 4 20 5 21 5 21 7 22 7 23 7 23 8 23 7 22 7 21",
        2034 to "5 20 4 18 5 20 5 20 5 21 5 21 7 23 7 23 7 23 8 23 7 22 7 22",
        2035 to "5 20 4 19 6 21 5 20 5 21 6 21 7 23 7 23 8 23 8 23 7 22 7 22",
        2036 to "6 20 4 19 5 20 4 19 5 20 5 21 6 22 7 22 7 22 8 23 7 22 6 21",
        2037 to "5 20 3 18 5 20 4 20 5 21 5 21 7 22 7 23 7 23 8 23 7 22 7 21",
        2038 to "5 20 4 18 5 20 5 20 5 21 5 21 7 23 7 23 7 23 8 23 7 22 7 22",
        2039 to "5 20 4 19 6 21 5 20 5 21 6 21 7 23 7 23 8 23 8 23 7 22 7 22",
        2040 to "6 20 4 19 5 20 4 19 5 20 5 21 6 22 7 22 7 22 8 23 7 22 6 21",
        2041 to "5 20 3 18 5 20 4 20 5 20 5 21 7 22 7 23 7 22 8 23 7 22 7 21",
        2042 to "5 20 4 18 5 20 4 20 5 21 5 21 7 23 7 23 7 23 8 23 7 22 7 22",
        2043 to "5 20 4 19 6 21 5 20 5 21 6 21 7 23 7 23 8 23 8 23 7 22 7 22",
        2044 to "6 20 4 19 5 20 4 19 5 20 5 21 6 22 7 22 7 22 7 23 7 22 6 21",
        2045 to "5 20 3 18 5 20 4 19 5 20 5 21 7 22 7 23 7 22 8 23 7 22 7 21",
        2046 to "5 20 4 18 5 20 4 20 5 21 5 21 7 22 7 23 7 23 8 23 7 22 7 22",
        2047 to "5 20 4 19 6 21 5 20 5 21 6 21 7 23 7 23 8 23 8 23 7 22 7 22",
        2048 to "6 20 4 19 5 20 4 19 5 20 5 20 6 22 7 22 7 22 7 23 7 21 6 21",
        2049 to "5 19 3 18 5 20 4 19 5 20 5 21 6 22 7 22 7 22 8 23 7 22 7 21",
        2050 to "5 20 3 18 5 20 4 20 5 21 5 21 7 22 7 23 7 23 8 23 7 22 7 22",
    )

    private val names = listOf(
        "小寒", "大寒", "立春", "雨水", "驚蟄", "春分", "清明", "穀雨", "立夏", "小滿", "芒種", "夏至",
        "小暑", "大暑", "立秋", "處暑", "白露", "秋分", "寒露", "霜降", "立冬", "小雪", "大雪", "冬至",
    )

    /** Every term of 2022 to 2050 lands on its published day. */
    @Test
    fun matchesPublishedDates() {
        val expected = published.flatMap { (year, days) ->
            days.split(" ").mapIndexed { i, day -> "${LocalDate.of(year, i / 2 + 1, day.toInt())} ${names[i]}" }
        }
        val actual = published.keys.flatMap { year ->
            generateSequence(LocalDate.of(year, 1, 1)) { it.plusDays(1) }
                .takeWhile { it.year == year }
                .mapNotNull { date -> SolarTerms.termOn(date)?.let { "$date $it" } }
        }
        assertEquals(29 * 24, expected.size)
        assertEquals(emptyList<String>(), expected - actual.toSet())
        assertEquals(expected.size, actual.size)
    }

    /** Terms minutes after midnight, once computed a day early; the 月建 must switch with them. */
    @Test
    fun termsJustAfterMidnight() {
        assertEquals(LocalDate.of(2045, 7, 7), SolarTerms.dateOf(2045, 105.0)) // 小暑, 00:08
        assertEquals(6, SolarTerms.monthBranch(LocalDate.of(2045, 7, 6))) // still 午
        assertEquals(7, SolarTerms.monthBranch(LocalDate.of(2045, 7, 7))) // 未
        assertEquals(LocalDate.of(2047, 3, 6), SolarTerms.dateOf(2047, 345.0)) // 驚蟄, 00:05
        assertEquals(2, SolarTerms.monthBranch(LocalDate.of(2047, 3, 5))) // still 寅
        assertEquals(3, SolarTerms.monthBranch(LocalDate.of(2047, 3, 6))) // 卯
    }
}
