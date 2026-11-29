package com.mihraya.app.feature.prayer

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DisplayMode
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mihraya.app.core.designsystem.components.CircleIconButton
import com.mihraya.app.core.designsystem.components.GlassCard
import com.mihraya.app.core.designsystem.components.HairlineDivider
import com.mihraya.app.core.designsystem.components.SecondaryButton
import com.mihraya.app.core.designsystem.components.SectionLabel
import com.mihraya.app.core.designsystem.components.TopBar
import com.mihraya.app.core.designsystem.components.sideChrome
import com.mihraya.app.core.designsystem.theme.LocalUse24Hour
import com.mihraya.app.core.designsystem.theme.Mihraya
import com.mihraya.app.core.util.TimeFormat
import com.mihraya.app.core.util.tickerFlow
import com.mihraya.app.data.location.fastingKey
import com.mihraya.app.data.prayer.FastingDay
import com.mihraya.app.data.prayer.FastingWindow
import com.mihraya.app.data.prayer.HijriDate
import com.mihraya.app.data.prayer.PrayerCalculator
import com.mihraya.app.data.prayer.fastingDay
import com.mihraya.app.data.settings.PrayerPreferences
import com.mihraya.app.data.settings.SavedLocation
import com.mihraya.app.feature.settings.CitySearch
import com.mihraya.app.ui.LocalAppContainer
import com.mihraya.app.ui.LocalBottomInset
import com.mihraya.app.ui.rememberLocationRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val fullDate = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)
private val shortDate = DateTimeFormatter.ofPattern("EEE d", Locale.ENGLISH)
private val monthTitle = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FastingScreen(onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val settings by container.settings.state.collectAsStateWithLifecycle()
    val appSettings = settings ?: return
    val calculator = container.prayerCalculator
    val prefs = appSettings.prayer
    val saved by container.fastingLocations.saved.collectAsStateWithLifecycle(emptyList())
    val locationSaver = remember(container) {
        Saver<SavedLocation?, String>(
            save = { it?.let { place -> container.json.encodeToString(SavedLocation.serializer(), place) } },
            restore = { container.json.decodeFromString(SavedLocation.serializer(), it) },
        )
    }
    var alternate by rememberSaveable(stateSaver = locationSaver) { mutableStateOf<SavedLocation?>(null) }
    var detected by rememberSaveable(stateSaver = locationSaver) { mutableStateOf<SavedLocation?>(null) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var datePickerOpen by rememberSaveable { mutableStateOf(false) }
    var specificDate by rememberSaveable { mutableStateOf<Long?>(null) }
    var monthDate by rememberSaveable { mutableStateOf<Long?>(null) }
    val scope = rememberCoroutineScope()
    val list = rememberLazyListState()
    val use24h = LocalUse24Hour.current
    val current = detected ?: appSettings.location
    val location = alternate ?: current
    val request = rememberLocationRequest(saveAsPrimary = false) {
        detected = it
        alternate = null
        specificDate = null
        monthDate = null
        searchOpen = false
    }
    val zone = location?.zoneId ?: ZoneId.systemDefault()
    val clock = remember { tickerFlow(60_000L) }.collectAsStateWithLifecycle(
        initialValue = Instant.now(), minActiveState = Lifecycle.State.RESUMED,
    )
    val today by remember(zone) { derivedStateOf { clock.value.atZone(zone).toLocalDate() } }
    val date = specificDate?.let(LocalDate::ofEpochDay) ?: today
    val month = monthDate?.let { YearMonth.from(LocalDate.ofEpochDay(it)) }

    fun pickLocation(place: SavedLocation?) {
        alternate = place
        specificDate = null
        monthDate = null
        searchOpen = false
        request.clearError()
    }

    fun pickDate(value: LocalDate) {
        specificDate = value.takeUnless { it == today }?.toEpochDay()
    }

    val scrollToTop: () -> Unit = { scope.launch { list.scrollToItem(0) } }
    val back = {
        when {
            searchOpen -> searchOpen = false
            month != null -> {
                monthDate = null
                scrollToTop()
            }
            else -> onBack()
        }
    }
    BackHandler(searchOpen || month != null, onBack = back)

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.sideChrome).imePadding()) {
        TopBar("Fasting Times", back, actions = {
            CircleIconButton(
                if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                if (searchOpen) "Close location search" else "Search locations",
                { searchOpen = !searchOpen; scrollToTop() },
                size = 48.dp,
                tint = Mihraya.colors.accent,
            )
        })
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = list,
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = LocalBottomInset.current + 20.dp),
            verticalArrangement = Arrangement.spacedBy(if (month == null) 12.dp else 5.dp),
        ) {
            item("location") {
                GlassCard(Modifier.fastingWidth(), contentPadding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.LocationOn, null, tint = Mihraya.colors.accent)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(location?.name ?: "Choose a location", style = Mihraya.type.titleSmall, color = Mihraya.colors.textPrimary)
                            val context = listOfNotNull(
                                "Current location".takeIf { location != null && alternate == null },
                                location?.region?.takeIf(String::isNotBlank),
                            ).joinToString(" · ")
                            if (context.isNotEmpty()) Text(context, style = Mihraya.type.caption, color = Mihraya.colors.textSecondary)
                        }
                        if (alternate != null && saved.none { it.fastingKey == location?.fastingKey }) {
                            CircleIconButton(Icons.Rounded.BookmarkAdd, "Save ${location?.name}", {
                                location?.let(container.fastingLocations::add)
                            }, size = 48.dp, filled = false, tint = Mihraya.colors.accent)
                        }
                    }
                    if (alternate != null || current == null || searchOpen) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (alternate != null && current != null) {
                                SecondaryButton("Current location", { pickLocation(null) }, icon = Icons.Rounded.MyLocation)
                            }
                            if (current == null || searchOpen) {
                                SecondaryButton(
                                    if (request.loading) "Locating…" else "Use device location",
                                    request::request,
                                    icon = Icons.Rounded.MyLocation,
                                    enabled = !request.loading,
                                )
                            }
                        }
                    }
                    request.error?.let { Text(it, style = Mihraya.type.bodySmall, color = Mihraya.colors.danger) }
                }
            }
            if (searchOpen) {
                item("search") {
                    CitySearch(
                        onPick = { pickLocation(it.toSaved()) },
                        modifier = Modifier.fastingWidth(),
                        requireTimeZone = true,
                    )
                }
            }
            if (location != null && month == null) {
                item("date") {
                    Column(Modifier.fastingWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DateStepper(
                            date.format(fullDate), HijriDate.of(date, appSettings.hijriOffset)?.format(), "day",
                            previous = { pickDate(date.minusDays(1)) }, next = { pickDate(date.plusDays(1)) },
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SecondaryButton("Pick date", { datePickerOpen = true }, icon = Icons.Rounded.CalendarMonth)
                            if (date != today) SecondaryButton("Today", { specificDate = null })
                            SecondaryButton("Monthly timetable", { monthDate = date.toEpochDay(); scrollToTop() })
                        }
                    }
                }
                item("fasting-times") {
                    key(location, prefs, date, today) {
                        FastingDayContent(calculator, location, prefs, date, today, use24h)
                    }
                }
            }
            if (location != null && month != null) {
                item("month-controls") {
                    Column(Modifier.fastingWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DateStepper(month.format(monthTitle), "Fasting timetable", "month",
                            previous = { monthDate = month.minusMonths(1).atDay(1).toEpochDay() },
                            next = { monthDate = month.plusMonths(1).atDay(1).toEpochDay() },
                        )
                        SecondaryButton("Daily times", { monthDate = null; scrollToTop() })
                        FastingTableRow(listOf("Date", "Suhoor ends", "Iftar", "Duration"), header = true)
                        HairlineDivider()
                    }
                }
                items(month.lengthOfMonth(), key = { index -> month.atDay(index + 1).toEpochDay() }) { index ->
                    val rowDate = month.atDay(index + 1)
                    key(location, prefs) {
                        MonthlyFastingRow(calculator, location, prefs, rowDate, today, use24h) {
                            pickDate(rowDate)
                            monthDate = null
                            scrollToTop()
                        }
                    }
                }
                item("month-legend") {
                    Text("— Times unavailable", style = Mihraya.type.caption, color = Mihraya.colors.textTertiary,
                        modifier = Modifier.fastingWidth().padding(vertical = 8.dp))
                }
            }
            if (saved.isNotEmpty() && month == null) {
                item("saved-title") { SectionLabel("Saved locations", modifier = Modifier.fastingWidth()) }
                items(saved, key = { it.fastingKey }) { place ->
                    val selected = alternate?.fastingKey == place.fastingKey
                    SavedFastingLocation(calculator, place, prefs, clock, use24h, selected,
                        onPick = { pickLocation(place); scrollToTop() },
                        onRemove = {
                            container.fastingLocations.remove(place)
                            if (selected) pickLocation(null)
                        },
                    )
                }
            }
        }
    }
    if (datePickerOpen) {
        FastingDatePicker(date, onDismiss = { datePickerOpen = false }, onPick = {
            pickDate(it)
            datePickerOpen = false
        })
    }
}

