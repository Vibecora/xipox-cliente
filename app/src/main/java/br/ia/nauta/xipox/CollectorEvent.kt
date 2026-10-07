package br.ia.nauta.xipox

import android.app.Notification
import android.service.notification.StatusBarNotification
import android.util.Base64
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

internal const val NUBANK_PACKAGE = "com.nu.production"
internal const val SCHEMA_VERSION = 1

internal data class CollectorEvent(
    val eventId: String,
    val sourcePackage: String,
    val notificationKey: String,
    val postedAt: Long,
    val capturedAt: Long,
    val title: String?,
    val text: String?,
    val bigText: String?,
) {
    fun toJson(): String =
        JSONObject()
            .put("schemaVersion", SCHEMA_VERSION)
            .put("eventId", eventId)
            .put("sourcePackage", sourcePackage)
            .put("notificationKey", notificationKey.take(256))
            .put("postedAt", postedAt)
            .put("capturedAt", capturedAt)
            .apply {
                title?.take(200)?.let { put("title", it) }
                text?.take(1200)?.let { put("text", it) }
                bigText?.take(2400)?.let { put("bigText", it) }
            }.toString()

    companion object {
        fun from(notification: StatusBarNotification, capturedAt: Long): CollectorEvent {
            val extras = notification.notification.extras
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            val eventId =
                EventIdentity.create(
                    sourcePackage = notification.packageName,
                    notificationKey = notification.key,
                    postedAt = notification.postTime,
                    title = title,
                    text = text,
                    bigText = bigText,
                )
            return CollectorEvent(
                eventId = eventId,
                sourcePackage = notification.packageName,
                notificationKey = notification.key,
                postedAt = notification.postTime,
                capturedAt = capturedAt,
                title = title,
                text = text,
                bigText = bigText,
            )
        }
    }
}

internal object EventIdentity {
    fun create(
        sourcePackage: String,
        notificationKey: String,
        postedAt: Long,
        title: String?,
        text: String?,
        bigText: String?,
    ): String {
        val source =
            listOf(
                sourcePackage,
                notificationKey,
                postedAt.toString(),
                title.orEmpty(),
                text.orEmpty(),
                bigText.orEmpty(),
            ).joinToString("\u0000")
        val digest = MessageDigest.getInstance("SHA-256").digest(source.toByteArray(StandardCharsets.UTF_8))
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }
}
