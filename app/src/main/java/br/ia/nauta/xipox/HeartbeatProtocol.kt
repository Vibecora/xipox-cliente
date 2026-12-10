package br.ia.nauta.xipox

// Regras puras do sinal de vida (0.3.0), sem dependência do Android, para
// caber nos testes de unidade. O protocolo está em PROTOCOLO.md.
internal object HeartbeatProtocol {
    const val SCHEMA_VERSION = 1

    // A cada 15 min (o mínimo do JobScheduler). Sem serviço em primeiro plano:
    // o Android pode adiar, e o servidor só considera o aparelho calado depois
    // de 45 min sem sinal.
    const val PERIOD_MS = 15 * 60 * 1000L

    // O sinal vai ao mesmo servidor dos avisos: troca só o último trecho do
    // caminho. Endereço que não termina em /notifications não tem sinal.
    fun endpointFor(notificationsEndpoint: String): String? {
        val trimmed = notificationsEndpoint.trim()
        if (!trimmed.endsWith("/notifications")) return null
        return trimmed.removeSuffix("/notifications") + "/heartbeats"
    }

    fun networkName(connected: Boolean, wifi: Boolean, cellular: Boolean, ethernet: Boolean): String =
        when {
            !connected -> "none"
            wifi -> "wifi"
            cellular -> "cellular"
            ethernet -> "ethernet"
            else -> "other"
        }

    // O Android informa a temperatura em décimos de grau; ausente vem como -1
    // ou valor absurdo.
    fun temperatureC(tenths: Int): Double? = if (tenths in -400..1000) tenths / 10.0 else null

    fun batteryPercent(level: Int, scale: Int): Int? =
        if (level < 0 || scale <= 0) null else ((level * 100) / scale).coerceIn(0, 100)

    fun reasonFor(action: String?): String =
        when (action) {
            "android.intent.action.BOOT_COMPLETED" -> "boot"
            "android.intent.action.MY_PACKAGE_REPLACED" -> "update"
            else -> "manual"
        }
}
