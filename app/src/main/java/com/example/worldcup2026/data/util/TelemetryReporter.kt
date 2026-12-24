package com.example.worldcup2026.data.util

import android.content.Context
import android.os.Build
import android.util.Log
import com.example.worldcup2026.BuildConfig
import com.example.worldcup2026.data.api.NetworkModule
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

object TelemetryReporter {
    private const val TAG = "TelemetryReporter"
    private const val APP_ID = "ArenaProde"
    private const val PREFS_NAME = "loco_telemetry_prefs"
    private const val KEY_INSTALL_ID = "install_id"
    private const val KEY_LAST_PING_MS = "last_ping_ms"
    private const val CRASH_FILE_NAME = "pending_crash.json"
    private const val PING_THROTTLE_MS = 30L * 60L * 1000L
    private const val CRASH_MAX_AGE_MS = 7L * 24L * 60L * 60L * 1000L
    private const val MAX_STACK_TRACE_LEN = 8000
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private val initialized = AtomicBoolean(false)
    private val inFlightPingUntilMs = AtomicLong(0L)

    fun getOrCreateInstallId(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_INSTALL_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val generated = UUID.randomUUID().toString()
        prefs.edit().putString(KEY_INSTALL_ID, generated).apply()
        return generated
    }

    private fun formatDeviceModel(): String {
        val manufacturer = (Build.MANUFACTURER ?: "").trim()
        val model = (Build.MODEL ?: "").trim()
        val raw = when {
            manufacturer.isEmpty() -> model
            model.isEmpty() -> manufacturer
            model.startsWith(manufacturer, ignoreCase = true) -> model
            else -> "$manufacturer $model"
        }
        return if (raw.length <= 64) raw else raw.substring(0, 64)
    }

    private fun currentChannel(): String = if (BuildConfig.IS_BETA) "beta" else "prod"

    private fun currentOsVersion(): String = "Android ${Build.VERSION.RELEASE ?: Build.VERSION.SDK_INT}"

    private fun currentCountryCode(): String {
        return try {
            val code = Locale.getDefault().country.uppercase(Locale.US)
            if (code.length == 2) code else ""
        } catch (_: Throwable) {
            ""
        }
    }

    private fun readStackTrace(throwable: Throwable): String {
        return try {
            val sw = StringWriter()
            throwable.printStackTrace(PrintWriter(sw))
            val full = sw.toString()
            if (full.length <= MAX_STACK_TRACE_LEN) full else full.substring(0, MAX_STACK_TRACE_LEN)
        } catch (_: Throwable) {
            throwable.toString().take(MAX_STACK_TRACE_LEN)
        }
    }

    fun init(context: Context) {
        if (!initialized.compareAndSet(false, true)) return
        val appContext = context.applicationContext

        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                savePendingCrash(appContext, throwable)
            } catch (_: Throwable) {
                // Nunca bloquear el handler original de Crashlytics / sistema
            } finally {
                previousHandler?.uncaughtException(thread, throwable)
            }
        }

        flushPendingCrashAsync(appContext)
    }

    private fun savePendingCrash(appContext: Context, throwable: Throwable) {
        val payload = JSONObject().apply {
            put("appId", APP_ID)
            put("channel", currentChannel())
            put("installId", getOrCreateInstallId(appContext))
            put("isDev", BuildConfig.DEBUG)
            put("level", "FATAL")
            put("message", (throwable.message ?: throwable.javaClass.simpleName).take(1000))
            put("stackTrace", readStackTrace(throwable))
            put("deviceInfo", "${formatDeviceModel()} (${currentOsVersion()})")
            put("appVersion", BuildConfig.VERSION_NAME)
            put("platform", "Android")
            put("savedAtMs", System.currentTimeMillis())
        }
        val file = File(appContext.filesDir, CRASH_FILE_NAME)
        file.writeText(payload.toString(), Charsets.UTF_8)
    }

    private fun flushPendingCrashAsync(appContext: Context) {
        val worker = Thread({
            try {
                val file = File(appContext.filesDir, CRASH_FILE_NAME)
                if (!file.exists()) return@Thread

                val rawText = file.readText(Charsets.UTF_8)
                val json = JSONObject(rawText)
                val savedAtMs = json.optLong("savedAtMs", 0L)
                if (savedAtMs > 0L && System.currentTimeMillis() - savedAtMs > CRASH_MAX_AGE_MS) {
                    file.delete()
                    return@Thread
                }
                json.remove("savedAtMs")

                val request = Request.Builder()
                    .url("${NetworkModule.BASE_URL}api/Logs")
                    .post(json.toString().toRequestBody(JSON_MEDIA_TYPE))
                    .build()

                NetworkModule.telemetryHttpClient.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        file.delete()
                        Log.d(TAG, "Pending crash enviado OK")
                    } else {
                        Log.w(TAG, "Pending crash fallo HTTP ${response.code}")
                    }
                }
            } catch (e: Throwable) {
                Log.w(TAG, "No se pudo enviar pending crash: ${e.message}")
            }
        }, "TelemetryCrashFlush")
        worker.isDaemon = true
        worker.start()
    }

    fun recordAppOpen(context: Context, force: Boolean = false) {
        val appContext = context.applicationContext
        val now = System.currentTimeMillis()
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastPing = prefs.getLong(KEY_LAST_PING_MS, 0L)

        if (!force && (now - lastPing < PING_THROTTLE_MS || now < inFlightPingUntilMs.get())) {
            return
        }
        inFlightPingUntilMs.set(now + 60_000L)

        val worker = Thread({
            try {
                val payload = JSONObject().apply {
                    put("installId", getOrCreateInstallId(appContext))
                    put("appId", APP_ID)
                    put("channel", currentChannel())
                    put("platform", "Android")
                    put("osVersion", currentOsVersion())
                    put("deviceModel", formatDeviceModel())
                    put("appVersion", BuildConfig.VERSION_NAME)
                    put("buildNumber", BuildConfig.VERSION_CODE)
                    put("countryCode", currentCountryCode())
                    put("isDev", BuildConfig.DEBUG)
                }

                val request = Request.Builder()
                    .url("${NetworkModule.BASE_URL}api/telemetry/ping")
                    .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                    .build()

                NetworkModule.telemetryHttpClient.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        prefs.edit().putLong(KEY_LAST_PING_MS, now).apply()
                        Log.d(TAG, "Ping OK (app=$APP_ID channel=${currentChannel()} isDev=${BuildConfig.DEBUG})")
                    } else {
                        inFlightPingUntilMs.set(0L)
                        Log.w(TAG, "Ping fallo HTTP ${response.code}")
                    }
                }
            } catch (e: Throwable) {
                inFlightPingUntilMs.set(0L)
                Log.w(TAG, "Error enviando ping: ${e.message}")
            }
        }, "TelemetryPing")
        worker.isDaemon = true
        worker.start()
    }
}
