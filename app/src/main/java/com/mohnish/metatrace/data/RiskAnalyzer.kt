package com.mohnish.metatrace.data

object RiskAnalyzer {
    fun analyze(tags: List<MetadataTag>, gps: GpsIntel?): PrivacyIntel {
        val signals = mutableListOf<PrivacySignal>()
        val names = tags.map { it.name.trim().lowercase() }
        val normalizedNames = names.map { it.replace(Regex("[^a-z0-9]"), "") }
        val directories = tags.map { it.directory.trim().lowercase() }

        if (gps != null) {
            signals += PrivacySignal(
                title = "Precise location embedded",
                detail = "Latitude/longitude are present and can expose where the image was captured.",
                weight = 55
            )
        }

        if (names.any { it.contains("serial") || it.contains("unique camera model") }) {
            signals += PrivacySignal(
                "Device serial trace",
                "A serial/unique camera identifier appears in metadata.",
                24
            )
        }

        if (names.any {
                it == "owner name" || it == "artist" || it == "creator" ||
                    it.contains("by-line") || it.contains("author") || it.contains(":creator")
            }
        ) {
            signals += PrivacySignal(
                "Creator identity",
                "Creator/owner identity metadata is present.",
                14
            )
        }

        if (names.any {
                it.contains("date/time original") || it.contains("datetimeoriginal") ||
                    it.contains("create date") || it.contains("date created")
            } || normalizedNames.any { it.contains("createdate") || it.contains("datetimeoriginal") }
        ) {
            signals += PrivacySignal(
                "Capture timestamp",
                "Original capture date/time metadata is present.",
                9
            )
        }

        if (names.any {
                it == "model" || it == "make" || it.contains("camera model") ||
                    it.contains("lens model") || it.contains("lens make")
            } || directories.any { it.contains("makernote") }
        ) {
            signals += PrivacySignal(
                "Device fingerprint",
                "Camera/phone or lens identity metadata is present.",
                7
            )
        }

        if (names.any {
                it == "software" || it.contains("creator tool") ||
                    it.contains("processing software") || it.contains("host computer")
            }
        ) {
            signals += PrivacySignal(
                "Software trail",
                "Editing/capture software metadata is present.",
                5
            )
        }

        val score = signals.sumOf { it.weight }.coerceIn(0, 100)
        val level = when {
            score >= 80 -> PrivacyLevel.CRITICAL
            score >= 55 -> PrivacyLevel.HIGH
            score >= 25 -> PrivacyLevel.MODERATE
            else -> PrivacyLevel.LOW
        }
        return PrivacyIntel(score, level, signals.sortedByDescending { it.weight })
    }
}
