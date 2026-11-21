package br.ia.nauta.xipox

/** App packages that may send payment notification events to Xipox. */
internal object BankNotificationSource {
    const val NUBANK_PACKAGE = "com.nu.production"
    const val PAGBANK_PACKAGE = "br.com.uol.ps.myaccount"

    fun isAllowed(packageName: String?): Boolean =
        packageName == NUBANK_PACKAGE || packageName == PAGBANK_PACKAGE
}
