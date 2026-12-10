package br.ia.nauta.xipox

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class NotificationCollectorService : NotificationListenerService() {
    override fun onListenerConnected() {
        ListenerStateStore(this).setConnected(true)
    }

    override fun onListenerDisconnected() {
        ListenerStateStore(this).setConnected(false)
    }

    override fun onNotificationPosted(notification: StatusBarNotification?) {
        if (notification == null || !BankNotificationSource.isAllowed(notification.packageName)) return
        val capturedAt = System.currentTimeMillis()
        ListenerStateStore(this).markCaptured(capturedAt)
        val event = CollectorEvent.from(notification, capturedAt)
        if (EventQueue(this).enqueue(event)) DeliveryScheduler.schedule(this)
    }
}
