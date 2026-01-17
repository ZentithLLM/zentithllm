## 2024-05-23 - Path Traversal in Model Download
**Vulnerability:** User-controlled filename input in `HuggingFaceDownloader` allowed writing files outside the intended directory via `../` sequences.
**Learning:** File paths constructed from user input (even if just a filename) must be validated against the intended directory canonical path.
**Prevention:** Always use `getCanonicalPath().startsWith()` to verify that the resulting file is within the intended directory before writing.