private fun Modifier.fastingWidth() = widthIn(max = 640.dp).fillMaxWidth()

@Composable
private fun DateStepper(title: String, subtitle: String?, unit: String, previous: () -> Unit, next: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        CircleIconButton(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous $unit", previous, size = 48.dp)
        Column(Modifier.weight(1f).padding(horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = Mihraya.type.titleSmall, color = Mihraya.colors.textPrimary, textAlign = TextAlign.Center)
            subtitle?.let { Text(it, style = Mihraya.type.caption, color = Mihraya.colors.textSecondary, textAlign = TextAlign.Center) }
        }
        CircleIconButton(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next $unit", next, size = 48.dp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FastingDatePicker(date: LocalDate, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    val picker = rememberDatePickerState(
        initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        yearRange = minOf(1900, date.year)..maxOf(2100, date.year),
        initialDisplayMode = DisplayMode.Picker,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(enabled = picker.selectedDateMillis != null, onClick = {
                picker.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
            }) { Text("Done") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    ) { DatePicker(state = picker) }
}

private data class DayContent(val day: FastingDay?, val window: FastingWindow?)

@Composable
private fun FastingDayContent(
    calculator: PrayerCalculator,
    location: SavedLocation,
    prefs: PrayerPreferences,
    date: LocalDate,
    today: LocalDate,
    use24h: Boolean,
) {
    val isToday = date == today
    val content by produceState<DayContent?>(null) {
        value = withContext(Dispatchers.Default) {
            val day = calculator.fastingDay(location, prefs, date)
            val window = if (isToday) {
                FastingWindow(listOfNotNull(
                    calculator.fastingDay(location, prefs, date.minusDays(1)),
                    day,
                    calculator.fastingDay(location, prefs, date.plusDays(1)),
                ))
            } else null
            DayContent(day, window)
        }
    }
    val loaded = content
    Column(Modifier.fastingWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (loaded?.window != null) FastingCountdownCard(loaded.window, today, use24h)
        val day = loaded?.day
        if (day != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FastingTimeCard("Suhoor ends", "Fajr", Icons.Rounded.WbSunny, timeOnDay(day.fajr, date, use24h), Modifier.weight(1f))
                FastingTimeCard("Iftar", "Maghrib", Icons.Rounded.WbTwilight, timeOnDay(day.maghrib, date, use24h), Modifier.weight(1f))
            }
            GlassCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Fasting duration", modifier = Modifier.weight(1f), style = Mihraya.type.body, color = Mihraya.colors.textPrimary)
                    Text(TimeFormat.humanize(day.duration), style = Mihraya.type.titleSmall, color = Mihraya.colors.accent)
                }
            }
        } else {
            GlassCard {
                Text(if (loaded == null) "Calculating fasting times…" else "Fasting times are unavailable for this date and location.",
                    style = Mihraya.type.body, color = Mihraya.colors.textSecondary)
            }
        }
    }
}

