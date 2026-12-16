package com.ramitsuri.notificationjournal.core.utils

import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class DateTimeHelperKtTest {
    private var toFormat: String = ""

    @Test
    fun testFormatForDisplay() {
        toFormat = "2024-07-18T01:00:00"
        assertFormattedEquals("1am")

        toFormat = "2024-07-18T13:00:00"
        assertFormattedEquals("1pm")

        toFormat = "2024-07-18T23:00:00"
        assertFormattedEquals("11pm")

        toFormat = "2024-07-18T00:00:00"
        assertFormattedEquals("12am")

        toFormat = "2024-07-18T00:30:00"
        assertFormattedEquals("12:30am")

        toFormat = "2024-07-18T00:30:59"
        assertFormattedEquals("12:30am")

        toFormat = "2024-07-18T16:30:59"
        assertFormattedEquals("4:30pm")
    }

    @Test
    fun testParseLocalTime() {
        assertEquals(kotlinx.datetime.LocalTime(20, 0), parseLocalTime("20:00"))
        assertEquals(kotlinx.datetime.LocalTime(8, 30), parseLocalTime("08:30"))
        assertEquals(kotlinx.datetime.LocalTime(8, 30), parseLocalTime("8:30"))
        assertEquals(kotlinx.datetime.LocalTime(0, 0), parseLocalTime("00:00"))
        assertEquals(kotlinx.datetime.LocalTime(23, 59), parseLocalTime("23:59"))
        org.junit.Assert.assertNull(parseLocalTime("not_a_time"))
        org.junit.Assert.assertNull(parseLocalTime(""))
    }

    @Test
    fun testResolveEntryTime() {
        val fallback = LocalDateTime.parse("2026-11-06T15:00:00")

        // No target date or time -> fallback
        assertEquals(fallback, resolveEntryTime(null, null, fallback))

        // Target time only -> fallback date with target time
        assertEquals(
            LocalDateTime.parse("2026-11-06T20:00:00"),
            resolveEntryTime(null, "20:00", fallback),
        )

        // Target date only -> target date with fallback time
        assertEquals(
            LocalDateTime.parse("2026-11-05T15:00:00"),
            resolveEntryTime("2026-11-05", null, fallback),
        )

        // Both target date and time
        assertEquals(
            LocalDateTime.parse("2026-11-05T20:30:00"),
            resolveEntryTime("2026-11-05", "20:30", fallback),
        )

        // Invalid strings fallback gracefully
        assertEquals(
            fallback,
            resolveEntryTime("invalid-date", "invalid-time", fallback),
        )
    }

    @Test
    fun testReplaceTimeWithTemplate() {
        assertEquals("{{time}}", replaceTimeWithTemplate("12:45pm"))
        assertEquals("{{time}}", replaceTimeWithTemplate("6:30am"))
        assertEquals("{{time}}", replaceTimeWithTemplate("7pm"))
        assertEquals("{{time}}", replaceTimeWithTemplate("12:45PM"))
        assertEquals("{{time}}", replaceTimeWithTemplate("6:30AM"))
        assertEquals("{{time}}", replaceTimeWithTemplate("7PM"))
        assertEquals("{{time}}", replaceTimeWithTemplate("12:45 pm"))
        assertEquals("{{time}}", replaceTimeWithTemplate("6:30 am"))
        assertEquals("{{time}}", replaceTimeWithTemplate("7 pm"))

        assertEquals("Lunch at {{time}} today", replaceTimeWithTemplate("Lunch at 12:45pm today"))
        assertEquals("Woke up at {{time}}", replaceTimeWithTemplate("Woke up at 6:30am"))
        assertEquals("Dinner at {{time}} with family", replaceTimeWithTemplate("Dinner at 7pm with family"))
        assertEquals("Walk from {{time}} to {{time}}", replaceTimeWithTemplate("Walk from 6:30am to 7:15am"))

        assertEquals("Took medication", replaceTimeWithTemplate("Took medication"))
        assertEquals("I am ready for the program", replaceTimeWithTemplate("I am ready for the program"))
        assertEquals("spam filter", replaceTimeWithTemplate("spam filter"))
    }

    @Test
    fun testFormatDaySubheader() {
        val nowLocalDate = kotlinx.datetime.LocalDate(2024, 12, 11) // Wednesday

        // Relative - Today (0)
        val today =
            formatDaySubheader(
                toFormat = kotlinx.datetime.LocalDate(2024, 12, 11),
                nowLocalDate = nowLocalDate,
                monthNames = monthNames,
                dayOfWeekNames = dayOfWeekNames,
            )
        assertEquals("December 11", today.primary)
        assertEquals("Today", today.secondary)

        // Relative - Yesterday (1)
        val yesterday =
            formatDaySubheader(
                toFormat = kotlinx.datetime.LocalDate(2024, 12, 10),
                nowLocalDate = nowLocalDate,
                monthNames = monthNames,
                dayOfWeekNames = dayOfWeekNames,
            )
        assertEquals("December 10", yesterday.primary)
        assertEquals("Yesterday", yesterday.secondary)

        // Relative - Tomorrow (-1)
        val tomorrow =
            formatDaySubheader(
                toFormat = kotlinx.datetime.LocalDate(2024, 12, 12),
                nowLocalDate = nowLocalDate,
                monthNames = monthNames,
                dayOfWeekNames = dayOfWeekNames,
            )
        assertEquals("December 12", tomorrow.primary)
        assertEquals("Tomorrow", tomorrow.secondary)

        // Non-relative - same year
        val nonRelativeSameYear =
            formatDaySubheader(
                toFormat = kotlinx.datetime.LocalDate(2024, 12, 9),
                nowLocalDate = nowLocalDate,
                monthNames = monthNames,
                dayOfWeekNames = dayOfWeekNames,
            )
        assertEquals("December 9", nonRelativeSameYear.primary)
        assertEquals("Monday", nonRelativeSameYear.secondary)

        // Non-relative - different year
        val nonRelativeDiffYear =
            formatDaySubheader(
                toFormat = kotlinx.datetime.LocalDate(2023, 12, 9),
                nowLocalDate = nowLocalDate,
                monthNames = monthNames,
                dayOfWeekNames = dayOfWeekNames,
            )
        assertEquals("December 9 2023", nonRelativeDiffYear.primary)
        assertEquals("Saturday", nonRelativeDiffYear.secondary)
    }

    private val monthNames =
        listOf(
            "January",
            "February",
            "March",
            "April",
            "May",
            "June",
            "July",
            "August",
            "September",
            "October",
            "November",
            "December",
        )

    private val dayOfWeekNames =
        listOf(
            "Monday",
            "Tuesday",
            "Wednesday",
            "Thursday",
            "Friday",
            "Saturday",
            "Sunday",
        )

    private fun assertFormattedEquals(expected: String) {
        assertEquals(expected, format())
    }

    private fun String.toLocalDateTime(): LocalDateTime = LocalDateTime.parse(this)

    private fun format(): String =
        hourMinute(
            toFormat = toFormat.toLocalDateTime(),
            amString = "am",
            pmString = "pm",
        )
}
