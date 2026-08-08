package com.mohnish.metatrace.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RiskAnalyzerTest {
    @Test fun gpsIsHighExposureSignal() {
        val privacy = RiskAnalyzer.analyze(
            emptyList(),
            GpsIntel(25.5, 85.1, source = "test")
        )
        assertTrue(privacy.score >= 55)
        assertEquals(PrivacyLevel.HIGH, privacy.level)
    }

    @Test fun cleanMetadataStartsLow() {
        val privacy = RiskAnalyzer.analyze(emptyList(), null)
        assertEquals(0, privacy.score)
        assertEquals(PrivacyLevel.LOW, privacy.level)
    }

    @Test fun serialAndCreatorIncreaseRisk() {
        val tags = listOf(
            MetadataTag(TagGroup.EXIF, "Exif", "Camera Serial Number", "1234"),
            MetadataTag(TagGroup.IPTC, "IPTC", "Creator", "Example")
        )
        val privacy = RiskAnalyzer.analyze(tags, null)
        assertTrue(privacy.score >= 25)
    }
}
