package com.example.worldcup2026

import android.app.Application
import androidx.work.*
import com.example.worldcup2026.data.sync.SyncWorker
import com.example.worldcup2026.data.util.NotificationHelper
import com.example.worldcup2026.data.util.SoundManager
import com.example.worldcup2026.data.util.AnalyticsManager
import com.example.worldcup2026.data.util.TelemetryReporter
import java.util.concurrent.TimeUnit

class WorldCupApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        com.example.worldcup2026.ui.UnityAdsManager.init(this)
        AnalyticsManager.initialize(this)
        TelemetryReporter.init(this)
        SoundManager.init(this)
        
        // Actualizar proveedores de seguridad TLS para compatibilidad con Android 7-9 (J7 Neo / A5 Pro)
        try {
            com.google.android.gms.security.ProviderInstaller.installIfNeeded(this)
            android.util.Log.d("WorldCupApp", "TLS Security Provider instalado sincrónicamente con éxito")
        } catch (e: Throwable) {
            try {
                com.google.android.gms.security.ProviderInstaller.installIfNeededAsync(this, object : com.google.android.gms.security.ProviderInstaller.ProviderInstallListener {
                    override fun onProviderInstalled() {
                        android.util.Log.d("WorldCupApp", "TLS Security Provider instalado con éxito")
                    }
                    override fun onProviderInstallFailed(errorCode: Int, recoveryIntent: android.content.Intent?) {
                        android.util.Log.w("WorldCupApp", "No se pudo actualizar TLS Security Provider: $errorCode")
                    }
                })
            } catch (e2: Throwable) {
                e2.printStackTrace()
            }
        }

        // Inicializar canales de notificaciones
        NotificationHelper.createNotificationChannel(this)
        
        // Configurar sincronización de fondo
        setupBackgroundSync()
    }

    private fun setupBackgroundSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val syncRequest = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "WorldCupBackgroundSync",
            ExistingPeriodicWorkPolicy.KEEP,
            syncRequest
        )
    }
}
