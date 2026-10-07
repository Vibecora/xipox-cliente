package br.ia.nauta.xipox

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (EventQueue(context).count() > 0) DeliveryScheduler.schedule(context)
    }
}
