package com.mohnish.metatrace.data

enum class TagGroup(val label: String) {
    FILE("FILE"),
    EXIF("EXIF"),
    XMP("XMP"),
    IPTC("IPTC"),
    ICC("ICC"),
    GPS("GPS"),
    MAKERNOTE("MAKER"),
    STRUCTURE("STRUCT"),
    OTHER("OTHER")
}

data class MetadataTag(
    val group: TagGroup,
    val directory: String,
    val name: String,
    val value: String,
    val tagHex: String? = null
)

data class FileIntel(
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val detectedFormat: String,
    val width: Int?,
    val height: Int?,
    val sha256: String,
    val md5: String
)

data class GpsIntel(
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double? = null,
    val directionDegrees: Double? = null,
    val dateStamp: String? = null,
    val timeStamp: String? = null,
    val source: String
)

enum class PrivacyLevel { LOW, MODERATE, HIGH, CRITICAL }

data class PrivacySignal(
    val title: String,
    val detail: String,
    val weight: Int
)

data class PrivacyIntel(
    val score: Int,
    val level: PrivacyLevel,
    val signals: List<PrivacySignal>
)

data class ScanReport(
    val file: FileIntel,
    val tags: List<MetadataTag>,
    val gps: GpsIntel?,
    val privacy: PrivacyIntel,
    val parserErrors: List<String>,
    val durationMs: Long
) {
    val directories: Int get() = tags.map { it.directory }.distinct().size
}
