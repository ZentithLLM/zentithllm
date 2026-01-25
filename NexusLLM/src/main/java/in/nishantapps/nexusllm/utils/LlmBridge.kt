package `in`.nishantapps.nexusllm.utils

import android.content.Context
import io.aatricks.llmedge.LLMEdgeManager
import kotlinx.coroutines.*
import android.util.Log

class LLMBridge {
    companion object {
        private val bridgeScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

        @JvmStatic
        fun generate(
            context: Context,
            params: LLMEdgeManager.TextGenerationParams,
            onProgress: (String) -> Unit
        ): String {
            // Using runBlocking is safer here if we ensure the library versions are synced
            return runBlocking(Dispatchers.IO) {
                try {
                    LLMEdgeManager.generateText(context, params) { word ->
                        onProgress(word)
                    }
                } catch (e: Exception) {
                    Log.e("LLMBridge", "Error: ${e.message}")
                    "Error: ${e.message}"
                }
            }
        }
    }
}