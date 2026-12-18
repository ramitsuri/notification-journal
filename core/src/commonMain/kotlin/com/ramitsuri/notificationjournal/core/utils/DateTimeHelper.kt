package com.ramitsuri.notificationjournal.core.utils

import androidx.compose.runtime.Composable
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.format
import kotlinx.datetime.format.DayOfWeekNames
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.Padding
import kotlinx.datetime.format.char
import kotlinx.datetime.number
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import notificationjournal.core.generated.resources.Res
import notificationjournal.core.generated.resources.am
import notificationjournal.core.generated.resources.day_of_week_names
import notificationjournal.core.generated.resources.month_names
import notificationjournal.core.generated.resources.month_names_short
import notificationjournal.core.generated.resources.pm
import notificationjournal.core.generated.resources.today
import notificationjournal.core.generated.resources.tomorrow
import notificationjournal.core.generated.resources.yesterday
import org.jetbrains.compose.resources.getStringArray
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

// 4:45pm, 4pm
fun hourMinute(
    toFormat: LocalDateTime,
    amString: String,
    pmString: String,
): String {
    val minute = toFormat.minute
    val format =
        LocalDateTime.Format {
            amPmHour(padding = Padding.NONE)
            if (minute != 0) {
                char(':')
                minute()
            }
            amPmMarker(am = amString, pm = pmString)
        }
    return toFormat.format(format)
}

private val TIME_FORMAT_REGEX =
    Regex("""\b(1[0-2]|0?[1-9])(?::([0-5]\d))?(?::[0-5]\d)?\s*(am|pm)\b""", RegexOption.IGNORE_CASE)

fun replaceTimeWithTemplate(text: String): String = text.replace(TIME_FORMAT_REGEX, Constants.TEMPLATED_TIME)

fun formatTimeForLogs(
    toFormat: Instant,
    timeZone: TimeZone,
    amString: String,
    pmString: String,
): String {
    val localDateTime = toFormat.toLocalDateTime(timeZone)
    val format =
        LocalDateTime.Format {
            amPmHour(padding = Padding.NONE)
            char(':')
            minute()
            char(':')
            second()
            char('.')
            secondFraction(maxLength = 3)
            char(' ')
            amPmMarker(am = amString, pm = pmString)
        }
    return localDateTime.format(format)
}

@Composable
fun monthDayHourMinute(
    toFormat: LocalDateTime,
    monthNames: List<String> = stringArrayResource(Res.array.month_names_short),
    amString: String = stringResource(Res.string.am),
    pmString: String = stringResource(Res.string.pm),
): String {
    val minute = toFormat.minute
    val format =
        LocalDateTime.Format {
            monthName(MonthNames(monthNames))
            char(' ')
            dayOfMonth()
            char(',')
            char(' ')
            amPmHour(padding = Padding.NONE)
            if (minute != 0) {
                char(':')
                minute()
            }
            amPmMarker(am = amString, pm = pmString)
        }
    return toFormat.format(format)
}

@Suppress("MoveVariableDeclarationIntoWhen")
@Composable
fun dayMonthDate(
    toFormat: LocalDate,
    now: Instant = Clock.System.now(),
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
    monthNames: List<String> = stringArrayResource(Res.array.month_names_short),
    dayOfWeekNames: List<String> = stringArrayResource(Res.array.day_of_week_names),
): String {
    val nowLocalDate = now.toLocalDateTime(timeZone).date
    val daysBetweenNowAndToFormat = toFormat.daysUntil(nowLocalDate)
    return when (daysBetweenNowAndToFormat) {
        0 -> {
            stringResource(Res.string.today)
        }

        1 -> {
            stringResource(Res.string.yesterday)
        }

        -1 -> {
            stringResource(Res.string.tomorrow)
        }

        else -> {
            dayOfWeek(
                toFormat = toFormat,
                dayOfWeekNames = dayOfWeekNames,
            ).plus(", ")
                .plus(
                    monthDateYear(
                        toFormat = toFormat,
                        now = now,
                        timeZone = timeZone,
                        monthNames = monthNames,
                    ),
                )
        }
    }
}

data class DateSubheader(
    val primary: String,
    val secondary: String,
)

fun monthDateYearInternal(
    toFormat: LocalDate,
    nowLocalDate: LocalDate,
    monthNames: List<String>,
): String {
    val format =
        LocalDateTime.Format {
            monthName(MonthNames(monthNames))
            char(' ')
            dayOfMonth(padding = Padding.NONE)
            if (nowLocalDate.year != toFormat.year) {
                char(' ')
                year()
            }
        }
    return toFormat
        .atTime(hour = 0, minute = 0)
        .format(format)
}

fun dayOfWeekInternal(
    toFormat: LocalDate,
    dayOfWeekNames: List<String>,
): String {
    val format =
        LocalDateTime.Format {
            dayOfWeek(DayOfWeekNames(dayOfWeekNames))
        }
    return toFormat
        .atTime(hour = 0, minute = 0)
        .format(format)
}

fun formatDaySubheader(
    toFormat: LocalDate,
    nowLocalDate: LocalDate,
    monthNames: List<String>,
    dayOfWeekNames: List<String>,
    todayString: String = "Today",
    yesterdayString: String = "Yesterday",
    tomorrowString: String = "Tomorrow",
): DateSubheader {
    val daysBetweenNowAndToFormat = toFormat.daysUntil(nowLocalDate)
    val dayOfWeekStr = dayOfWeekInternal(toFormat, dayOfWeekNames)
    val monthDateYearStr = monthDateYearInternal(toFormat, nowLocalDate, monthNames)

    val secondary =
        when (daysBetweenNowAndToFormat) {
            0 -> todayString
            1 -> yesterdayString
            -1 -> tomorrowString
            else -> dayOfWeekStr
        }

    return DateSubheader(
        primary = monthDateYearStr,
        secondary = secondary,
    )
}

