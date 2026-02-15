package `in`.nishantapps.nexusllm.models

import com.google.gson.annotations.SerializedName

class ModelSpec {
    // Identity
    var modelId: String? = null // deepseek-ai/deepseek-r1
    @SerializedName("displayName")
    var modelName: String? = null // DeepSeek R1 (1.5B)
    var source: String? = null // huggingface

    // File info
    var fileName: String? = null
    var fileSizeBytes: Long = 0
    var sha256: String? = null
    var localPath: String? = null
    var format: String? = null
    var quantization: String? = null
    var minRamMb: Int = 0
    var recommendedThreads: Int = 0
    var license: String? = null
    var description: String? = null

    override fun toString(): String {
        return modelName ?: ""
    }
}
