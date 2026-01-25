# Sentinel Journal

## 2025-05-21 - Path Traversal in Content Import
**Vulnerability:** `DownloadedModelsActivity` relied on `OpenableColumns.DISPLAY_NAME` from a `ContentResolver` query to determine the output filename for imported models, without sanitization. Malicious apps could send an intent with a display name containing `../` to overwrite files outside the intended directory.
**Learning:** Android's `ContentResolver` file names are user-controlled and must never be trusted blindly.
**Prevention:** Always sanitize filenames from `ContentResolver` (e.g., using `File.getName()` and allowlisting characters) and validate the final destination path using `getCanonicalPath()` before writing.
