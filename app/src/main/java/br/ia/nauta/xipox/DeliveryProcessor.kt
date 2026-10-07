package br.ia.nauta.xipox

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.concurrent.locks.ReentrantLock

internal data class DeliveryReport(
    val state: String,
    val delivered: Int,
    val rejected: Int,
    val remaining: Int,
    val httpStatus: Int? = null,
    val detail: String? = null,
    val needsRetry: Boolean = false,
)

private data class ServerResponse(val status: Int, val body: String?)

internal class DeliveryProcessor(private val context: Context) {
    fun deliverPending(stopped: () -> Boolean = { false }): DeliveryReport {
        if (!deliveryLock.tryLock()) {
            return DeliveryReport(
                state = "busy",
                delivered = 0,
                rejected = 0,
                remaining = EventQueue(context).count(),
                detail = "Já existe um envio em andamento.",
                needsRetry = true,
            )
        }
        return try {
            deliverLocked(stopped)
        } finally {
            deliveryLock.unlock()
        }
    }

    private fun deliverLocked(stopped: () -> Boolean): DeliveryReport {
        val settings = SettingsStore(context).load()
        val queue = EventQueue(context)
        val statusStore = DeliveryStatusStore(context)
        if (!SettingsStore.validEndpoint(settings.endpoint) || settings.token.isBlank()) {
            return finish(
                statusStore,
                DeliveryReport(
                    state = "configuration",
                    delivered = 0,
                    rejected = 0,
                    remaining = queue.count(),
                    detail = "Salve um endereço HTTPS e uma chave do coletor.",
                ),
            )
        }

        statusStore.save(
            DeliveryStatus(
                state = "sending",
                attemptedAt = System.currentTimeMillis(),
                httpStatus = null,
                detail = "Enviando a fila ao servidor…",
                delivered = 0,
                rejected = 0,
                remaining = queue.count(),
            ),
        )

        var delivered = 0
        var rejected = 0
        var lastDetail: String? = null
        var lastRejectedStatus: Int? = null
        var lastRejectedDetail: String? = null
        while (!stopped()) {
            val event = queue.next(limit = 1).firstOrNull() ?: break
            val response = send(settings, event.payload)
            if (response == null) {
                queue.markFailure(event.id, "network")
                return finish(
                    statusStore,
                    DeliveryReport(
                        state = "retry",
                        delivered = delivered,
                        rejected = rejected,
                        remaining = queue.count(),
                        detail = "Sem resposta do servidor. O Xipox tentará novamente.",
                        needsRetry = true,
                    ),
                )
            }

            val detail = responseDetail(response)
            when (deliveryActionFor(response.status)) {
                DeliveryAction.ACCEPT -> {
                    queue.remove(event.id)
                    delivered += 1
                    lastDetail = detail ?: "Evento confirmado pelo servidor."
                }

                DeliveryAction.REJECT -> {
                    // O mesmo payload sempre receberá a mesma rejeição. Retirá-lo da
                    // fila evita que uma notificação defeituosa bloqueie as seguintes.
                    queue.remove(event.id)
                    rejected += 1
                    lastRejectedStatus = response.status
                    lastRejectedDetail = detail ?: "evento-incompativel"
                }

                DeliveryAction.UNAUTHORIZED -> {
                    queue.markFailure(event.id, "unauthorized")
                    return finish(
                        statusStore,
                        DeliveryReport(
                            state = "unauthorized",
                            delivered = delivered,
                            rejected = rejected,
                            remaining = queue.count(),
                            httpStatus = response.status,
                            detail = "A chave do coletor foi recusada. Gere uma nova chave no site e salve-a no aparelho.",
                        ),
                    )
                }

                DeliveryAction.RETRY -> {
                    queue.markFailure(event.id, "http-${response.status}")
                    return finish(
                        statusStore,
                        DeliveryReport(
                            state = "retry",
                            delivered = delivered,
                            rejected = rejected,
                            remaining = queue.count(),
                            httpStatus = response.status,
                            detail = detail ?: "Servidor indisponível; o Xipox tentará novamente.",
                            needsRetry = true,
                        ),
                    )
                }
            }
        }

        val remaining = queue.count()
        val state =
            when {
                stopped() && remaining > 0 -> "retry"
                rejected > 0 -> "rejected"
                delivered > 0 -> "delivered"
                else -> "empty"
            }
        return finish(
            statusStore,
            DeliveryReport(
                state = state,
                delivered = delivered,
                rejected = rejected,
                remaining = remaining,
                httpStatus = lastRejectedStatus,
                detail =
                    when (state) {
                        "rejected" ->
                            "$rejected evento(s) rejeitado(s); os demais continuaram. Última rejeição: $lastRejectedDetail."
                        "delivered" -> lastDetail ?: "Fila entregue ao servidor."
                        "empty" -> "Nenhum evento aguardando envio."
                        else -> "Envio interrompido; o Xipox tentará novamente."
                    },
                needsRetry = remaining > 0 && state == "retry",
            ),
        )
    }

    private fun finish(store: DeliveryStatusStore, report: DeliveryReport): DeliveryReport {
        store.save(
            DeliveryStatus(
                state = report.state,
                attemptedAt = System.currentTimeMillis(),
                httpStatus = report.httpStatus,
                detail = report.detail,
                delivered = report.delivered,
                rejected = report.rejected,
                remaining = report.remaining,
            ),
        )
        return report
    }

    private fun send(settings: CollectorSettings, payload: String): ServerResponse? {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(settings.endpoint)
            if (url.protocol != "https") return ServerResponse(403, null)
            val bytes = payload.toByteArray(StandardCharsets.UTF_8)
            connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.doOutput = true
            connection.setFixedLengthStreamingMode(bytes.size)
            connection.setRequestProperty("Authorization", "Bearer ${settings.token}")
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.setRequestProperty("User-Agent", "Xipox-Android/0.2")
            connection.outputStream.use { it.write(bytes) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText().take(4096) }
            ServerResponse(status, body)
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun responseDetail(response: ServerResponse): String? {
        val body = response.body?.takeIf { it.isNotBlank() } ?: return null
        return try {
            val json = JSONObject(body)
            when {
                response.status in 200..299 -> {
                    val recognition = json.optString("recognition").takeIf { it.isNotBlank() }
                    val reconciliation = json.optString("reconciliation").takeIf { it.isNotBlank() }
                    listOfNotNull(recognition, reconciliation).joinToString(" · ").ifBlank { null }
                }

                else -> json.optString("error").takeIf { it.isNotBlank() }
            }
        } catch (_: Exception) {
            null
        }
    }

    private companion object {
        val deliveryLock = ReentrantLock()
    }
}
