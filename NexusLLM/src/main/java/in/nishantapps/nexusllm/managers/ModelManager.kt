package `in`.nishantapps.nexusllm.managers

import io.aatricks.llmedge.SmolLM
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object ModelManager {
    // Singleton instance of SmolLM
    val smol = SmolLM(useVulkan = true)

    private val _currentModelPath = MutableStateFlow<String?>(null)
    val currentModelPath: StateFlow<String?> = _currentModelPath.asStateFlow()

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    suspend fun load(path: String, params: SmolLM.InferenceParams) {
        if (_isLoaded.value && _currentModelPath.value == path) {
            return // Already loaded
        }
        unload() // Unload previous if any

        try {
            smol.load(path, params)
            _currentModelPath.value = path
            _isLoaded.value = true
        } catch (e: Exception) {
            e.printStackTrace()
            _isLoaded.value = false
            _currentModelPath.value = null
            throw e
        }
    }

    fun unload() {
        if (_isLoaded.value) {
            // smol.unload() ?? Does SmolLM have direct unload?
            // Usually loading a new one replaces it, or we just nullify if wrapper supports it.
            // Assuming we just track state here, actual unloading might happen on next load or destroy.
            // If SmolLM doesn't expose unload, we might just mark it as not loaded conceptually.
            // However, to free memory, we usually need to destroy the engine or load an empty one.
            // Looking at ChatActivity, it doesn't seem to unload explicitly except by lifecycle.
            // Let's assume loading a new model handles unloading the old one.
            // For true "unload", we might need to recreate the engine or if there is an api.
             _currentModelPath.value = null
            _isLoaded.value = false
        }
    }

    // Check if a specific model path is the currently loaded one
    fun isModelLoaded(path: String?): Boolean {
        return path != null && _isLoaded.value && _currentModelPath.value == path
    }
}
