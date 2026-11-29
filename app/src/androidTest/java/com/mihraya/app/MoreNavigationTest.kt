package com.mihraya.app.feature.more

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.mihraya.app.MainActivity
import com.mihraya.app.MihrayaApp
import com.mihraya.app.core.util.TimeFormat
import com.mihraya.app.data.location.fastingKey
import com.mihraya.app.data.prayer.fastingDay
import com.mihraya.app.data.settings.SavedLocation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

/** Exercises actual typed navigation, rather than only screen callbacks. Debug app only. */
class MoreNavigationTest {
    @get:Rule val compose = createEmptyComposeRule()
    @Test fun homeMoreCalculatorNamesLearnAndHadithNavigateWithoutChangingSettings() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val app = context.applicationContext as MihrayaApp
        val before = runBlocking { app.container.settings.current() }
        val lastRead = app.container.hadith.preferences.value.lastRead
        val expected = before.copy(onboardingDone = true, autoLocation = false, haptics = false)
        runBlocking { app.container.settings.update { expected } }
        try {
            ActivityScenario.launch(MainActivity::class.java).use {
                compose.waitUntil(15000) { compose.onAllNodesWithContentDescription("More and settings").fetchSemanticsNodes().isNotEmpty() }
                compose.onNodeWithContentDescription("More and settings").performClick()
                compose.onNodeWithText("Zakat Calculator").performClick()
                compose.onNodeWithText("Your annual estimate").assertExists()
                compose.onNodeWithContentDescription("Back").performClick()
                compose.onNodeWithText("99 Names of Allah").performClick()
                compose.onNodeWithText("Learn").performClick()
                compose.onNodeWithText("Customize your session").assertExists()
                compose.onNodeWithContentDescription("Back").performClick()
                compose.onNodeWithText("Learn").assertExists()
                compose.onNodeWithContentDescription("Back").performClick()
                compose.onNodeWithText("More", substring = false).assertExists()
                compose.onNodeWithContentDescription("Back").performClick()
                compose.onNodeWithContentDescription("More and settings").assertExists()
                compose.onNodeWithText("Hadith").performClick()
                compose.onNodeWithText("Random Hadith").assertExists()
                compose.onNodeWithText("Read, reflect, and keep your place").assertDoesNotExist()
                compose.waitUntil(15000) { compose.onAllNodesWithText("7,276 Hadith").fetchSemanticsNodes().isNotEmpty() }
                compose.onNodeWithText("7,276 Hadith").assertIsDisplayed()
                compose.onAllNodesWithText("Available offline", substring = true).assertCountEquals(0)
                compose.onNode(hasScrollAction()).performScrollToNode(hasText("An-Nawawi's Forty Hadith"))
                compose.onNodeWithText("An-Nawawi's Forty Hadith").performClick()
                compose.waitUntil(15000) { compose.onAllNodesWithText("Book 1, Hadith 1", substring = true).fetchSemanticsNodes().isNotEmpty() }
                compose.onAllNodesWithText("Book 1, Hadith 1", substring = true).onFirst().performClick()
                compose.waitUntil(15000) { compose.onAllNodesWithText("Copy", substring = false).fetchSemanticsNodes().isNotEmpty() }
                compose.onNode(hasScrollAction()).performScrollToNode(hasText("Actions are", substring = true))
                compose.onNodeWithText("Actions are", substring = true).assertIsDisplayed()
                it.onActivity { activity -> activity.onBackPressedDispatcher.onBackPressed() }
                compose.waitUntil(15000) { compose.onAllNodesWithText("Continue reading").fetchSemanticsNodes().isNotEmpty() }
                compose.onNodeWithText("Continue reading").performClick()
                compose.waitUntil(15000) { compose.onAllNodesWithText("Copy", substring = false).fetchSemanticsNodes().isNotEmpty() }
                assertEquals(expected, runBlocking { app.container.settings.current() })
            }
        } finally {
            runBlocking {
                app.container.hadith.edit { it.copy(lastRead = lastRead) }.join()
                app.container.settings.update { before }
            }
        }
    }

    @Test fun fastingLocationSearchSavingAndDateNavigationKeepPrimarySettings() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as MihrayaApp
        val container = app.container
        val before = runBlocking { container.settings.current() }
        val primary = SavedLocation(40.7128, -74.006, "New York", "United States", "US", "America/New_York", false)
        val expected = before.copy(onboardingDone = true, location = primary, autoLocation = false, use24Hour = true)
        val losAngeles = runBlocking { container.location.search("California", requireTimeZone = true) }
            .first { it.name == "Los Angeles" }.toSaved()
        val canada = runBlocking { container.location.search("Canada", requireTimeZone = true) }
        assertTrue(canada.any { it.name == "Ottawa" && it.timeZone == "America/Toronto" })
        val previouslySaved = runBlocking { container.fastingLocations.saved.first() }
            .firstOrNull { it.fastingKey == losAngeles.fastingKey }
        runBlocking {
            container.settings.update { expected }
            container.fastingLocations.remove(losAngeles).join()
        }
        try {
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                fun shown(text: String) = compose.onNodeWithText(text, substring = false)
                fun scrollTo(text: String) = compose.onNode(hasScrollAction()).performScrollToNode(hasText(text, substring = false))
                fun waitFor(text: String) = compose.waitUntil(15000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
                compose.waitUntil(15000) { compose.onAllNodesWithContentDescription("More and settings").fetchSemanticsNodes().isNotEmpty() }
                compose.onNodeWithContentDescription("More and settings").performClick()
                shown("Fasting Times").performClick()
                shown("New York").assertIsDisplayed()
                waitFor("Fasting duration")
                val day = checkNotNull(container.prayerCalculator.fastingDay(primary, expected.prayer, LocalDate.now(primary.zoneId)))
                for (prayer in listOf(day.fajr, day.maghrib)) {
                    val formatted = TimeFormat.full(prayer, use24h = true)
                    scrollTo(formatted)
                    shown(formatted).assertIsDisplayed()
                }
                scrollTo("Pick date")
                compose.onNodeWithContentDescription("Next day").performClick()
                shown("Today").assertExists()
                shown("Pick date").performClick()
                compose.onNode(isDialog()).assertExists()
                shown("Done").performClick()
                shown("Today").performClick()
                shown("Monthly timetable").performClick()
                shown("Fasting timetable").assertExists()
                compose.onNodeWithContentDescription("Next month").performClick()
                scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
                shown("Monthly timetable").assertExists()

                compose.onNodeWithContentDescription("Search locations").performClick()
                compose.onNode(hasSetTextAction()).performTextReplacement("California")
                waitFor("Los Angeles")
                shown("Los Angeles").performClick()
                compose.onNodeWithContentDescription("Save Los Angeles").assertIsDisplayed()
                    .performSemanticsAction(SemanticsActions.OnClick) { save -> assertTrue(save()) }
                compose.waitUntil(10000) {
                    compose.onAllNodesWithContentDescription("Save Los Angeles").fetchSemanticsNodes().isEmpty() &&
                        runBlocking { container.fastingLocations.saved.first().any { it.fastingKey == losAngeles.fastingKey } }
                }
                runBlocking { container.fastingLocations.add(losAngeles.copy(updatedAt = 0L)).join() }
                scrollTo("SAVED LOCATIONS")
                val cityLabel = losAngeles.displayName
                scrollTo(cityLabel)
                shown(cityLabel).assertExists()
                assertEquals(1, runBlocking { container.fastingLocations.saved.first().count { it.fastingKey == losAngeles.fastingKey } })
                scrollTo("Current location")
                shown("Current location").performClick()
                shown("New York").assertExists()
                scrollTo(cityLabel)
                shown(cityLabel).performClick()
                scrollTo("Los Angeles")
                shown("Los Angeles").assertIsDisplayed()
                scrollTo(cityLabel)
                compose.onNodeWithContentDescription("Remove $cityLabel").assertIsDisplayed()
                    .performSemanticsAction(SemanticsActions.OnClick) { remove -> assertTrue(remove()) }
                compose.waitUntil(10000) {
                    compose.onAllNodesWithText("New York").fetchSemanticsNodes().isNotEmpty() &&
                        runBlocking { container.fastingLocations.saved.first().none { it.fastingKey == losAngeles.fastingKey } }
                }
                assertEquals(expected, runBlocking { container.settings.current() })
            }
        } finally {
            runBlocking {
                container.fastingLocations.remove(losAngeles).join()
                previouslySaved?.let { container.fastingLocations.add(it).join() }
                container.settings.update { before }
            }
        }
    }
}
