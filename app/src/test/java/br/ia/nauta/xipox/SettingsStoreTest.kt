package br.ia.nauta.xipox

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsStoreTest {
    @Test
    fun endpointRequiresHttpsWithoutEmbeddedCredentials() {
        assertTrue(SettingsStore.validEndpoint("https://nauta.ia.br/api/xipox/notifications"))
        assertFalse(SettingsStore.validEndpoint("http://nauta.ia.br/api/xipox/notifications"))
        assertFalse(SettingsStore.validEndpoint("https://user:secret@nauta.ia.br/api/xipox/notifications"))
    }
}
