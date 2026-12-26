package com.example.worldcup2026

import com.example.worldcup2026.ui.AdBlockerDetector
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdBlockerDetectorTest {

    @Test
    fun sinkholeIpv4AndIpv6Detected() {
        assertTrue(AdBlockerDetector.isSinkholeIp("0.0.0.0"))
        assertTrue(AdBlockerDetector.isSinkholeIp("127.0.0.1"))
        assertTrue(AdBlockerDetector.isSinkholeIp("::"))
        assertTrue(AdBlockerDetector.isSinkholeIp("::1"))
        assertTrue(AdBlockerDetector.isSinkholeIp("0:0:0:0:0:0:0:0"))
        assertTrue(AdBlockerDetector.isSinkholeIp("0:0:0:0:0:0:0:1"))
        assertTrue(AdBlockerDetector.evaluateProbe(listOf("0.0.0.0", "104.18.10.20"), null, true))
    }

    @Test
    fun ipv4MappedIpv6AndPublicIpsAreNotSinkholes() {
        assertFalse(AdBlockerDetector.isSinkholeIp("::ffff:104.18.10.20"))
        assertFalse(AdBlockerDetector.isSinkholeIp("104.18.10.20"))
        assertFalse(AdBlockerDetector.evaluateProbe(listOf("::ffff:104.18.10.20", "104.18.10.20"), null, true))
    }

    @Test
    fun adDnsFailureWithControlResolvedDetectsBlocker() {
        assertTrue(AdBlockerDetector.evaluateProbe(listOf(null, "104.18.10.20"), "150.136.1.2", true))
    }

    @Test
    fun adDnsFailureWithControlFailureIsNotFalsePositive() {
        assertFalse(AdBlockerDetector.evaluateProbe(listOf(null, null), null, true))
        assertFalse(AdBlockerDetector.evaluateProbe(listOf(null, null), "0.0.0.0", true))
    }

    @Test
    fun withoutValidatedInternetReturnsFalse() {
        assertFalse(AdBlockerDetector.evaluateProbe(listOf("0.0.0.0", null), "150.136.1.2", false))
    }
}
