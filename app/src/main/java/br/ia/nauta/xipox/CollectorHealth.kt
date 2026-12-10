package br.ia.nauta.xipox

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import org.json.JSONObject

// Estado do leitor de notificações, gravado pelo próprio serviço: o Android
// não oferece outra forma de saber se ele está conectado agora.
internal class ListenerStateStore(context: Context) {
    private val preferences = context.getSharedPreferences("xipox-listener", Context.MODE_PRIVATE)

    fun setConnected(connected: Boolean) {
        preferences.edit().putBoolean("connected", connected).apply()
    }

    fun connected(): Boolean = preferences.getBoolean("connected", false)

    fun markCaptured(at: Long) {
        preferences.edit().putLong("last-captured-at", at).apply()
    }

    fun lastCapturedAt(): Long? = preferences.getLong("last-captured-at", 0L).takeIf { it > 0 }
}

internal object CollectorHealth {
    fun listenerPermission(context: Context): Boolean {
        val expected = ComponentName(context, NotificationCollectorService::class.java)
        val enabled =
            Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
        return enabled.split(':').mapNotNull(ComponentName::unflattenFromString).any { it == expected }
    }

    fun appVersion(context: Context): String =
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
        } catch (_: Exception) {
            "?"
        }

    // O corpo do sinal de vida. Nada de conteúdo de notificação: só estado.
    fun snapshot(context: Context, reason: String, sentAt: Long = System.currentTimeMillis()): String {
        val permission = listenerPermission(context)
        val listenerState = ListenerStateStore(context)
        val queue = EventQueue(context)
        val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val power = context.getSystemService(PowerManager::class.java)
        val status = battery?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging =
            status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        return JSONObject()
            .put("schemaVersion", HeartbeatProtocol.SCHEMA_VERSION)
            .put("sentAt", sentAt)
            .put("appVersion", appVersion(context).take(20))
            .put("reason", reason)
            .put(
                "android",
                JSONObject().put("sdk", Build.VERSION.SDK_INT).put("model", Build.MODEL.orEmpty().take(60)),
            ).put(
                "listener",
                JSONObject()
                    .put("permission", permission)
                    .put("connected", permission && listenerState.connected()),
            ).put(
                "battery",
                JSONObject()
                    .put(
                        "percent",
                        battery?.let {
                            HeartbeatProtocol.batteryPercent(
                                it.getIntExtra(BatteryManager.EXTRA_LEVEL, -1),
                                it.getIntExtra(BatteryManager.EXTRA_SCALE, -1),
                            )
                        } ?: JSONObject.NULL,
                    ).put("charging", charging)
                    .put(
                        "temperatureC",
                        battery?.let {
                            HeartbeatProtocol.temperatureC(it.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1000))
                        } ?: JSONObject.NULL,
                    ).put("optimizationIgnored", power?.isIgnoringBatteryOptimizations(context.packageName) ?: JSONObject.NULL)
                    .put("powerSave", power?.isPowerSaveMode ?: JSONObject.NULL),
            ).put("network", network(context))
            .put(
                "queue",
                JSONObject().put("size", queue.count()).put("oldestAt", queue.oldestCreatedAt() ?: JSONObject.NULL),
            ).put("lastCapturedAt", listenerState.lastCapturedAt() ?: JSONObject.NULL)
            .toString()
    }

    private fun network(context: Context): String {
        val connectivity = context.getSystemService(ConnectivityManager::class.java)
        val capabilities = connectivity?.activeNetwork?.let(connectivity::getNetworkCapabilities)
        return HeartbeatProtocol.networkName(
            connected = capabilities != null,
            wifi = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true,
            cellular = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true,
            ethernet = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true,
        )
    }
}
