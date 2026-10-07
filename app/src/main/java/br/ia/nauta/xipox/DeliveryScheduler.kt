package br.ia.nauta.xipox

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context

internal object DeliveryScheduler {
    private const val JOB_ID = 0x5849504f

    fun schedule(context: Context) {
        val job =
            JobInfo.Builder(JOB_ID, ComponentName(context, DeliveryJobService::class.java))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPersisted(true)
                .setBackoffCriteria(30_000L, JobInfo.BACKOFF_POLICY_EXPONENTIAL)
                .build()
        context.getSystemService(JobScheduler::class.java).schedule(job)
    }
}
