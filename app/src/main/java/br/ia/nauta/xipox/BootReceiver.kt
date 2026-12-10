package br.ia.nauta.xipox

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (EventQueue(context).count() > 0) DeliveryScheduler.schedule(context)
        if (!SettingsStore(context).isConfigured()) return
        HeartbeatScheduler.ensurePeriodic(context)
        HeartbeatScheduler.sendSoon(context, HeartbeatProtocol.reasonFor(intent?.action))
    }
}
