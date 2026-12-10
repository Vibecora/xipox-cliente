package br.ia.nauta.xipox

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.os.PersistableBundle

internal object HeartbeatScheduler {
    private const val PERIODIC_JOB_ID = 0x58484231
    private const val NOW_JOB_ID = 0x58484232
    const val EXTRA_REASON = "reason"

    // Agenda o periódico só se ele ainda não existe: reagendar a cada
    // abertura do app zeraria o relógio do JobScheduler.
    fun ensurePeriodic(context: Context) {
        val scheduler = context.getSystemService(JobScheduler::class.java)
        if (scheduler.getPendingJob(PERIODIC_JOB_ID) != null) return
        scheduler.schedule(
            JobInfo.Builder(PERIODIC_JOB_ID, ComponentName(context, HeartbeatJobService::class.java))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPersisted(true)
                .setPeriodic(HeartbeatProtocol.PERIOD_MS)
                .setExtras(PersistableBundle().apply { putString(EXTRA_REASON, "periodic") })
                .build(),
        )
    }

    fun sendSoon(context: Context, reason: String) {
        context.getSystemService(JobScheduler::class.java).schedule(
            JobInfo.Builder(NOW_JOB_ID, ComponentName(context, HeartbeatJobService::class.java))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setBackoffCriteria(30_000L, JobInfo.BACKOFF_POLICY_EXPONENTIAL)
                .setExtras(PersistableBundle().apply { putString(EXTRA_REASON, reason) })
                .build(),
        )
    }
}
