# Sentinel's Journal

## 2024-05-22 - Path Traversal in Model Import
**Vulnerability:** Found a Path Traversal vulnerability in `DownloadedModelsActivity.java`. The `startImport` method used `OpenableColumns.DISPLAY_NAME` from a ContentProvider directly to create a file in the app's internal storage without validation. A malicious app could send an Intent with a crafted filename (e.g., `../secret.txt`) to overwrite sensitive files.
**Learning:** `OpenableColumns.DISPLAY_NAME` is untrusted input and must be sanitized. `File(parent, child)` does not prevent directory traversal; canonical path checks are essential.
**Prevention:** Always validate that the canonical path of the target file is within the intended directory using `getCanonicalPath().startsWith()`. Sanitize filenames to remove path separators.
