package `in`.nishantapps.nexusllm.managers

import io.aatricks.llmedge.SmolLM
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object ModelManager {
    var smol = SmolLM(useVulkan = true)
        private set

    private var usingVulkan = true

    private val _currentModelPath = MutableStateFlow<String?>(null)
    val currentModelPath: StateFlow<String?> = _currentModelPath.asStateFlow()
    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()
    suspend fun load(path: String, params: SmolLM.InferenceParams, useVulkan: Boolean = true) {
        if (_isLoaded.value && _currentModelPath.value == path && usingVulkan == useVulkan) {
            return
        }
        unload()
        if (usingVulkan != useVulkan) {
            usingVulkan = useVulkan
            smol = SmolLM(useVulkan = useVulkan)
        }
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
             _currentModelPath.value = null
            _isLoaded.value = false
        }
    }
    fun isModelLoaded(path: String?): Boolean {
        return path != null && _isLoaded.value && _currentModelPath.value == path
    }
}
