package com.mihraya.app.data.quran

import android.app.Activity
import android.app.Instrumentation
import android.content.ClipboardManager
import android.content.Intent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.mihraya.app.MainActivity
import com.mihraya.app.MihrayaApp
import com.mihraya.app.data.library.Bookmark
import com.mihraya.app.data.settings.ArabicFont
import com.mihraya.app.data.settings.QuranScript
import com.mihraya.app.data.settings.ReaderPreferences
import com.mihraya.app.widget.Destinations
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class QuranExportTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test fun bothScriptsAndAllFontsExportCompletePortableArabicTranslationAndReference() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repo = (context.applicationContext as MihrayaApp).container.quran
        val uthmani = context.assets.open("quran/uthmani.txt").bufferedReader().use { it.readLines() }
        val english = context.assets.open("quran/tr_20.txt").bufferedReader().use { it.readLines() }
        val indoPak = repo.surahVerses(2, ReaderPreferences(script = QuranScript.IndoPak))
        assertTrue(indoPak[7].arabic.endsWith("\uF652\uF507"))
        assertTrue('\uF64B' in indoPak[17].arabic)
        for (script in QuranScript.entries) {
            for (font in ArabicFont.entries) {
                val prefs = ReaderPreferences(script = script, arabicFont = font)
                for (surah in QuranMeta.surahs) {
                    for (verse in repo.surahVerses(surah.number, prefs)) {
                        val exported = verse.shareText(surah)
                        assertEquals("${uthmani[verse.id - 1]}\n\n${english[verse.id - 1]}\n\n— Quran, ${surah.name} ${verse.ref.key}", exported)
                        assertFalse(exported.any { Character.getType(it) == Character.PRIVATE_USE.toInt() })
                    }
                }
            }
        }
    }

    @Test fun indoPakBookmarkOpensAndExportsTheSameTextThroughClipboardAndAndroidShare() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val app = instrumentation.targetContext.applicationContext as MihrayaApp
        val container = app.container
        val (settings, library) = runBlocking { container.settings.current() to container.library.current() }
        val surah = QuranMeta.surah(1)
        val prefs = ReaderPreferences(script = QuranScript.IndoPak)
        val expected = runBlocking { container.quran.surahVerses(surah.number, prefs).first().shareText(surah) }
        runBlocking {
            container.settings.update { it.copy(onboardingDone = true, autoLocation = false, reader = prefs) }
            container.library.editNow { it.copy(bookmarks = listOf(Bookmark(1, 1, System.currentTimeMillis()))) }
        }
        var shared: Intent? = null
        val monitor = object : Instrumentation.ActivityMonitor() {
            override fun onStartActivity(intent: Intent): Instrumentation.ActivityResult? {
                if (intent.action != Intent.ACTION_CHOOSER) return null
                @Suppress("DEPRECATION")
                shared = intent.getParcelableExtra(Intent.EXTRA_INTENT)
                return Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null)
            }
        }
        instrumentation.addMonitor(monitor)
        try {
            val intent = Intent(app, MainActivity::class.java)
                .putExtra(Destinations.EXTRA, Destinations.QURAN)
                .putExtra(Destinations.KEEP_TASBIH, true)
            ActivityScenario.launch<MainActivity>(intent).use { scenario ->
                val bookmark = "${surah.name} · Ayah 1"
                compose.waitUntil(15000) { compose.onAllNodesWithText("Bookmarks").fetchSemanticsNodes().isNotEmpty() }
                compose.onNodeWithText("Bookmarks").performClick()
                compose.onAllNodesWithText("Saved ", substring = true).assertCountEquals(0)
                compose.onNodeWithText(bookmark).assertIsDisplayed().performClick()
                compose.waitUntil(15000) { compose.onAllNodesWithContentDescription("Copy verse").fetchSemanticsNodes().isNotEmpty() }
                compose.onAllNodesWithContentDescription("Copy verse").onFirst().performClick()
                compose.runOnIdle {
                    val clip = app.getSystemService(ClipboardManager::class.java).primaryClip
                    assertEquals(expected, clip?.getItemAt(0)?.text.toString())
                }
                compose.onAllNodesWithContentDescription("Share verse").onFirst().performClick()
                compose.runOnIdle {
                    assertEquals(Intent.ACTION_SEND, shared?.action)
                    assertEquals("text/plain", shared?.type)
                    assertEquals(expected, shared?.getStringExtra(Intent.EXTRA_TEXT))
                }
                scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
                compose.waitUntil(15000) { compose.onAllNodesWithText(bookmark).fetchSemanticsNodes().isNotEmpty() }
                compose.onNode(hasContentDescription("Remove bookmark") and hasAnyAncestor(hasText(bookmark)))
                    .assertIsDisplayed().performSemanticsAction(SemanticsActions.OnClick) { remove -> remove() }
                runBlocking { withTimeout(5000) { container.library.flow.first { it.bookmarks.isEmpty() } } }
            }
        } finally {
            instrumentation.removeMonitor(monitor)
            runBlocking {
                container.settings.update { settings }
                container.library.editNow { library }
            }
        }
    }
}
