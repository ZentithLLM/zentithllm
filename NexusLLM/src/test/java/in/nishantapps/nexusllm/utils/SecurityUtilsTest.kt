package `in`.nishantapps.nexusllm.utils

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityUtilsTest {

    @Test
    fun testValidHuggingFaceUrls() {
        assertTrue(SecurityUtils.isValidHuggingFaceUrl("https://huggingface.co/TheBloke/Llama-2-7B-Chat-GGUF/resolve/main/llama-2-7b-chat.Q4_K_M.gguf"))
        assertTrue(SecurityUtils.isValidHuggingFaceUrl("http://huggingface.co/some/repo"))
        assertTrue(SecurityUtils.isValidHuggingFaceUrl("https://www.huggingface.co/user/repo"))
        assertTrue(SecurityUtils.isValidHuggingFaceUrl("https://cdn-lfs.huggingface.co/file.gguf"))
        assertTrue(SecurityUtils.isValidHuggingFaceUrl("https://hf.co/user/repo"))
        assertTrue(SecurityUtils.isValidHuggingFaceUrl("https://subdomain.huggingface.co/something"))
    }

    @Test
    fun testInvalidUrls() {
        // Different domains
        assertFalse(SecurityUtils.isValidHuggingFaceUrl("https://google.com"))
        assertFalse(SecurityUtils.isValidHuggingFaceUrl("https://evil.com/malware.exe"))
        assertFalse(SecurityUtils.isValidHuggingFaceUrl("http://example.com"))

        // Subdomain tricks
        assertFalse(SecurityUtils.isValidHuggingFaceUrl("https://huggingface.co.evil.com/file"))
        assertFalse(SecurityUtils.isValidHuggingFaceUrl("https://evil-huggingface.co/file"))

        // IP addresses
        assertFalse(SecurityUtils.isValidHuggingFaceUrl("http://192.168.1.1/file"))
        assertFalse(SecurityUtils.isValidHuggingFaceUrl("https://10.0.0.1/file"))

        // Schemes
        assertFalse(SecurityUtils.isValidHuggingFaceUrl("ftp://huggingface.co/file"))
        assertFalse(SecurityUtils.isValidHuggingFaceUrl("file:///etc/passwd"))
        assertFalse(SecurityUtils.isValidHuggingFaceUrl("content://provider/path"))

        // Null/Empty
        assertFalse(SecurityUtils.isValidHuggingFaceUrl(null))
        assertFalse(SecurityUtils.isValidHuggingFaceUrl(""))
        assertFalse(SecurityUtils.isValidHuggingFaceUrl("   "))
    }

    @Test
    fun testMalformedUrls() {
        assertFalse(SecurityUtils.isValidHuggingFaceUrl("not a url"))
        assertFalse(SecurityUtils.isValidHuggingFaceUrl("https://"))
    }
}
