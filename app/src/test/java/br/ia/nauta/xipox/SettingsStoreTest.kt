package br.ia.nauta.xipox

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsStoreTest {
    @Test
    fun endpointRequiresHttpsWithoutEmbeddedCredentials() {
        assertTrue(SettingsStore.validEndpoint("https://xipox.example.com/api/xipox/notifications"))
        assertFalse(SettingsStore.validEndpoint("http://xipox.example.com/api/xipox/notifications"))
        assertFalse(SettingsStore.validEndpoint("https://user:secret@xipox.example.com/api/xipox/notifications"))
    }
}
