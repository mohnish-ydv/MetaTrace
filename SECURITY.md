# Security / privacy notes

- META//TRACE M3 has no `INTERNET`, location, camera, or broad media/storage permission.
- File access is user-driven through Android's Storage Access Framework.
- The selected original file is opened read-only by the scanner.
- M3 contains no metadata writer/sanitizer yet, so it cannot mutate the selected image.
- External map opening is explicit and only occurs when the user taps `OPEN MAP`; the chosen maps app/browser then controls its own networking.
- Treat metadata findings as file-level indicators. Do not use a single tag as conclusive authenticity evidence.
