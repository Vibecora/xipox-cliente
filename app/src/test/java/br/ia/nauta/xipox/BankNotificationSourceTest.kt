package br.ia.nauta.xipox

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BankNotificationSourceTest {
    @Test
    fun acceptsBothBanks() {
        assertTrue(BankNotificationSource.isAllowed("com.nu.production"))
        assertTrue(BankNotificationSource.isAllowed("br.com.uol.ps.myaccount"))
    }

    @Test
    fun rejectsOtherSources() {
        assertFalse(BankNotificationSource.isAllowed("com.fake.nubank"))
        assertFalse(BankNotificationSource.isAllowed("br.com.uol.ps.smartpos"))
        assertFalse(BankNotificationSource.isAllowed(null))
    }
}
