package br.ia.nauta.xipox

import android.content.Context
import java.net.URL

internal data class CollectorSettings(
    val endpoint: String,
    val token: String,
    val deviceLabel: String,
)

internal class SettingsStore(context: Context, private val crypto: CryptoBox = CryptoBox()) {
    private val preferences = context.getSharedPreferences("xipox-settings", Context.MODE_PRIVATE)

    fun load(): CollectorSettings {
        val encryptedToken = preferences.getString("token", null)
        val token =
            try {
                encryptedToken?.let(crypto::decrypt).orEmpty()
            } catch (_: Exception) {
                ""
            }
        return CollectorSettings(
            endpoint = preferences.getString("endpoint", DEFAULT_ENDPOINT) ?: DEFAULT_ENDPOINT,
            token = token,
            deviceLabel = preferences.getString("device-label", "Celular do caixa") ?: "Celular do caixa",
        )
    }

    fun save(endpoint: String, token: String, deviceLabel: String) {
        require(validEndpoint(endpoint))
        require(token.startsWith("xipox_collector_") && token.length >= 32)
        require(deviceLabel.trim().length in 2..60)
        preferences
            .edit()
            .putString("endpoint", endpoint.trim())
            .putString("token", crypto.encrypt(token.trim()))
            .putString("device-label", deviceLabel.trim())
            .apply()
    }

    fun isConfigured(): Boolean {
        val settings = load()
        return validEndpoint(settings.endpoint) && settings.token.startsWith("xipox_collector_")
    }

    companion object {
        const val DEFAULT_ENDPOINT = "https://nauta.ia.br/api/xipox/notifications"

        fun validEndpoint(value: String): Boolean =
            try {
                val url = URL(value.trim())
                url.protocol == "https" && !url.host.isNullOrBlank() && url.userInfo == null
            } catch (_: Exception) {
                false
            }
    }
}
