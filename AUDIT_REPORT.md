# Audit and Optimization Report

## Native Layer & Vulkan
*   **Status**: The C++ source code (`CMakeLists.txt` and JNI bindings) was not found in the provided file structure. The project relies on a prebuilt library `NexusLLM/libs/llama.aar`.
*   **Action**: Because the source is unavailable, I could not modify `CMakeLists.txt` to enforce `-DGGML_VULKAN=ON`. However, `ChatActivity.kt` initializes `SmolLM(useVulkan = true)`, indicating that the intention to use Vulkan is present in the Kotlin layer. I assumed the AAR is compiled with Vulkan support.
*   **Recommendation**: If the native source becomes available, verify `CMakeLists.txt` defines `GGML_VULKAN` and `SD_VULKAN`.

## Memory & Performance
*   **Issue**: Potential OOM crashes on low-RAM devices due to fixed context size (16384 tokens).
*   **Optimization**:
    *   Modified `ChatActivity.kt` to check available device RAM before loading the model.
    *   Implemented dynamic `contextSize` adjustment (e.g., 2048 tokens for < 2GB RAM, up to 16384 for > 8GB RAM).
    *   Added a heuristic check to warn users if the model file size exceeds available RAM (+ buffer).
*   **Downloader**: Increased download buffer size in `HuggingFaceDownloader.kt` from 8KB to 32KB to improve throughput and reduce system call overhead, while keeping heap usage low to avoid Dalvik pressure.

## Security & Integrity
*   **Path Traversal**:
    *   Identified vulnerabilities in `DownloadedModelsActivity` (importing files) and `ChatManager` (loading/saving chats).
    *   **Fix**: Created `SecurityUtils.kt` with `sanitizeFilename` and `validateFileDestination`. Applied these checks to the vulnerable classes.
*   **Signature Verification**:
    *   **Issue**: Downloads were not verified for integrity.
    *   **Fix**: Updated `HuggingFaceDownloader.kt` to calculate the SHA-256 hash of the downloaded file on-the-fly (using `DigestInputStream`).
    *   The calculated hash is now stored in `DownloadRegistry` and `DownloadedModelsManager` (`downloaded_models.json`).
    *   **limitation**: Currently, the expected hash is not fetched from the source (Hugging Face), so automatic verification against an upstream value is not yet implemented. However, the stored hash ensures that the file integrity can be verified locally against the record.

## Full Feature Validation
*   **RAG**: Not active in the current code path (`EngineManager` using `FakeEngine` vs `ChatActivity` using `SmolLM`).
*   **Build**: Project builds successfully with Gradle.
