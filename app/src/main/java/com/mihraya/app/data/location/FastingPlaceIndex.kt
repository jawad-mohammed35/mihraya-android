package com.mihraya.app.data.location

import java.text.Normalizer
import java.util.Locale

/** Matches broad searches to actual cities with a known time zone. */
internal class FastingPlaceIndex(lines: Sequence<String>) {
    private data class Entry(val place: PlaceResult, val names: Set<String>, val areas: Set<String>)

    private val entries = lines.filter(String::isNotBlank).map { line ->
        val columns = line.split('\t')
        val place = PlaceResult(
            name = columns[0], region = columns[2], country = columns[4], countryCode = columns[5],
            latitude = columns[7].toDouble(), longitude = columns[8].toDouble(), timeZone = columns[9],
        )
        Entry(
            place,
            setOf(searchName(columns[0]), searchName(columns[1])),
            columns.subList(2, 7).map(::searchName).filter(String::isNotEmpty).toSet(),
        )
    }.toList()

    fun search(query: String): List<PlaceResult> {
        val parts = query.split(',', limit = 3)
        val name = searchName(parts.first())
        if (name.isBlank()) return emptyList()
        val area = parts.getOrNull(1)?.let(::searchName)?.takeIf(String::isNotBlank)
        return entries.asSequence()
            .filter { entry ->
                if (area == null) name in entry.names || name in entry.areas
                else name in entry.names && area in entry.areas
            }
            .map(Entry::place).take(15).toList()
    }
}

private fun searchName(name: String): String = Normalizer.normalize(name.trim(), Normalizer.Form.NFD)
    .replace(combiningMarks, "").lowercase(Locale.ROOT)

private val combiningMarks = Regex("\\p{M}+")
