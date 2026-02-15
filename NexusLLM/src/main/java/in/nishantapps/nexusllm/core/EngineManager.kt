package `in`.nishantapps.nexusllm.core

import `in`.nishantapps.nexusllm.engine.FakeEngine
import `in`.nishantapps.nexusllm.engine.LLMCallback
import `in`.nishantapps.nexusllm.engine.LLMEngine
import `in`.nishantapps.nexusllm.models.ChatMessage
import `in`.nishantapps.nexusllm.models.ModelSpec

class EngineManager {
    private var engine: LLMEngine? = null
    private val history = ChatHistory()


    fun start(model: ModelSpec?) {
        release()
        engine = FakeEngine()
        engine?.load(model)
    }

    fun generate(userInput: String?, callback: LLMCallback) {
        val currentEngine = engine ?: return

        history.add(ChatMessage.Role.USER, userInput)

        val prompt = PromptNormalizer.buildPrompt(history.getMessages().filterNotNull().toMutableList())

        currentEngine.generate(prompt, object : LLMCallback {
            var assistantReply: StringBuilder = StringBuilder()

            override fun onToken(token: String?) {
                assistantReply.append(token)
                callback.onToken(token)
            }

            override fun onComplete() {
                history.add(ChatMessage.Role.ASSISTANT, assistantReply.toString())
                callback.onComplete()
            }

            override fun onError(t: Throwable?) {
                callback.onError(t)
            }
        })
    }


    fun stop() {
        engine?.stop()
    }

    fun release() {
        engine?.release()
        engine = null
    }
}