@Composable
fun daySubheader(
    toFormat: LocalDate,
    now: Instant = Clock.System.now(),
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
    monthNames: List<String> = stringArrayResource(Res.array.month_names_short),
    dayOfWeekNames: List<String> = stringArrayResource(Res.array.day_of_week_names),
    todayString: String = stringResource(Res.string.today),
    yesterdayString: String = stringResource(Res.string.yesterday),
    tomorrowString: String = stringResource(Res.string.tomorrow),
): DateSubheader {
    val nowLocalDate = now.toLocalDateTime(timeZone).date
    return formatDaySubheader(
        toFormat = toFormat,
        nowLocalDate = nowLocalDate,
        monthNames = monthNames,
        dayOfWeekNames = dayOfWeekNames,
        todayString = todayString,
        yesterdayString = yesterdayString,
        tomorrowString = tomorrowString,
    )
}

@Composable
fun monthDateYear(
    toFormat: LocalDate,
    now: Instant = Clock.System.now(),
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
    monthNames: List<String> = stringArrayResource(Res.array.month_names_short),
): String {
    val nowLocalDate = now.toLocalDateTime(timeZone).date
    return monthDateYearInternal(
        toFormat = toFormat,
        nowLocalDate = nowLocalDate,
        monthNames = monthNames,
    )
}

@Composable
fun dayOfWeek(
    toFormat: LocalDate,
    dayOfWeekNames: List<String> = stringArrayResource(Res.array.day_of_week_names),
): String =
    dayOfWeekInternal(
        toFormat = toFormat,
        dayOfWeekNames = dayOfWeekNames,
    )

@Composable
fun monthShort(
    toFormat: LocalDate,
    monthNames: List<String> = stringArrayResource(Res.array.month_names_short),
): String =
    toFormat
        .atTime(hour = 0, minute = 0)
        .format(
            LocalDateTime.Format {
                monthName(MonthNames(monthNames))
            },
        )

fun dayOfMonthText(toFormat: LocalDate): String =
    toFormat
        .atTime(hour = 0, minute = 0)
        .format(
            LocalDateTime.Format {
                day(padding = Padding.NONE)
            },
        )

// 4:45pm
@Composable
fun hourMinute(
    toFormat: LocalTime,
    amString: String = stringResource(Res.string.am),
    pmString: String = stringResource(Res.string.pm),
): String {
    val format =
        LocalTime.Format {
            amPmHour(padding = Padding.NONE)
            char(':')
            minute()
            amPmMarker(am = amString, pm = pmString)
        }
    return toFormat.format(format)
}

// Saturday, November 16 2024
suspend fun dayMonthDateWithYearSuspend(toFormat: LocalDate): String {
    val monthNames = getStringArray(Res.array.month_names)
    val dayOfWeekNames = getStringArray(Res.array.day_of_week_names)
    return dayMonthDateWithYearInternal(
        toFormat = toFormat,
        monthNames = monthNames,
        dayOfWeekNames = dayOfWeekNames,
    )
}

// Saturday, November 16 2024
@Composable
fun dayMonthDateWithYear(
    toFormat: LocalDate,
    monthNames: List<String> = stringArrayResource(Res.array.month_names_short),
    dayOfWeekNames: List<String> = stringArrayResource(Res.array.day_of_week_names),
): String =
    dayMonthDateWithYearInternal(
        toFormat = toFormat,
        monthNames = monthNames,
        dayOfWeekNames = dayOfWeekNames,
    )

fun LocalDateTime.plus(duration: Duration) =
    toInstant(TimeZone.UTC)
        .plus(duration)
        .toLocalDateTime(TimeZone.UTC)

fun LocalDateTime.minus(duration: Duration) =
    toInstant(TimeZone.UTC)
        .minus(duration)
        .toLocalDateTime(TimeZone.UTC)

fun Clock.nowLocal(): LocalDateTime = now().toLocalDateTime(TimeZone.currentSystemDefault())

// Formats the date in the following format:
// 2024/12/31.md
fun LocalDate.asImportFileName() =
    buildString {
        append(year)
        append("/")
        append(String.format("%02d", month.number))
        append("/")
        append(String.format("%02d", day))
        append(".md")
    }

private fun dayMonthDateWithYearInternal(
    toFormat: LocalDate,
    monthNames: List<String>,
    dayOfWeekNames: List<String>,
): String =
    LocalDate
        .Format {
            dayOfWeek(DayOfWeekNames(dayOfWeekNames))
            char(',')
            char(' ')
            monthName(MonthNames(monthNames))
            char(' ')
            dayOfMonth()
            char(' ')
            year()
        }.format(toFormat)

fun parseLocalTime(input: String): LocalTime? =
    runCatching {
        val trimmed = input.trim()
        val formatted = if (trimmed.length == 4 && trimmed[1] == ':') "0$trimmed" else trimmed
        LocalTime.parse(formatted)
    }.getOrNull()

fun resolveEntryTime(
    targetDateStr: String?,
    targetTimeStr: String?,
    fallback: LocalDateTime,
): LocalDateTime {
    val date =
        targetDateStr?.let {
            runCatching { LocalDate.parse(it) }.getOrNull()
        } ?: fallback.date

    val time =
        targetTimeStr?.let {
            parseLocalTime(it)
        } ?: fallback.time

    return date.atTime(time)
}
