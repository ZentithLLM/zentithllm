## 2024-05-22 - Path Traversal in File Import
**Vulnerability:** `DownloadedModelsActivity` trusted `OpenableColumns.DISPLAY_NAME` from a URI to create a file in app storage, allowing path traversal (e.g., `../../../file`).
**Learning:** `SecurityUtils` class was missing despite being referenced in project memory/docs. Always verify existence of utility classes before relying on them.
**Prevention:** Use `SecurityUtils.sanitizeFilename` and `SecurityUtils.validateFileDestination` for all file operations involving user/external input.
