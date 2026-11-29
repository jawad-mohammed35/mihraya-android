package com.mihraya.app.data.prayer

import com.mihraya.app.data.settings.PrayerPreferences
import com.mihraya.app.data.settings.SavedLocation
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

internal data class FastingDay(
    val date: LocalDate,
    val fajr: ZonedDateTime,
    val maghrib: ZonedDateTime,
) {
    val duration: Duration get() = Duration.between(fajr, maghrib)
}

internal data class FastingCountdown(
    val deadline: ZonedDateTime,
    val progress: Float?,
) {
    fun remaining(now: Instant): Duration = Duration.between(now, deadline.toInstant())
}

/** A snapshot covering the local midnight and any fasting interval that straddles it. */
internal class FastingWindow(private val days: List<FastingDay>) {
    fun countdown(now: Instant): FastingCountdown? {
        val active = days.firstOrNull { now >= it.fajr.toInstant() && now < it.maghrib.toInstant() }
        if (active != null) {
            val elapsed = Duration.between(active.fajr.toInstant(), now)
            val progress = (elapsed.toMillis().toDouble() / active.duration.toMillis()).toFloat()
            return FastingCountdown(active.maghrib, progress.coerceIn(0f, 1f))
        }
        val nextFajr = days.map { it.fajr }.filter { it.toInstant() > now }.minByOrNull { it.toInstant() }
        return nextFajr?.let { FastingCountdown(it, progress = null) }
    }
}

internal fun PrayerCalculator.fastingDay(
    location: SavedLocation,
    preferences: PrayerPreferences,
    date: LocalDate,
): FastingDay? {
    if (location.latitude !in -90.0..90.0 || location.longitude !in -180.0..180.0) return null
    val zone = runCatching { ZoneId.of(location.timeZone) }.getOrNull() ?: return null
    if (date.atStartOfDay(zone).toLocalDate() != date) return null
    val prayers = day(location, preferences, date) ?: return null
    // The solar calculation uses a UTC date. Across the date line, anchor it to local noon.
    val difference = date.toEpochDay() - prayers.dhuhr.toLocalDate().toEpochDay()
    val localDay = if (difference == 0L) prayers else day(location, preferences, date.plusDays(difference)) ?: return null
    if (localDay.dhuhr.toLocalDate() != date || !localDay.fajr.isBefore(localDay.maghrib)) return null
    return FastingDay(date, localDay.fajr, localDay.maghrib)
}
