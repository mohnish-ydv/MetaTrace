package com.mohnish.metatrace.data

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatDetectorTest {
    @Test fun detectsJpeg() {
        assertEquals("JPEG", FormatDetector.detect(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())))
    }

    @Test fun detectsPng() {
        assertEquals("PNG", FormatDetector.detect(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)))
    }

    @Test fun detectsWebp() {
        assertEquals("WebP", FormatDetector.detect("RIFF0000WEBP".toByteArray(Charsets.ISO_8859_1)))
    }

    @Test fun detectsTiffEndianVariants() {
        assertEquals("TIFF", FormatDetector.detect(byteArrayOf(0x49, 0x49, 0x2A, 0x00)))
        assertEquals("TIFF", FormatDetector.detect(byteArrayOf(0x4D, 0x4D, 0x00, 0x2A)))
    }

    @Test fun unknownDoesNotGuessFromNoise() {
        assertEquals("UNKNOWN", FormatDetector.detect(byteArrayOf(1, 2, 3, 4, 5)))
    }
}
