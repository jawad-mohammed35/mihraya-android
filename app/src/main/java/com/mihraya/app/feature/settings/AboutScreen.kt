package com.mihraya.app.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mihraya.app.BuildConfig
import com.mihraya.app.core.designsystem.components.GlassCard
import com.mihraya.app.core.designsystem.components.SettingsDivider
import com.mihraya.app.core.designsystem.components.SettingsGroup
import com.mihraya.app.core.designsystem.components.StarShape
import com.mihraya.app.core.designsystem.components.glass
import com.mihraya.app.core.designsystem.icons.MihrayaIcons
import com.mihraya.app.core.designsystem.theme.Mihraya

private data class Credit(val title: String, val detail: String, val url: String)

private val contentSources = listOf(
    Credit("99 Names of Allah", "Arabic, transliteration and English meanings: my-prayers/muslim-data · Copyright 2025 Kosrat Dlshad Ahmed · Apache 2.0. Enumeration and English renderings vary between scholars and sources.", "https://github.com/my-prayers/muslim-data-flutter"),
    Credit("Zakat guidance", "Nisab: 87.48 g gold or 612.36 g silver; annual lunar-year rate: 2.5%. Estimates depend on the assumptions selected in the calculator.", "https://islamic-relief.org/zakat-faq/"),
    Credit("Metal pricing", "Gold API spot quotes, requested only when you tap Refresh. USD/troy ounce is converted using 31.1034768 g. Source timestamps and manual entry are shown in the calculator; asset amounts are never sent.", "https://gold-api.com/docs"),
    Credit("Quran text", "Uthmani script, via the Quran.com API (Quran Foundation)", "https://quran.com"),
    Credit("Hadith", "Fawaz Ahmed's Hadith API, the source declared by UmmahAPI · edition df57907. Upstream declares The Unlicense; underlying translation rights and scholarly accuracy are not independently verified. Full attribution and audit limits are in each reader's source details and the repository NOTICE.", "https://github.com/jawad-mohammed35/mihraya-android/blob/main/docs/hadith-data.md"),
    Credit("Additional Hadith collections", "HadithAPI.com · November 17, 2026 snapshot. Arabic source records, chapters, numbering and provider status labels are retained. English gaps are explicitly marked; Mishkat has no English in this source. The service describes free API access; explicit public offline redistribution terms and named graders/translators were not established. See each edition's source details and NOTICE.", "https://hadithapi.com/"),
    Credit("Translations", "Saheeh International, Jalandhari, transliteration and downloadable editions, via the Quran.com API", "https://api-docs.quran.foundation"),
    Credit("Recitations", "Streamed and downloaded from the mp3quran.net library", "https://mp3quran.net"),
    Credit("Prayer times", "Adhan by Batoul Apps · MIT licence", "https://github.com/batoulapps/adhan-java"),
    Credit("Hijri calendar", "Umm al-Qura calendar from the Java time library", "https://docs.oracle.com/javase/8/docs/api/java/time/chrono/HijrahChronology.html"),
    Credit("City search", "Open-Meteo geocoding, based on GeoNames · CC BY 4.0", "https://open-meteo.com/en/docs/geocoding-api"),
    Credit("Fasting locations", "Local city and region index derived from GeoNames · CC BY 4.0", "https://www.geonames.org/export/"),
)

private val adhanCredits = listOf(
    Credit("Makkah", "Maghrib at Masjid al-Ḥarām by 3omar Faruq · CC BY 3.0 · Wikimedia Commons", "https://commons.wikimedia.org/wiki/File:Maghrib_Adhan_at_the_Masjid_al_Haram,_Mecca_-_25_Feb,_2012.webm"),
    Credit("Kuala Lumpur", "Masjid KLCC · CC0 · Internet Archive", "https://archive.org/details/AzanZhurMasjidKlcc"),
    Credit("Shalqar", "Matey Qoqanuly mosque by Esetok · CC BY-SA 4.0 · Wikimedia Commons", "https://commons.wikimedia.org/wiki/File:Adhan_in_Shalqar_mosque.webm"),
    Credit("Aaqib Azeez", "Uploaded by Atcovi · CC BY-SA 4.0 · Wikimedia Commons", "https://commons.wikimedia.org/wiki/File:The_Adhan_-_Muslim_Call_to_Prayer_-_Aaqib_Azeez.mp3"),
    Credit("Malmö (Fajr)", "Islamic Center Malmö · CC BY 3.0 · Wikimedia Commons", "https://commons.wikimedia.org/wiki/File:Eid_al-Fitr_Fajr_azan_at_Malm%C3%B6_Mosque_-_19_August_2012.webm"),
    Credit("Fouad (Fajr)", "Fouad Adan · Public domain · Internet Archive", "https://archive.org/details/AdanAlfajrFouadAdan"),
    Credit("Dua after the Adhan", "Ḥiṣn al-Muslim, recited by Hamad al-Duraihim · downloaded from hisnmuslim.com", "https://www.hisnmuslim.com/i/ar/15"),
)

private val mediaCredits = listOf(
    Credit("IndoPak text and font", "Ayman Siddiqui and R. Siddiqua for QuranWBW.com and Quran.com", "https://github.com/marwan/indopak-quran-text"),
    Credit("Fonts", "Manrope, Amiri, Amiri Quran, Scheherazade New, Noto Naskh Arabic, Noto Nastaliq Urdu · SIL Open Font Licence 1.1", "https://fonts.google.com"),
)

