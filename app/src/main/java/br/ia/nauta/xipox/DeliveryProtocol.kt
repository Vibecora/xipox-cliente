package br.ia.nauta.xipox

internal enum class DeliveryAction {
    ACCEPT,
    REJECT,
    UNAUTHORIZED,
    RETRY,
}

internal fun deliveryActionFor(httpStatus: Int): DeliveryAction =
    when (httpStatus) {
        in 200..299 -> DeliveryAction.ACCEPT
        400, 413, 415 -> DeliveryAction.REJECT
        401, 403 -> DeliveryAction.UNAUTHORIZED
        else -> DeliveryAction.RETRY
    }

