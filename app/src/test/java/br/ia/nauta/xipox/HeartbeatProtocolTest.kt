package br.ia.nauta.xipox

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HeartbeatProtocolTest {
    @Test
    fun heartbeatGoesToTheSameServerAsTheNotifications() {
        assertEquals(
            "https://nauta.ia.br/api/xipox/heartbeats",
            HeartbeatProtocol.endpointFor("https://nauta.ia.br/api/xipox/notifications"),
        )
        assertEquals(
            "https://lab.example/api/xipox/heartbeats",
            HeartbeatProtocol.endpointFor("  https://lab.example/api/xipox/notifications "),
        )
        assertNull(HeartbeatProtocol.endpointFor("https://nauta.ia.br/outro"))
    }

    @Test
    fun networkPrefersWifiAndReportsNoNetwork() {
        assertEquals("none", HeartbeatProtocol.networkName(false, wifi = true, cellular = false, ethernet = false))
        assertEquals("wifi", HeartbeatProtocol.networkName(true, wifi = true, cellular = true, ethernet = false))
        assertEquals("cellular", HeartbeatProtocol.networkName(true, wifi = false, cellular = true, ethernet = false))
        assertEquals("other", HeartbeatProtocol.networkName(true, wifi = false, cellular = false, ethernet = false))
    }

    @Test
    fun batteryReadingsAreNormalized() {
        assertEquals(31.4, HeartbeatProtocol.temperatureC(314)!!, 0.001)
        assertNull(HeartbeatProtocol.temperatureC(-1000))
        assertEquals(87, HeartbeatProtocol.batteryPercent(87, 100))
        assertEquals(50, HeartbeatProtocol.batteryPercent(128, 256))
        assertNull(HeartbeatProtocol.batteryPercent(-1, 100))
    }

    @Test
    fun bootAndUpdateAreTold() {
        assertEquals("boot", HeartbeatProtocol.reasonFor("android.intent.action.BOOT_COMPLETED"))
        assertEquals("update", HeartbeatProtocol.reasonFor("android.intent.action.MY_PACKAGE_REPLACED"))
        assertEquals("manual", HeartbeatProtocol.reasonFor(null))
    }
}
