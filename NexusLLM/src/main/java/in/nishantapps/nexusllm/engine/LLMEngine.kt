package `in`.nishantapps.nexusllm.engine

import `in`.nishantapps.nexusllm.models.ModelSpec

interface LLMEngine {
    fun load(model: ModelSpec?)
    fun generate(prompt: String?, callback: LLMCallback?)
    fun stop()
    fun release()
}
