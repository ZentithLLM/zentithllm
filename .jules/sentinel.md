## 2025-02-18 - Path Traversal in File Import
**Vulnerability:** `DownloadedModelsActivity` used `OpenableColumns.DISPLAY_NAME` directly from a ContentProvider to create files, allowing potential path traversal attacks via malicious filenames (e.g., `../../secret.db`).
**Learning:** `ContentResolver` display names are untrusted input. Android's `File` API treats `..` literally in path construction, leading to traversal if not validated.
**Prevention:** Always sanitize filenames using an allowlist of characters and enforce canonical path validation (`destFile.getCanonicalPath().startsWith(parentDir.getCanonicalPath())`) before writing files.
