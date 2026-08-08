# META//TRACE

**Image Forensics Console — M1 + M2 + M3 cumulative Android build**

META//TRACE is an offline-first Android image metadata inspector designed for legal, authorized and privacy-conscious analysis. It does not upload selected images, request location permission, or request broad storage access.

### Current capabilities
- Premium cyber-console UI from M1.
- Deep EXIF / XMP / IPTC / ICC / MakerNote and container metadata traversal.
- JPEG / PNG / WebP / TIFF and additional signature detection.
- Full XMP property expansion.
- Camera/device/software/timestamp metadata surfaced as searchable tags.
- GPS coordinates, altitude, direction and time where actually embedded.
- Privacy exposure score based on embedded metadata.
- SHA-256 and MD5 file fingerprints.
- Parser errors shown rather than silently discarded.
- GitHub Actions and Termux-friendly build setup.

### Privacy model
The Android manifest intentionally contains **no INTERNET permission**, **no location permission**, and **no READ_MEDIA_IMAGES / storage permission**. The user selects a document through Android's system document picker and grants read access only to that URI.

### Important forensic limitation
Metadata is evidence *about the file*, not proof of authenticity by itself. Missing metadata cannot be magically reconstructed when a platform/editor has removed it, and software/editing tags should be treated as indicators, not automatic proof that an image is fake.

Version: `0.3.2-M3-CICompileFix`
