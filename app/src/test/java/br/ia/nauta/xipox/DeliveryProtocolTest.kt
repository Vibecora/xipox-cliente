package br.ia.nauta.xipox

import org.junit.Assert.assertEquals
import org.junit.Test

class DeliveryProtocolTest {
    @Test
    fun successfulResponsesAreAccepted() {
        assertEquals(DeliveryAction.ACCEPT, deliveryActionFor(200))
        assertEquals(DeliveryAction.ACCEPT, deliveryActionFor(202))
    }

    @Test
    fun permanentPayloadErrorsDoNotBlockTheQueue() {
        assertEquals(DeliveryAction.REJECT, deliveryActionFor(400))
        assertEquals(DeliveryAction.REJECT, deliveryActionFor(413))
        assertEquals(DeliveryAction.REJECT, deliveryActionFor(415))
    }

    @Test
    fun credentialErrorsAskForAReplacementKey() {
        assertEquals(DeliveryAction.UNAUTHORIZED, deliveryActionFor(401))
        assertEquals(DeliveryAction.UNAUTHORIZED, deliveryActionFor(403))
    }

    @Test
    fun transientErrorsRemainRetryable() {
        assertEquals(DeliveryAction.RETRY, deliveryActionFor(429))
        assertEquals(DeliveryAction.RETRY, deliveryActionFor(500))
        assertEquals(DeliveryAction.RETRY, deliveryActionFor(503))
    }
}
