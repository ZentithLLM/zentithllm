package android.llama.cpp.utils

import android.llama.cpp.LLamaAndroid
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LLMW(private val llamaAndroid: LLamaAndroid = LLamaAndroid.instance()) {
    interface MessageHandler {
        fun h(msg: String)
    }

    interface LoadCallback {
        fun onSuccess()
        fun onError(error: Throwable)
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Asynchronously load a model and notify the caller on the main thread.
     */
    fun loadModel(path: String, callback: LoadCallback? = null) {
        scope.launch {
            try {
                llamaAndroid.load(path)
                withContext(Dispatchers.Main) {
                    callback?.onSuccess()
                }
            } catch (t: Throwable) {
                withContext(Dispatchers.Main) {
                    callback?.onError(t)
                }
            }
        }
    }

    /**
     * Backward-compatible simple load without callbacks.
     */
    fun load(path: String) {
        loadModel(path, null)
    }

    fun unload() {
        scope.launch {
            llamaAndroid.unload()
        }
    }

    fun send(msg: String, mh: MessageHandler){
        scope.launch {
            llamaAndroid.send(msg).collect{ mh.h(it) }
        }
    }
}