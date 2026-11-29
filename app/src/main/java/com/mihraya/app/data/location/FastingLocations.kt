package com.mihraya.app.data.location

import android.content.Context
import com.mihraya.app.data.settings.SavedLocation
import com.mihraya.app.data.settings.jsonDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

internal val SavedLocation.fastingKey: String get() = "$latitude,$longitude,$timeZone"

@Serializable
private data class FastingLocationData(val places: List<SavedLocation> = emptyList())

internal class FastingLocations(context: Context, json: Json, private val scope: CoroutineScope) {
    private val store = jsonDataStore(
        context, "fasting-locations.json", json, FastingLocationData.serializer(), FastingLocationData(), scope,
    )
    val saved = store.data.map { it.places }

    fun add(location: SavedLocation) = scope.launch {
        store.updateData { data ->
            if (data.places.any { it.fastingKey == location.fastingKey }) data
            else data.copy(places = data.places + location)
        }
    }

    fun remove(location: SavedLocation) = scope.launch {
        store.updateData { data -> data.copy(places = data.places.filterNot { it.fastingKey == location.fastingKey }) }
    }
}
