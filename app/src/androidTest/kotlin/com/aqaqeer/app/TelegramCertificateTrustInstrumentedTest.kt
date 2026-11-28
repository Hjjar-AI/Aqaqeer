package com.aqaqeer.app

import android.os.Build
import com.aqaqeer.app.sync.SnapshotReadError
import com.aqaqeer.app.sync.toSnapshotReadFailure
import com.aqaqeer.app.ui.connectionVerificationMessage
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException
import java.security.cert.CertPathValidatorException
import java.security.cert.CertificateExpiredException
import java.security.cert.PKIXReason
import javax.net.ssl.SSLHandshakeException

class TelegramCertificateTrustInstrumentedTest {
    @Test fun missingTrustAnchorUsesSpecificMessageAndOtherFailuresStayGeneric() {
        fun handshake(cause: Throwable) = SSLHandshakeException("Synthetic HTTPS handshake").apply { initCause(cause) }
        fun assertMissingAnchor(error: IOException) {
            val failure = error.toSnapshotReadFailure()
            assertEquals(SnapshotReadError.CERTIFICATE_TRUST, failure.error)
            assertEquals(uiText(R.string.shared_telegram_certificate_trust_error), connectionVerificationMessage(failure))
        }

        val legacy = CertPathValidatorException("Trust anchor for certification path not found.")
        assertMissingAnchor(IOException("Synthetic connection error", handshake(legacy)))
        if (Build.VERSION.SDK_INT >= 24) {
            assertMissingAnchor(handshake(CertPathValidatorException(null, null, null, -1, PKIXReason.NO_TRUST_ANCHOR)))
        }
        for (error in listOf(handshake(CertPathValidatorException("Expired", CertificateExpiredException())),
                SSLHandshakeException("Synthetic hostname mismatch"), SocketTimeoutException(),
                IOException("Outside a handshake", legacy))) {
            val failure = error.toSnapshotReadFailure()
            assertEquals(SnapshotReadError.NETWORK, failure.error)
            assertEquals(uiText(R.string.connection_import_network_error), connectionVerificationMessage(failure))
        }
    }
}
