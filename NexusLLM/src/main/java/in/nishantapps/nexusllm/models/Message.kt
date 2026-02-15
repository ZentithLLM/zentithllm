package `in`.nishantapps.nexusllm.models

class Message(var text: String?, var isUser: Boolean) {
    var responseTime: Long = 0
    var firstTokenTime: Double = 0.0
    var prefillSpeed: Double = 0.0
    var decodeSpeed: Double = 0.0
    var latency: Double = 0.0
    var isDone: Boolean = false
    var thinkingDuration: Long = 0
    var thinkingContent: String? = null
}
