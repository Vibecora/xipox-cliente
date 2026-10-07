package br.ia.nauta.xipox

import android.content.Context

internal data class DeliveryStatus(
    val state: String,
    val attemptedAt: Long,
    val httpStatus: Int?,
    val detail: String?,
    val delivered: Int,
    val rejected: Int,
    val remaining: Int,
)

internal class DeliveryStatusStore(context: Context) {
    private val preferences =
        context.getSharedPreferences("xipox-delivery-status", Context.MODE_PRIVATE)

    fun save(status: DeliveryStatus) {
        preferences
            .edit()
            .putString("state", status.state)
            .putLong("attempted_at", status.attemptedAt)
            .putInt("http_status", status.httpStatus ?: 0)
            .putString("detail", status.detail)
            .putInt("delivered", status.delivered)
            .putInt("rejected", status.rejected)
            .putInt("remaining", status.remaining)
            .apply()
    }

    fun load(): DeliveryStatus? {
        val state = preferences.getString("state", null) ?: return null
        return DeliveryStatus(
            state = state,
            attemptedAt = preferences.getLong("attempted_at", 0L),
            httpStatus = preferences.getInt("http_status", 0).takeIf { it > 0 },
            detail = preferences.getString("detail", null),
            delivered = preferences.getInt("delivered", 0),
            rejected = preferences.getInt("rejected", 0),
            remaining = preferences.getInt("remaining", 0),
        )
    }
}

