## 2026-01-30 - Path Traversal in Model Import
**Vulnerability:** Path Traversal in `DownloadedModelsActivity` via `ContentResolver` display name.
**Learning:** Security checks were inconsistent. `HuggingFaceDownloader` had protection, but `DownloadedModelsActivity` (handling local imports) did not, despite performing similar file operations.
**Prevention:** Centralize security logic (e.g., `SecurityUtils`) and apply it to ALL entry points handling file paths, especially from external sources like Intents/ContentProviders.
