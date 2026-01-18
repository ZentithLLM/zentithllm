## 2024-05-23 - Path Traversal in Model Download
**Vulnerability:** User-controlled filename input in `HuggingFaceDownloader` allowed writing files outside the intended directory via `../` sequences.
**Learning:** File paths constructed from user input (even if just a filename) must be validated against the intended directory canonical path.
**Prevention:** Always use `getCanonicalPath().startsWith()` to verify that the resulting file is within the intended directory before writing.

## 2024-05-24 - Exposed Debug Functionality in Production
**Vulnerability:** Debug features (logging activity with data scraping) were accessible in production builds via secret inputs ("debug:log" in chat, 7 taps on logo).
**Learning:** "Hidden" debug features based on obscure inputs are not secure. They act as backdoors.
**Prevention:** Always wrap debug-only logic with explicit `if (BuildConfig.DEBUG)` checks to ensure the compiler removes or disables them in release builds.
