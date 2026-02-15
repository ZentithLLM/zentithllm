package `in`.nishantapps.nexusllm.utils

import java.net.URI
import java.util.Locale

/**
 * Security utilities to protect against various vulnerabilities.
 * Sentinel: Added URL validation to prevent SSRF and arbitrary downloads.
 */
object SecurityUtils {
    // List of allowed domains for Hugging Face downloads
    private val ALLOWED_DOMAINS = setOf(
        "huggingface.co",
        "www.huggingface.co",
        "cdn-lfs.huggingface.co",
        "cdn-lfs.hf.co",
        "hf.co"
    )

    /**
     * Validates if the given URL belongs to Hugging Face domain.
     * Prevents SSRF and arbitrary file download by ensuring downloads only come from trusted domains.
     *
     * @param url The full URL to validate
     * @return true if the URL is a valid Hugging Face URL, false otherwise
     */
    fun isValidHuggingFaceUrl(url: String?): Boolean {
        if (url.isNullOrEmpty()) {
            return false
        }

        try {
            // Check protocol
            if (!url.startsWith("https://") && !url.startsWith("http://")) {
                return false
            }

            val uri = URI(url)
            val scheme = uri.scheme
            if (scheme == null || (scheme != "https" && scheme != "http")) {
                return false
            }

            val host = uri.host ?: return false
            val lowercaseHost = host.lowercase(Locale.US)

            // Allow main domain and subdomains
            if (ALLOWED_DOMAINS.contains(lowercaseHost)) {
                return true
            }

            // Allow any subdomain of huggingface.co or hf.co
            // e.g., anything.huggingface.co
            if (lowercaseHost.endsWith(".huggingface.co") || lowercaseHost.endsWith(".hf.co")) {
                return true
            }

            return false
        } catch (e: Exception) {
            // Malformed URL or other parsing error
            return false
        }
    }
}
