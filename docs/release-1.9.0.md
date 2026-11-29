# Mihraya 1.9.0

- **Fasting Times** is available in More. See Suhoor end at Fajr, Iftar at Maghrib, fasting duration, and a live countdown with fasting progress. Choose a day or browse a monthly timetable. Search for a city, region, or country and keep a list of saved cities. Times use the selected city's time zone and your prayer calculation settings. Saved cities work offline and have their own storage.
- **Hadith** collection cards show the collection name and count. Single-group collections open directly to their narrations. Larger collections retain their chapters, and source details remain available at the bottom of the reader. Search, bookmarks, Random Hadith, Continue reading, and offline editions remain available.
- **Quran** bookmark rows show the Surah and Ayah number. Copy and Share use complete bundled Uthmani text for portable Arabic, with the current translations and Surah/Ayah reference. IndoPak keeps its original reader typography.
- **99 Names of Allah** offers Amiri and Noto Naskh across the list, popups, and games. Previous Nastaliq selections migrate to Amiri.

Install **Mihraya-1.9.0.apk** over your current Mihraya installation. This update uses the existing signing key and app ID. The Hadith download packages remain available from the previous releases.

## Verification

- Version code 13. The 76 JVM tests passed in both the debug and release variants. Fasting tests covered the configured Fajr and Maghrib, exact countdown boundaries, daylight saving in both directions, the date line and unavailable calculations. Android lint reported zero errors.
- All 18 Android 15 instrumentation tests passed, including installation and search of all 13 pinned Hadith packages. The suite covered Fasting Times location selection, duplicate prevention, removal, date navigation and isolation from primary settings. It also exercised Quran bookmarks and export, the 99 Names font migration and Hadith Continue reading.
- IndoPak ayah 1:1 contained U+F500 at the verse end. Ayah 2:8 contained U+F652 and U+F507 near its end, and 2:18 contained an in-line U+F64B. These private-use glyphs came from the font-paired IndoPak asset. The Android export tests checked all 6,236 ayahs for both scripts and every reader font against the complete bundled Uthmani ayah, English translation and verse reference. The clipboard and Android chooser received the same plain text.
- A signed in-place upgrade from 1.8.0 on Android 15 retained the existing prayer location and Fajr time. The already-installed Bukhari collection opened at its previous reading position with the original chapter and volume reference.
- A signed Android 8 smoke test covered denied location permission, an offline country search and a saved city across a cold restart. The live countdown, progress and fasting times rendered offline. Black, Light and OLED Black were inspected with Champagne, Emerald and Lapis respectively. The OLED background sampled as RGB (0, 0, 0). The palette tests exercise System theme and all accents.

Device testing used Android emulators. Physical devices and individual recipient apps were outside this QA run.
