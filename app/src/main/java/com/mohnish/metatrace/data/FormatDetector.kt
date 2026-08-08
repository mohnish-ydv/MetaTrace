package com.mohnish.metatrace.data

object FormatDetector {
    fun detect(header: ByteArray): String {
        if (header.size >= 3 &&
            header[0] == 0xFF.toByte() && header[1] == 0xD8.toByte() && header[2] == 0xFF.toByte()
        ) return "JPEG"

        if (header.size >= 8 && header.copyOfRange(0, 8).contentEquals(
                byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
            )
        ) return "PNG"

        if (header.size >= 12 && ascii(header, 0, 4) == "RIFF" && ascii(header, 8, 4) == "WEBP") {
            return "WebP"
        }

        if (header.size >= 4) {
            val littleTiff = header[0] == 0x49.toByte() && header[1] == 0x49.toByte() &&
                header[2] == 0x2A.toByte() && header[3] == 0x00.toByte()
            val bigTiff = header[0] == 0x4D.toByte() && header[1] == 0x4D.toByte() &&
                header[2] == 0x00.toByte() && header[3] == 0x2A.toByte()
            if (littleTiff || bigTiff) return "TIFF"
        }

        if (header.size >= 12 && ascii(header, 4, 4) == "ftyp") {
            val brand = ascii(header, 8, 4).lowercase()
            return when {
                brand.startsWith("heic") || brand.startsWith("heix") || brand == "mif1" -> "HEIF/HEIC"
                brand.startsWith("avif") || brand == "avis" -> "AVIF"
                else -> "ISO-BMFF"
            }
        }

        if (header.size >= 6) {
            val sig = ascii(header, 0, 6)
            if (sig == "GIF87a" || sig == "GIF89a") return "GIF"
        }

        if (header.size >= 2 && ascii(header, 0, 2) == "BM") return "BMP"

        return "UNKNOWN"
    }

    private fun ascii(bytes: ByteArray, start: Int, count: Int): String {
        if (start < 0 || count <= 0 || start + count > bytes.size) return ""
        return bytes.copyOfRange(start, start + count).toString(Charsets.ISO_8859_1)
    }
}
