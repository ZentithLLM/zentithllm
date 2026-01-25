package `in`.nishantapps.nexusllm.engine

import android.os.Handler
import android.os.Looper
import `in`.nishantapps.nexusllm.models.ModelSpec

class FakeEngine : LLMEngine {
    private val handler = Handler(Looper.getMainLooper())
    private var stopped = false

    override fun load(model: ModelSpec?) {
        // Nothing to load
    }

    override fun generate(prompt: String?, callback: LLMCallback?) {
        if (callback == null) return
        stopped = false

        val fakeResponse =
            "This is a fake response. " +
                    "It simulates token streaming. " +
                    "Your architecture is working."

        val tokens: Array<String?> =
            fakeResponse.split(" ".toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray()

        streamTokens(tokens, 0, callback)
    }

    private fun streamTokens(tokens: Array<String?>, index: Int, cb: LLMCallback) {
        if (stopped || index >= tokens.size) {
            cb.onComplete()
            return
        }

        cb.onToken(tokens[index] + " ")

        handler.postDelayed({ streamTokens(tokens, index + 1, cb) }, 120)
    }

    override fun stop() {
        stopped = true
    }

    override fun release() {
        stopped = true
    }
}