@Composable
private fun FastingCountdownCard(window: FastingWindow, today: LocalDate, use24h: Boolean) {
    val now by remember { tickerFlow() }.collectAsStateWithLifecycle(
        initialValue = Instant.now(), minActiveState = Lifecycle.State.RESUMED,
    )
    val countdown = window.countdown(now) ?: return
    val progress = countdown.progress
    val colors = Mihraya.colors
    GlassCard(fill = colors.glassStrong) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (progress == null) "Time until Suhoor ends" else "Time until Iftar",
                style = Mihraya.type.titleSmall, color = colors.textPrimary, textAlign = TextAlign.Center,
            )
            Text(
                TimeFormat.countdown(countdown.remaining(now).plusNanos(999_999_999)),
                style = Mihraya.type.display.copy(fontSize = 38.sp, lineHeight = 46.sp, fontFeatureSettings = "tnum"),
                color = colors.accent,
            )
            if (countdown.deadline.toLocalDate() != today) {
                Text(
                    "${countdown.deadline.format(fullDate)} · ${TimeFormat.full(countdown.deadline, use24h)}",
                    style = Mihraya.type.caption, color = colors.textSecondary, textAlign = TextAlign.Center,
                )
            }
            if (progress != null) {
                val animatedProgress by animateFloatAsState(progress, tween(400), label = "Fasting progress")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Fasting progress", style = Mihraya.type.label, color = colors.textSecondary)
                    Text("${(progress * 100).toInt()}%", style = Mihraya.type.label, color = colors.accent)
                }
                LinearProgressIndicator(progress = { animatedProgress }, modifier = Modifier.fillMaxWidth(),
                    color = colors.accent, trackColor = colors.accentSoft)
            }
        }
    }
}

