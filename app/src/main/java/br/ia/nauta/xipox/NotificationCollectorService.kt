package br.ia.nauta.xipox

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class NotificationCollectorService : NotificationListenerService() {
    override fun onNotificationPosted(notification: StatusBarNotification?) {
        if (notification?.packageName != NUBANK_PACKAGE) return
        val event = CollectorEvent.from(notification, System.currentTimeMillis())
        if (EventQueue(this).enqueue(event)) DeliveryScheduler.schedule(this)
    }
}
