# META//TRACE — cumulative M3

## M1 Premium Foundation — implemented
- Native Android / Kotlin / Jetpack Compose foundation.
- Cyber-forensics visual system from day one, not a placeholder UI.
- Storage Access Framework file picker: no broad gallery/storage permission.
- Bounded preview decoding to reduce large-image memory pressure.
- Local-only scan pipeline and no INTERNET permission.
- File identity, MIME, byte size, dimensions and SHA-256/MD5 hashes.

## M2 Deep Metadata Engine — implemented
- metadata-extractor deep traversal of all discovered directories and tags.
- EXIF, XMP, IPTC, ICC, GPS, MakerNote, JPEG/PNG/WebP/TIFF structure grouping.
- Full XMP property-map expansion instead of only the XMP value-count pseudo tag.
- Unknown/other directory preservation; parser errors surface in the console.
- AndroidX ExifInterface fallback path for GPS/key EXIF compatibility.
- Signature-based format detection independent of filename extension.

## M3 GPS Intelligence — implemented
- Latitude/longitude, altitude, image direction, GPS date/time when embedded.
- GPS privacy exposure scoring and finding cards.
- One-tap coordinate copy.
- One-tap external map handoff using a `geo:` intent.
- Clear "ABSENT" state when location metadata is not in the file.

## Explicitly not claimed yet
M4+ work such as embedded preview extraction, sanitization, batch comparison, evidence exports and final release hardening remains future cumulative work.


## v0.3.2 build repair
The second supplied CI run reached Kotlin source compilation and exposed one nullability error in the file-size fallback. That source-level compiler error is fixed without changing M1-M3 feature scope.
