package `in`.nishantapps.nexusllm.models

class GGUFModelFile {
    var name: String? = null
    var size_bytes: Long = 0
    var size_mb: Double = 0.0

    constructor()

    constructor(name: String?, size_bytes: Long, size_mb: Double) {
        this.name = name
        this.size_bytes = size_bytes
        this.size_mb = size_mb
    }
}
