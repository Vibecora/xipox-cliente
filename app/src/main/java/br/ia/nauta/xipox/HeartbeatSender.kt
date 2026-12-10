package br.ia.nauta.xipox

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

internal data class HeartbeatStatus(
    val sentAt: Long,
    val httpStatus: Int?,
    val clockSkewMs: Long?,
    val clockOk: Boolean?,
)

internal class HeartbeatStatusStore(context: Context) {
    private val preferences = context.getSharedPreferences("xipox-heartbeat", Context.MODE_PRIVATE)

    fun save(status: HeartbeatStatus) {
        preferences
            .edit()
            .putLong("sent-at", status.sentAt)
            .putInt("http-status", status.httpStatus ?: 0)
            .putString("clock-skew-ms", status.clockSkewMs?.toString())
            .putString("clock-ok", status.clockOk?.toString())
            .apply()
    }

    fun load(): HeartbeatStatus? {
        val sentAt = preferences.getLong("sent-at", 0L).takeIf { it > 0 } ?: return null
        return HeartbeatStatus(
            sentAt = sentAt,
            httpStatus = preferences.getInt("http-status", 0).takeIf { it > 0 },
            clockSkewMs = preferences.getString("clock-skew-ms", null)?.toLongOrNull(),
            clockOk = preferences.getString("clock-ok", null)?.toBooleanStrictOrNull(),
        )
    }
}

internal object HeartbeatSender {
    // Devolve true quando vale tentar de novo (rede ou servidor fora). Um
    // servidor antigo, sem a rota, responde 404: não adianta insistir.
    fun send(context: Context, reason: String): Boolean {
        val settings = SettingsStore(context).load()
        val endpoint = HeartbeatProtocol.endpointFor(settings.endpoint)
        if (endpoint == null || !SettingsStore.validEndpoint(endpoint) || settings.token.isBlank()) return false
        val sentAt = System.currentTimeMillis()
        val bytes = CollectorHealth.snapshot(context, reason, sentAt).toByteArray(StandardCharsets.UTF_8)
        var connection: HttpURLConnection? = null
        val store = HeartbeatStatusStore(context)
        return try {
            connection = URL(endpoint).openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.doOutput = true
            connection.setFixedLengthStreamingMode(bytes.size)
            connection.setRequestProperty("Authorization", "Bearer ${settings.token}")
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.setRequestProperty("User-Agent", "Xipox-Android/0.3")
            connection.outputStream.use { it.write(bytes) }
            val status = connection.responseCode
            val body =
                (if (status in 200..299) connection.inputStream else connection.errorStream)
                    ?.bufferedReader(StandardCharsets.UTF_8)
                    ?.use { it.readText().take(4096) }
            val json = body?.let { runCatching { JSONObject(it) }.getOrNull() }
            store.save(
                HeartbeatStatus(
                    sentAt = sentAt,
                    httpStatus = status,
                    clockSkewMs = json?.takeIf { it.has("clockSkewMs") }?.optLong("clockSkewMs"),
                    clockOk = json?.takeIf { it.has("clockOk") }?.optBoolean("clockOk"),
                ),
            )
            deliveryActionFor(status) == DeliveryAction.RETRY && status != 404
        } catch (_: Exception) {
            store.save(HeartbeatStatus(sentAt, null, null, null))
            true
        } finally {
            connection?.disconnect()
        }
    }
}
