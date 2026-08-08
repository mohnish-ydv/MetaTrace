package com.mohnish.metatrace.data

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.exifinterface.media.ExifInterface
import com.drew.imaging.ImageMetadataReader
import com.drew.metadata.Metadata
import com.drew.metadata.exif.GpsDirectory
import com.drew.metadata.xmp.XmpDirectory
import java.io.BufferedInputStream
import java.io.IOException
import java.security.MessageDigest
import kotlin.math.abs
import kotlin.math.roundToInt

class MetadataScanner(private val context: Context) {

    fun scan(uri: Uri): ScanReport {
        val started = System.nanoTime()
        val parserErrors = mutableListOf<String>()
        val tags = mutableListOf<MetadataTag>()

        val fileIntel = inspectFile(uri)
        tags += fileTags(fileIntel)

        var metadata: Metadata? = null
        try {
            context.contentResolver.openInputStream(uri)?.use { raw ->
                BufferedInputStream(raw).use { buffered ->
                    metadata = ImageMetadataReader.readMetadata(buffered)
                }
            } ?: parserErrors.add("Unable to open selected document stream.")
        } catch (t: Throwable) {
            parserErrors += "Deep parser: ${t.message ?: t::class.java.simpleName}"
        }

        metadata?.let { parsed ->
            parsed.directories.forEach { directory ->
                val group = classify(directory.name)
                directory.tags.forEach { tag ->
                    val value = runCatching { tag.description }.getOrNull()
                        ?: runCatching { directory.getString(tag.tagType) }.getOrNull()
                        ?: "<binary/unavailable>"
                    tags += MetadataTag(
                        group = group,
                        directory = directory.name,
                        name = tag.tagName,
                        value = value,
                        tagHex = "0x${tag.tagType.toString(16).uppercase()}"
                    )
                }
                if (directory.hasErrors()) {
                    directory.errors.forEach { parserErrors += "${directory.name}: $it" }
                }
            }

            // XMP uses string paths rather than integer tag IDs. Expand the complete property map
            // so properties such as dc:description are not hidden behind only a value-count tag.
            parsed.getDirectoriesOfType(XmpDirectory::class.java).forEach { xmp ->
                runCatching { xmp.xmpProperties }.getOrNull()?.forEach { (path, value) ->
                    tags += MetadataTag(
                        group = TagGroup.XMP,
                        directory = "XMP Properties",
                        name = path,
                        value = value
                    )
                }
            }
        }

        // AndroidX acts as an independent compatibility path for common EXIF fields. Add only
        // fields not already surfaced by the deep parser to avoid noisy duplicates.
        val existingNames = tags.map { it.name.lowercase() }.toMutableSet()
        androidXExifFallback(uri, parserErrors).forEach { fallback ->
            if (fallback.name.lowercase() !in existingNames) {
                tags += fallback
                existingNames += fallback.name.lowercase()
            }
        }

        val gps = gpsFromMetadata(metadata) ?: gpsFromAndroidX(uri, parserErrors)
        val privacy = RiskAnalyzer.analyze(tags, gps)
        val duration = ((System.nanoTime() - started) / 1_000_000L).coerceAtLeast(1L)

        return ScanReport(
            file = fileIntel,
            tags = tags.distinctBy { listOf(it.group.name, it.directory, it.name, it.value) },
            gps = gps,
            privacy = privacy,
            parserErrors = parserErrors.distinct(),
            durationMs = duration
        )
    }

