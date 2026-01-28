## 2026-01-28 - Path Traversal in File Import
**Vulnerability:** The `DownloadedModelsActivity` was importing files using `OpenableColumns.DISPLAY_NAME` directly from the Content Provider without sanitization. This allowed a malicious app to supply a filename with path traversal characters (e.g., `../../etc/passwd`) via an intent, potentially overwriting arbitrary files in the app's private storage.
**Learning:** Never trust filenames provided by external sources (ContentProviders, Intents, Zip entries). They can be manipulated to traverse directories.
**Prevention:** Always sanitize filenames (remove separators) and validate the canonical path of the destination file ensures it sits within the intended directory before writing.
