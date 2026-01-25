package `in`.nishantapps.nexusllm.engine

interface LLMCallback {
    fun onToken(token: String?)
    fun onComplete()
    fun onError(t: Throwable?)
}
