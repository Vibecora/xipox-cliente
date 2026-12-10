package br.ia.nauta.xipox

import android.app.job.JobParameters
import android.app.job.JobService

internal class HeartbeatJobService : JobService() {
    override fun onStartJob(parameters: JobParameters): Boolean {
        val reason = parameters.extras.getString(HeartbeatScheduler.EXTRA_REASON) ?: "periodic"
        Thread {
            val retry = HeartbeatSender.send(applicationContext, reason)
            // Aviso esquecido na fila sai junto com o sinal de vida.
            if (EventQueue(applicationContext).count() > 0) DeliveryScheduler.schedule(applicationContext)
            // O periódico volta sozinho na próxima janela.
            jobFinished(parameters, retry && reason != "periodic")
        }.start()
        return true
    }

    override fun onStopJob(parameters: JobParameters): Boolean = true
}
