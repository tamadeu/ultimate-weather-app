package dev.tamadeu.clima.ui

import android.app.Application
import android.location.Geocoder
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.tamadeu.clima.data.Api
import dev.tamadeu.clima.data.Forecast
import dev.tamadeu.clima.data.Place
import dev.tamadeu.clima.data.Store
import dev.tamadeu.clima.widget.ClimaWidget
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs

sealed interface Load {
    data object Loading : Load
    data class Ok(val f: Forecast) : Load
    data class Err(val msg: String) : Load
}

class WeatherVm(app: Application) : AndroidViewModel(app) {
    private val store = Store(app)
    private val fetchedAt = mutableMapOf<String, Long>()
    private var searchJob: Job? = null

    val places = mutableStateListOf<Place>()
    val states = mutableStateMapOf<String, Load>()

    var query by mutableStateOf("")
        private set
    var results by mutableStateOf<List<Place>>(emptyList())
        private set
    var searching by mutableStateOf(false)
        private set

    init {
        places.addAll(store.places())
        places.forEach { p -> store.cached(p.id)?.let { states[p.id] = Load.Ok(it) } }
        refreshAll(force = true)
    }

    fun refreshAll(force: Boolean = false) = places.toList().forEach { load(it, force) }

    fun load(p: Place, force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - (fetchedAt[p.id] ?: 0L) < 10 * 60_000) return
        fetchedAt[p.id] = now
        viewModelScope.launch {
            if (states[p.id] !is Load.Ok) states[p.id] = Load.Loading
            try {
                val raw = Api.forecastRaw(p.lat, p.lon)
                val f = Api.parse(raw)
                store.cache(p.id, raw)
                states[p.id] = Load.Ok(f)
                if (places.firstOrNull()?.id == p.id) pokeWidgets()
            } catch (e: Exception) {
                fetchedAt.remove(p.id)
                if (states[p.id] !is Load.Ok) {
                    states[p.id] = Load.Err("Não deu pra carregar a previsão. Confira a internet.")
                }
            }
        }
    }

    fun search(q: String) {
        query = q
        searchJob?.cancel()
        if (q.trim().length < 2) {
            results = emptyList()
            searching = false
            return
        }
        searchJob = viewModelScope.launch {
            delay(300)
            searching = true
            results = runCatching { Api.search(q) }.getOrDefault(emptyList())
            searching = false
        }
    }

    /** Adiciona (ou acha) o local e devolve a posição dele na lista. */
    fun add(p: Place): Int {
        query = ""
        results = emptyList()
        val existing = places.indexOfFirst { it.id == p.id }
        if (existing >= 0) return existing
        places.add(p)
        store.savePlaces(places)
        load(p, force = true)
        return places.lastIndex
    }

    fun remove(p: Place) {
        places.removeAll { it.id == p.id }
        states.remove(p.id)
        store.drop(p.id)
        store.savePlaces(places)
        pokeWidgets()
    }

    /** Redesenha os widgets da tela inicial com a previsão salva. */
    private fun pokeWidgets() {
        viewModelScope.launch { runCatching { ClimaWidget().updateAll(getApplication()) } }
    }

    fun setCurrent(lat: Double, lon: Double) {
        val old = places.firstOrNull { it.isCurrent }
        if (old != null && abs(old.lat - lat) < 0.01 && abs(old.lon - lon) < 0.01) {
            load(old)
            return
        }
        viewModelScope.launch {
            val name = withContext(Dispatchers.IO) { cityName(lat, lon) } ?: "Minha localização"
            val p = Place(id = "current", name = name, lat = lat, lon = lon, isCurrent = true)
            val idx = places.indexOfFirst { it.isCurrent }
            if (idx >= 0) places[idx] = p else places.add(0, p)
            store.savePlaces(places)
            load(p, force = true)
        }
    }

    @Suppress("DEPRECATION")
    private fun cityName(lat: Double, lon: Double): String? = try {
        if (!Geocoder.isPresent()) null
        else Geocoder(getApplication(), Locale("pt", "BR")).getFromLocation(lat, lon, 1)
            ?.firstOrNull()
            ?.let { it.locality ?: it.subAdminArea ?: it.adminArea }
    } catch (e: Exception) {
        null
    }
}
