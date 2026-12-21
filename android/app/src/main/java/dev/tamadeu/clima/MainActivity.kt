package dev.tamadeu.clima

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import dev.tamadeu.clima.ui.BottomBar
import dev.tamadeu.clima.ui.CitiesScreen
import dev.tamadeu.clima.ui.WeatherPage
import dev.tamadeu.clima.ui.WeatherVm
import dev.tamadeu.clima.widget.RefreshWorker
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val vm: WeatherVm by viewModels()

    private val permission = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result -> if (result.values.any { it }) locate() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { App(vm, onLocate = ::requestLocation) }
        if (savedInstanceState == null) {
            requestLocation()
            RefreshWorker.schedule(this)
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refreshAll()
    }

    private fun hasPermission() = listOf(
        Manifest.permission.ACCESS_COARSE_LOCATION,
        Manifest.permission.ACCESS_FINE_LOCATION,
    ).any { ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED }

    private fun requestLocation() {
        if (hasPermission()) locate()
        else permission.launch(
            arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
        )
    }

    @SuppressLint("MissingPermission")
    private fun locate() {
        val lm = getSystemService(LocationManager::class.java) ?: return
        val enabled = lm.getProviders(true)
        // Última posição conhecida: resposta instantânea.
        enabled.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
            ?.let { vm.setCurrent(it.latitude, it.longitude) }
        // Posição atual: chega um pouco depois e corrige se você mudou de lugar.
        val provider = when {
            LocationManager.NETWORK_PROVIDER in enabled -> LocationManager.NETWORK_PROVIDER
            LocationManager.GPS_PROVIDER in enabled -> LocationManager.GPS_PROVIDER
            else -> return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            lm.getCurrentLocation(provider, null, mainExecutor) { loc ->
                if (loc != null) vm.setCurrent(loc.latitude, loc.longitude)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun App(vm: WeatherVm, onLocate: () -> Unit) {
    MaterialTheme(colorScheme = darkColorScheme()) {
        var showList by rememberSaveable { mutableStateOf(false) }
        val pager = rememberPagerState(pageCount = { vm.places.size })
        val scope = rememberCoroutineScope()

        Box(Modifier.fillMaxSize().background(Color(0xFF0B1633))) {
            if (vm.places.isEmpty()) {
                Column(
                    Modifier.fillMaxSize().padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Clima", fontSize = 40.sp, color = Color.White)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Permita a localização ou busque uma cidade pra ver a previsão.",
                        color = Color.White.copy(alpha = 0.7f), textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(24.dp))
                    Button(onClick = onLocate) { Text("Usar minha localização") }
                    TextButton(onClick = { showList = true }) { Text("Buscar cidade", color = Color.White) }
                }
            } else {
                HorizontalPager(
                    state = pager,
                    modifier = Modifier.fillMaxSize(),
                    beyondViewportPageCount = 1,
                    key = { vm.places.getOrNull(it)?.id ?: it.toString() },
                ) { i ->
                    val p = vm.places.getOrNull(i)
                    if (p != null) WeatherPage(p, vm.states[p.id], onRetry = { vm.load(p, force = true) })
                }
                BottomBar(
                    count = vm.places.size,
                    page = pager.currentPage,
                    firstIsCurrent = vm.places.firstOrNull()?.isCurrent == true,
                    onList = { showList = true },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }

            AnimatedVisibility(
                visible = showList,
                enter = fadeIn() + slideInVertically { it / 10 },
                exit = fadeOut(),
            ) {
                CitiesScreen(
                    vm = vm,
                    onPick = { i ->
                        showList = false
                        scope.launch { pager.scrollToPage(i) }
                    },
                    onLocate = onLocate,
                    onClose = { showList = false },
                )
            }
        }

        BackHandler(enabled = showList) { showList = false }
    }
}
