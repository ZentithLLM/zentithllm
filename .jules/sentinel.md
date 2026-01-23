## 2026-01-23 - Path Traversal in File Import
**Vulnerability:** The `startImport` method in `DownloadedModelsActivity` used `OpenableColumns.DISPLAY_NAME` to determine the destination filename without validating that the resulting path remained within the intended directory. This exposed the app to Path Traversal attacks where an attacker could overwrite critical files.
**Learning:** Assumptions about existing security measures (memory) can be incorrect. It is critical to manually verify security controls in the actual code. The `HuggingFaceDownloader` had the correct pattern, but `DownloadedModelsActivity` missed it.
**Prevention:** Always use `getCanonicalPath()` to verify that a file remains within its intended parent directory before writing to it.