    private fun inspectFile(uri: Uri): FileIntel {
        val resolver = context.contentResolver
        var name = "selected-image"
        var size = -1L
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val nameIndex = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = c.getColumnIndex(OpenableColumns.SIZE)
                if (nameIndex >= 0) name = c.getString(nameIndex) ?: name
                if (sizeIndex >= 0 && !c.isNull(sizeIndex)) size = c.getLong(sizeIndex)
            }
        }
        if (size < 0) {
            size = runCatching { resolver.openFileDescriptor(uri, "r")?.use { it.statSize } }.getOrNull() ?: -1L
        }

        val mime = resolver.getType(uri) ?: "application/octet-stream"
        val header = ByteArray(32)
        val count = resolver.openInputStream(uri)?.use { it.read(header) } ?: 0
        val format = FormatDetector.detect(if (count > 0) header.copyOf(count) else byteArrayOf())

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val width = bounds.outWidth.takeIf { it > 0 }
        val height = bounds.outHeight.takeIf { it > 0 }

        val sha = MessageDigest.getInstance("SHA-256")
        val md5 = MessageDigest.getInstance("MD5")
        val hashStream = resolver.openInputStream(uri)
            ?: throw IOException("Unable to reopen the selected document for fingerprinting.")
        hashStream.use { stream ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                if (read == 0) continue
                sha.update(buffer, 0, read)
                md5.update(buffer, 0, read)
            }
        }

        return FileIntel(
            displayName = name,
            mimeType = mime,
            sizeBytes = size,
            detectedFormat = format,
            width = width,
            height = height,
            sha256 = sha.digest().toHex(),
            md5 = md5.digest().toHex()
        )
    }

    private fun fileTags(file: FileIntel): List<MetadataTag> = buildList {
        add(MetadataTag(TagGroup.FILE, "File", "File Name", file.displayName))
        add(MetadataTag(TagGroup.FILE, "File", "MIME Type", file.mimeType))
        add(MetadataTag(TagGroup.FILE, "File", "Detected Format", file.detectedFormat))
        add(MetadataTag(TagGroup.FILE, "File", "File Size", humanBytes(file.sizeBytes)))
        if (file.width != null && file.height != null) {
            add(MetadataTag(TagGroup.FILE, "File", "Pixel Dimensions", "${file.width} × ${file.height}"))
        }
        add(MetadataTag(TagGroup.FILE, "Fingerprint", "SHA-256", file.sha256))
        add(MetadataTag(TagGroup.FILE, "Fingerprint", "MD5", file.md5))
    }

    private fun gpsFromMetadata(metadata: Metadata?): GpsIntel? {
        val dir = metadata?.getFirstDirectoryOfType(GpsDirectory::class.java) ?: return null
        val location = runCatching { dir.geoLocation }.getOrNull() ?: return null
        val rawAltitude = runCatching { dir.getDoubleObject(GpsDirectory.TAG_ALTITUDE) }.getOrNull()
        val altitudeRef = runCatching { dir.getInteger(GpsDirectory.TAG_ALTITUDE_REF) }.getOrNull()
        val signedAltitude = rawAltitude?.let { if (altitudeRef == 1) -abs(it) else it }
        return GpsIntel(
            latitude = location.latitude,
            longitude = location.longitude,
            altitudeMeters = signedAltitude,
            directionDegrees = runCatching { dir.getDoubleObject(GpsDirectory.TAG_IMG_DIRECTION) }.getOrNull(),
            dateStamp = runCatching { dir.getString(GpsDirectory.TAG_DATE_STAMP) }.getOrNull(),
            timeStamp = runCatching { dir.getDescription(GpsDirectory.TAG_TIME_STAMP) }.getOrNull(),
            source = "metadata-extractor / EXIF GPS"
        )
    }

    private fun androidXExifFallback(uri: Uri, errors: MutableList<String>): List<MetadataTag> {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                val fields = listOf(
                    "Make" to ExifInterface.TAG_MAKE,
                    "Model" to ExifInterface.TAG_MODEL,
                    "Software" to ExifInterface.TAG_SOFTWARE,
                    "Date/Time" to ExifInterface.TAG_DATETIME,
                    "Date/Time Original" to ExifInterface.TAG_DATETIME_ORIGINAL,
                    "Date/Time Digitized" to ExifInterface.TAG_DATETIME_DIGITIZED,
                    "Exposure Time" to ExifInterface.TAG_EXPOSURE_TIME,
                    "F-Number" to ExifInterface.TAG_F_NUMBER,
                    "Focal Length" to ExifInterface.TAG_FOCAL_LENGTH,
                    "Flash" to ExifInterface.TAG_FLASH,
                    "White Balance" to ExifInterface.TAG_WHITE_BALANCE,
                    "Lens Model" to ExifInterface.TAG_LENS_MODEL,
                    "Orientation" to ExifInterface.TAG_ORIENTATION
                )
                fields.mapNotNull { (name, key) ->
                    exif.getAttribute(key)?.takeIf { it.isNotBlank() }?.let { value ->
                        MetadataTag(TagGroup.EXIF, "AndroidX EXIF fallback", name, value)
                    }
                }
            } ?: emptyList()
        } catch (t: Throwable) {
            // Unsupported containers should not fail the deep scan; record one recoverable event.
            errors += "AndroidX EXIF compatibility: ${t.message ?: t::class.java.simpleName}"
            emptyList()
        }
    }

    private fun gpsFromAndroidX(uri: Uri, errors: MutableList<String>): GpsIntel? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                val latLong = exif.latLong ?: return@use null
                val altitude = exif.getAltitude(Double.NaN).takeUnless { it.isNaN() }
                val direction = exif.getAttributeDouble(ExifInterface.TAG_GPS_IMG_DIRECTION, Double.NaN)
                    .takeUnless { it.isNaN() }
                GpsIntel(
                    latitude = latLong[0],
                    longitude = latLong[1],
                    altitudeMeters = altitude,
                    directionDegrees = direction,
                    dateStamp = exif.getAttribute(ExifInterface.TAG_GPS_DATESTAMP),
                    timeStamp = exif.getAttribute(ExifInterface.TAG_GPS_TIMESTAMP),
                    source = "AndroidX ExifInterface fallback"
                )
            }
        } catch (t: Throwable) {
            errors += "EXIF fallback: ${t.message ?: t::class.java.simpleName}"
            null
        }
    }

    private fun classify(directory: String): TagGroup {
        val d = directory.lowercase()
        return when {
            "gps" in d -> TagGroup.GPS
            "xmp" in d -> TagGroup.XMP
            "iptc" in d -> TagGroup.IPTC
            "icc" in d || "color profile" in d -> TagGroup.ICC
            "makernote" in d || "apple" in d || "samsung" in d || "sony" in d || "canon" in d || "nikon" in d || "olympus" in d || "panasonic" in d || "fujifilm" in d -> TagGroup.MAKERNOTE
            "exif" in d || "ifd" in d || "interop" in d -> TagGroup.EXIF
            "jpeg" in d || "png" in d || "webp" in d || "tiff" in d || "file type" in d || "photoshop" in d -> TagGroup.STRUCTURE
            "file" == d -> TagGroup.FILE
            else -> TagGroup.OTHER
        }
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun humanBytes(bytes: Long): String {
        if (bytes < 0) return "Unknown"
        if (bytes < 1024) return "$bytes B"
        val units = arrayOf("KB", "MB", "GB", "TB")
        var value = bytes.toDouble()
        var index = -1
        do {
            value /= 1024.0
            index++
        } while (value >= 1024 && index < units.lastIndex)
        return "${(value * 10).roundToInt() / 10.0} ${units[index]}"
    }
}
