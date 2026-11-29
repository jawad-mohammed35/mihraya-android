package com.mihraya.app.data.prayer

import com.mihraya.app.data.settings.PrayerPreferences
import com.mihraya.app.data.settings.SavedLocation
import org.junit.Assert.*
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class FastingTimesTest {
    private val calculator = PrayerCalculator()
    private val prayer = PrayerPreferences(method = CalcMethod.NorthAmerica)
    private val raleigh = SavedLocation(35.775, -78.6336, "Raleigh", timeZone = "America/New_York", automatic = false)
    private val date = LocalDate.of(2015, 7, 12)

    @Test fun durationUsesTheConfiguredFajrAndMaghrib() {
        val expected = checkNotNull(calculator.day(raleigh, prayer, date))
        val fasting = checkNotNull(calculator.fastingDay(raleigh, prayer, date))
        assertEquals(expected.fajr, fasting.fajr)
        assertEquals(expected.maghrib, fasting.maghrib)
        assertEquals(Duration.ofMinutes(950), fasting.duration)

        val adjusted = prayer.copy(offsets = mapOf(Salah.Fajr to 7, Salah.Maghrib to -3))
        val day = checkNotNull(calculator.fastingDay(raleigh, adjusted, date))
        assertEquals(fasting.fajr.plusMinutes(7), day.fajr)
        assertEquals(fasting.maghrib.minusMinutes(3), day.maghrib)
        assertEquals(Duration.ofMinutes(940), day.duration)
    }

    @Test fun countdownChangesAtFajrAndMaghribAndSurvivesLocalMidnight() {
        val today = checkNotNull(calculator.fastingDay(raleigh, prayer, date))
        val tomorrow = checkNotNull(calculator.fastingDay(raleigh, prayer, date.plusDays(1)))
        val window = FastingWindow(listOf(today, tomorrow))
        val fajr = today.fajr.toInstant()
        val maghrib = today.maghrib.toInstant()

        val before = checkNotNull(window.countdown(fajr.minusSeconds(30)))
        assertEquals(today.fajr, before.deadline)
        assertEquals(Duration.ofSeconds(30), before.remaining(fajr.minusSeconds(30)))
        assertNull(before.progress)
        assertEquals(0f, window.countdown(fajr)!!.progress!!, 0f)
        val midpoint = fajr.plus(today.duration.dividedBy(2))
        val during = checkNotNull(window.countdown(midpoint))
        assertEquals(today.maghrib, during.deadline)
        assertEquals(today.duration.dividedBy(2), during.remaining(midpoint))
        assertEquals(0.5f, during.progress!!, 0.0001f)
        val after = checkNotNull(window.countdown(maghrib))
        assertEquals(tomorrow.fajr, after.deadline)
        assertNull(after.progress)
        val midnight = date.plusDays(1).atStartOfDay(raleigh.zoneId).toInstant()
        assertEquals(tomorrow.fajr, window.countdown(midnight.minusSeconds(1))?.deadline)
        assertEquals(tomorrow.fajr, window.countdown(midnight)?.deadline)
    }

    @Test fun springAndFallCountdownsUseRealElapsedTime() {
        val zone = ZoneId.of("America/New_York")
        fun windowOn(date: LocalDate): FastingDay =
            FastingDay(date, date.atTime(0, 30).atZone(zone), date.atTime(10, 30).atZone(zone))
        val spring = windowOn(LocalDate.of(2026, 3, 8))
        val fall = windowOn(LocalDate.of(2026, 11, 1))
        assertEquals(Duration.ofHours(9), spring.duration)
        assertEquals(Duration.ofHours(11), fall.duration)
        for (day in listOf(spring, fall)) {
            val midpoint = day.fajr.toInstant().plus(day.duration.dividedBy(2))
            val countdown = checkNotNull(FastingWindow(listOf(day)).countdown(midpoint))
            assertEquals(day.duration.dividedBy(2), countdown.remaining(midpoint))
            assertEquals(0.5f, countdown.progress!!, 0.0001f)
        }
        val march7 = checkNotNull(calculator.fastingDay(raleigh, prayer, spring.date.minusDays(1)))
        val march8 = checkNotNull(calculator.fastingDay(raleigh, prayer, spring.date))
        val countdown = checkNotNull(FastingWindow(listOf(march7, march8)).countdown(march7.maghrib.toInstant()))
        assertEquals(ZoneOffset.ofHours(-5), march7.maghrib.offset)
        assertEquals(ZoneOffset.ofHours(-4), countdown.deadline.offset)
        assertEquals(Duration.between(march7.maghrib.toInstant(), march8.fajr.toInstant()), countdown.remaining(march7.maghrib.toInstant()))
    }

    @Test fun datesAndDeadlinesFollowTheSelectedZoneAcrossTheDateLine() {
        val instant = Instant.parse("2026-03-15T11:30:00Z")
        val apia = SavedLocation(-13.833, -171.75, "Apia", timeZone = "Pacific/Apia", automatic = false)
        val apiaDate = instant.atZone(apia.zoneId).toLocalDate()
        assertEquals(LocalDate.of(2026, 3, 16), apiaDate)
        assertEquals(LocalDate.of(2026, 3, 15), instant.atZone(raleigh.zoneId).toLocalDate())
        val day = checkNotNull(calculator.fastingDay(apia, prayer, apiaDate))
        assertEquals(apiaDate, day.fajr.toLocalDate())
        assertEquals(apiaDate, day.maghrib.toLocalDate())
        assertEquals(ZoneOffset.ofHours(13), day.fajr.offset)
        assertEquals(day.fajr, FastingWindow(listOf(day)).countdown(instant)?.deadline)
        assertNull(calculator.fastingDay(apia, prayer, LocalDate.of(2011, 12, 30)))
    }

    @Test fun midnightWithinAPrayertimeIntervalKeepsTheSameCountdown() {
        val date = LocalDate.of(2026, 6, 15)
        val zone = ZoneOffset.UTC
        val day = FastingDay(date, date.atTime(3, 0).atZone(zone), date.plusDays(1).atTime(0, 30).atZone(zone))
        val midnight = date.plusDays(1).atStartOfDay(zone).toInstant()
        val countdown = checkNotNull(FastingWindow(listOf(day)).countdown(midnight))
        assertEquals(Duration.ofMinutes(30), countdown.remaining(midnight))
        assertTrue(countdown.progress!! > 0.95f)
    }

    @Test fun missingOrInvalidCalculationNeverProducesAPrecautionaryTime() {
        assertNull(calculator.fastingDay(raleigh.copy(timeZone = "invalid"), prayer, date))
        assertNull(calculator.fastingDay(raleigh.copy(latitude = Double.NaN), prayer, date))
        val tromso = SavedLocation(69.6492, 18.9553, "Tromsø", timeZone = "Europe/Oslo", automatic = false)
        assertNull(calculator.fastingDay(tromso, prayer, LocalDate.of(2026, 6, 21)))
        assertNull(FastingWindow(emptyList()).countdown(Instant.EPOCH))
    }
}