@Composable
private fun FastingTimeCard(title: String, prayer: String, icon: ImageVector, time: String, modifier: Modifier) {
    GlassCard(modifier, contentPadding = PaddingValues(14.dp)) {
        Icon(icon, null, modifier = Modifier.size(23.dp), tint = Mihraya.colors.accent)
        Text(title, style = Mihraya.type.titleSmall, color = Mihraya.colors.textPrimary)
        Text(time, style = Mihraya.type.title.copy(fontFeatureSettings = "tnum"), color = Mihraya.colors.accent)
        Text(prayer, style = Mihraya.type.caption, color = Mihraya.colors.textSecondary)
    }
}

private fun timeOnDay(time: ZonedDateTime, date: LocalDate, use24h: Boolean): String {
    val formatted = TimeFormat.full(time, use24h)
    return if (time.toLocalDate() == date) formatted else "$formatted · ${time.format(shortDate)}"
}

@Composable
private fun MonthlyFastingRow(
    calculator: PrayerCalculator, location: SavedLocation, prefs: PrayerPreferences, date: LocalDate,
    today: LocalDate, use24h: Boolean, onPick: () -> Unit,
) {
    val day by produceState<FastingDay?>(null) {
        value = withContext(Dispatchers.Default) { calculator.fastingDay(location, prefs, date) }
    }
    val hit = day
    val colors = Mihraya.colors
    FastingTableRow(
        listOf(date.format(shortDate), hit?.let { timeOnDay(it.fajr, date, use24h) } ?: "—",
            hit?.let { timeOnDay(it.maghrib, date, use24h) } ?: "—", hit?.let { TimeFormat.humanize(it.duration) } ?: "—"),
        modifier = Modifier.fastingWidth().clip(RoundedCornerShape(14.dp))
            .background(if (date == today) colors.accentSoft else colors.glass)
            .clickable(role = Role.Button, onClick = onPick).heightIn(min = 48.dp),
    )
}

@Composable
private fun FastingTableRow(labels: List<String>, modifier: Modifier = Modifier, header: Boolean = false) {
    Row(modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        labels.forEach { label ->
            Text(label, modifier = Modifier.weight(1f).padding(horizontal = 2.dp), textAlign = TextAlign.Center,
                style = Mihraya.type.caption.copy(fontFeatureSettings = "tnum", fontWeight = if (header) FontWeight.SemiBold else FontWeight.Normal),
                color = if (header) Mihraya.colors.accent else Mihraya.colors.textPrimary)
        }
    }
}

@Composable
private fun SavedFastingLocation(
    calculator: PrayerCalculator, place: SavedLocation, prefs: PrayerPreferences, clock: State<Instant>,
    use24h: Boolean, selected: Boolean, onPick: () -> Unit, onRemove: () -> Unit,
) {
    val date by remember(place) { derivedStateOf { clock.value.atZone(place.zoneId).toLocalDate() } }
    val summary = key(place, prefs, date, use24h) {
        val text by produceState("Calculating fasting times…") {
            val day = withContext(Dispatchers.Default) { calculator.fastingDay(place, prefs, date) }
            value = day?.let { "Suhoor ${timeOnDay(it.fajr, date, use24h)} · Iftar ${timeOnDay(it.maghrib, date, use24h)}" }
                ?: "Times unavailable"
        }
        text
    }
    val colors = Mihraya.colors
    GlassCard(Modifier.fastingWidth(), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                    .selectable(selected, role = Role.RadioButton, onClick = onPick).padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.LocationOn, null, tint = colors.accent)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(place.displayName, style = Mihraya.type.titleSmall, color = colors.textPrimary)
                    Text(summary, style = Mihraya.type.caption, color = colors.textSecondary)
                }
            }
            CircleIconButton(Icons.Rounded.Close, "Remove ${place.displayName}", onRemove, size = 48.dp, filled = false)
        }
    }
}
