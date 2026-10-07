package br.ia.nauta.xipox

import android.app.job.JobParameters
import android.app.job.JobService
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

internal class DeliveryJobService : JobService() {
    private val stopped = AtomicBoolean(false)

    override fun onStartJob(parameters: JobParameters): Boolean {
        stopped.set(false)
        Thread {
            val needsRetry = deliverPending()
            jobFinished(parameters, needsRetry)
        }.start()
        return true
    }

    override fun onStopJob(parameters: JobParameters): Boolean {
        stopped.set(true)
        return true
    }

    private fun deliverPending(): Boolean {
        val settings = SettingsStore(this).load()
        if (!SettingsStore.validEndpoint(settings.endpoint) || settings.token.isBlank()) {
            return false
        }
        val queue = EventQueue(this)
        for (event in queue.next()) {
            if (stopped.get()) return true
            when (send(settings, event.payload)) {
                DeliveryResult.ACCEPTED -> queue.remove(event.id)
                DeliveryResult.UNAUTHORIZED -> {
                    queue.markFailure(event.id, "unauthorized")
                    return false
                }
                DeliveryResult.RETRY -> {
                    queue.markFailure(event.id, "retry")
                    return true
                }
            }
        }
        return queue.count() > 0
    }

    private fun send(settings: CollectorSettings, payload: String): DeliveryResult {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(settings.endpoint)
            if (url.protocol != "https") return DeliveryResult.UNAUTHORIZED
            connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.doOutput = true
            connection.setFixedLengthStreamingMode(payload.toByteArray().size)
            connection.setRequestProperty("Authorization", "Bearer ${settings.token}")
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.setRequestProperty("User-Agent", "Xipox-Android/0.1")
            connection.outputStream.use { it.write(payload.toByteArray()) }
            when (connection.responseCode) {
                in 200..299 -> DeliveryResult.ACCEPTED
                401, 403 -> DeliveryResult.UNAUTHORIZED
                else -> DeliveryResult.RETRY
            }
        } catch (_: Exception) {
            DeliveryResult.RETRY
        } finally {
            connection?.disconnect()
        }
    }

    private enum class DeliveryResult {
        ACCEPTED,
        UNAUTHORIZED,
        RETRY,
    }
}
