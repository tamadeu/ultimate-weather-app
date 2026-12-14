package dev.tamadeu.clima.data

import android.content.Context
import kotlinx.serialization.builtins.ListSerializer

/** Locais salvos e a última previsão de cada um (pra abrir instantâneo, mesmo offline). */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("clima", Context.MODE_PRIVATE)
    private val listSer = ListSerializer(Place.serializer())

    fun places(): List<Place> = try {
        prefs.getString("places", null)?.let { json.decodeFromString(listSer, it) } ?: emptyList()
    } catch (e: Exception) {
        emptyList()
    }

    fun savePlaces(list: List<Place>) {
        prefs.edit().putString("places", json.encodeToString(listSer, list)).apply()
    }

    fun cached(id: String): Forecast? =
        prefs.getString("fc_$id", null)?.let { runCatching { Api.parse(it) }.getOrNull() }

    fun cache(id: String, raw: String) {
        prefs.edit().putString("fc_$id", raw).apply()
    }

    fun drop(id: String) {
        prefs.edit().remove("fc_$id").apply()
    }
}
