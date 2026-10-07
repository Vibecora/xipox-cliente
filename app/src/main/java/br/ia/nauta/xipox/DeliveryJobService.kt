package br.ia.nauta.xipox

import android.app.job.JobParameters
import android.app.job.JobService
import java.util.concurrent.atomic.AtomicBoolean

internal class DeliveryJobService : JobService() {
    private val stopped = AtomicBoolean(false)

    override fun onStartJob(parameters: JobParameters): Boolean {
        stopped.set(false)
        Thread {
            val report = DeliveryProcessor(this).deliverPending { stopped.get() }
            jobFinished(parameters, report.needsRetry)
        }.start()
        return true
    }

    override fun onStopJob(parameters: JobParameters): Boolean {
        stopped.set(true)
        return true
    }
}
