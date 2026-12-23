package com.exelyn.lyndex.domain.service.update

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UpdateServiceTest {
    @Test
    fun newerPatchAndMinorVersionsAreDetected() {
        assertTrue("v0.1.6".isNewerThan("0.1.5"))
        assertTrue("v0.2.0".isNewerThan("0.1.9"))
        assertTrue("1.0".isNewerThan("0.9.9"))
    }

    @Test
    fun sameAndOlderVersionsAreNotNewer() {
        assertFalse("v0.1.6".isNewerThan("0.1.6"))
        assertFalse("v0.1.5".isNewerThan("0.1.6"))
        assertFalse("0.1.6-rc1".isNewerThan("0.1.6"))
    }

    @Test
    fun missingSegmentsCountAsZero() {
        assertFalse("1.0".isNewerThan("1.0.0"))
        assertTrue("1.0.1".isNewerThan("1.0"))
    }
}