private val licence = listOf(
    Credit(
        "Apache Licence 2.0",
        "Mihraya's code and artwork. Quran and Hadith texts, translations, fonts and recordings keep their own terms.",
        "https://github.com/jawad-mohammed35/mihraya-android",
    ),
)

private val libraries = listOf(
    Credit("Jetpack Compose, Media3, WorkManager, DataStore", "Android Open Source Project · Apache 2.0", "https://developer.android.com/jetpack"),
    Credit("Haze", "Chris Banes · Apache 2.0", "https://github.com/chrisbanes/haze"),
    Credit("OkHttp", "Square · Apache 2.0", "https://square.github.io/okhttp/"),
    Credit("Kotlin coroutines & serialization", "JetBrains · Apache 2.0", "https://kotlinlang.org"),
)

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val colors = Mihraya.colors
    SettingsScaffold("About", onBack) {
        Column(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(84.dp).glass(StarShape, colors, colors.accentSoft), contentAlignment = Alignment.Center) {
                Icon(MihrayaIcons.Home, null, tint = colors.accent, modifier = Modifier.size(34.dp))
            }
            Spacer(Modifier.height(18.dp))
            Text("Mihraya", style = Mihraya.type.headline, color = colors.textPrimary)
            Text("Version ${BuildConfig.VERSION_NAME}", style = Mihraya.type.caption, color = colors.textTertiary)
            Spacer(Modifier.height(12.dp))
            Text(
                "A calm companion for prayer, the Quran and remembrance.",
                style = Mihraya.type.body,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }

        GlassCard(contentPadding = PaddingValues(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Shield, null, tint = colors.accent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text("Privacy", style = Mihraya.type.titleSmall, color = colors.textPrimary)
            }
            Spacer(Modifier.height(10.dp))
            listOf(
                "No accounts, ads, analytics or trackers.",
                "Prayer times and the Qibla are calculated on your device. Your coordinates are never uploaded.",
                "Location is approximate. The app does not request precise GPS, and it only checks again when you open it if the saved place is more than a few hours old.",
                "Fasting Times checks an on-device city index first and stores saved places locally. Other city searches are sent to Open-Meteo. Android’s geocoder looks up the city name when detecting your location.",
                "Turning on the dua after the Adhan downloads one short recording from hisnmuslim.com.",
                "Three small Hadith collections are bundled. Additional collections and translations download from GitHub release assets; reading, searching, bookmarks and random selection then work locally. No Hadith API credential is stored in this app.",
                "Settings, bookmarks, reading progress and tasbīḥ history stay on this device.",
                "Zakat calculations and Names learning progress are saved locally. Refreshing metal prices contacts api.gold-api.com; your asset amounts are never included in the request.",
            ).forEach { line ->
                Row(Modifier.padding(vertical = 4.dp)) {
                    Text("•", style = Mihraya.type.bodySmall, color = colors.accent, modifier = Modifier.width(14.dp))
                    Text(line, style = Mihraya.type.bodySmall, color = colors.textSecondary)
                }
            }
        }

        GlassCard(contentPadding = PaddingValues(20.dp)) {
            val uriHandler = LocalUriHandler.current
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Person, null, tint = colors.accent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text("About the Developer", style = Mihraya.type.titleSmall, color = colors.textPrimary)
            }
            Spacer(Modifier.height(14.dp))
            Text("Developer", style = Mihraya.type.caption, color = colors.textTertiary)
            Text("Jawad Mohammed", style = Mihraya.type.body, color = colors.textPrimary)
            Spacer(Modifier.height(12.dp))
            Text("LinkedIn", style = Mihraya.type.caption, color = colors.textTertiary)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) {
                        runCatching { uriHandler.openUri("https://www.linkedin.com/in/jawad-mohammed01") }
                    }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "linkedin.com/in/jawad-mohammed01",
                    style = Mihraya.type.body.copy(fontWeight = FontWeight.Medium),
                    color = colors.accent,
                    modifier = Modifier.weight(1f),
                )
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, tint = colors.accent, modifier = Modifier.size(16.dp))
            }
        }

        CreditGroup("Sources", contentSources)
        CreditGroup("Adhan & dua recordings", adhanCredits, footer = "Recordings were trimmed and volume-matched for Mihraya.")
        CreditGroup("Typography", mediaCredits)
        CreditGroup("Open-source libraries", libraries)
        CreditGroup("Licence", licence)

        Text(
            "Prayer times are calculations. Please confirm with your local mosque, especially for Fajr, Ramadan and Eid.",
            style = Mihraya.type.caption,
            color = colors.textTertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        )
    }
}

@Composable
private fun CreditGroup(title: String, credits: List<Credit>, footer: String? = null) {
    val uriHandler = LocalUriHandler.current
    val colors = Mihraya.colors
    SettingsGroup(title, footer = footer) {
        credits.forEachIndexed { index, credit ->
            if (index > 0) SettingsDivider()
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { runCatching { uriHandler.openUri(credit.url) } }
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(credit.title, style = Mihraya.type.body.copy(fontWeight = FontWeight.Medium), color = colors.textPrimary)
                    Spacer(Modifier.height(2.dp))
                    Text(credit.detail, style = Mihraya.type.bodySmall, color = colors.textTertiary)
                }
                Spacer(Modifier.width(12.dp))
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, "Open link", tint = colors.textTertiary, modifier = Modifier.size(16.dp))
            }
        }
    }
}
