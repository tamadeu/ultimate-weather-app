package dev.tamadeu.clima.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dev.tamadeu.clima.data.Api
import dev.tamadeu.clima.data.Store
import java.util.concurrent.TimeUnit

/** Busca a previsão do primeiro local a cada 30 min, mesmo com o app fechado, e redesenha os widgets. */
class RefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val store = Store(applicationContext)
        val p = store.places().firstOrNull() ?: return Result.success()
        return try {
            val raw = Api.forecastRaw(p.lat, p.lon)
            Api.parse(raw)
            store.cache(p.id, raw)
            ClimaWidget().updateAll(applicationContext)
            Result.success()
        } catch (e: Exception) {
            // Mesmo sem rede, redesenha: o widget usa a previsão por hora já salva.
            runCatching { ClimaWidget().updateAll(applicationContext) }
            Result.retry()
        }
    }

    companion object {
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<RefreshWorker>(30, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork("clima-refresh", ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
