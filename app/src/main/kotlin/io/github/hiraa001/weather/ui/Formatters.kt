package io.github.hiraa001.weather.ui

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

// Small pure functions so the composables stay about layout, and so they can be unit tested.

private val HOUR = DateTimeFormatter.ofPattern("HH:mm")
private val DAY_AND_TIME = DateTimeFormatter.ofPattern("d MMM, HH:mm")

/** "2026-12-08T14:00" -> "14:00" */
fun formatHour(isoLocalDateTime: String): String =
    runCatching { LocalDateTime.parse(isoLocalDateTime).format(HOUR) }.getOrDefault(isoLocalDateTime)

/** "2026-12-09" -> "Wed" (short weekday in the device language). */
fun formatWeekday(isoDate: String, locale: Locale = Locale.getDefault()): String =
    runCatching { LocalDate.parse(isoDate).dayOfWeek.getDisplayName(TextStyle.SHORT, locale) }.getOrDefault(isoDate)

/** When the data was fetched, in the phone's time zone: "14:05" today, else "7 Dec, 14:05". */
fun formatFetchedAt(
    epochMillis: Long,
    zone: ZoneId = ZoneId.systemDefault(),
    now: Instant = Instant.now(),
): String {
    val fetched = Instant.ofEpochMilli(epochMillis).atZone(zone)
    val today = now.atZone(zone).toLocalDate()
    return if (fetched.toLocalDate() == today) fetched.format(HOUR) else fetched.format(DAY_AND_TIME)
}
