package com.glitchik.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtractorDownloadPolicyTest {
    @Test
    fun peerTubeDownloadRequiresTheCreatorEnabledDownloadFlag() {
        for (licenceId in 1..7) {
            assertFalse(peerTubeDownloadAllowed(downloadEnabled = false, licenceId = licenceId))
        }
    }

    @Test
    fun peerTubeDownloadAcceptsOnlyItsStandardCreativeCommonsAndPublicDomainLicences() {
        for (licenceId in listOf(1, 2, 4, 5, 7)) {
            assertTrue(peerTubeDownloadAllowed(downloadEnabled = true, licenceId = licenceId))
        }
    }

    @Test
    fun peerTubeDownloadRejectsMissingAllRightsReservedAndUnknownLicences() {
        val rejectedLicences = listOf(-1, 0, 3, 6, 8, 99)
        for (licenceId in rejectedLicences) {
            assertFalse(peerTubeDownloadAllowed(downloadEnabled = true, licenceId = licenceId))
        }
    }
}
