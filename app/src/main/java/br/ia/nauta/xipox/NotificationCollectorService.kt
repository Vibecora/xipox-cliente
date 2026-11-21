package br.ia.nauta.xipox

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class NotificationCollectorService : NotificationListenerService() {
    override fun onNotificationPosted(notification: StatusBarNotification?) {
        if (notification == null || !BankNotificationSource.isAllowed(notification.packageName)) return
        val event = CollectorEvent.from(notification, System.currentTimeMillis())
        if (EventQueue(this).enqueue(event)) DeliveryScheduler.schedule(this)
    }
}
