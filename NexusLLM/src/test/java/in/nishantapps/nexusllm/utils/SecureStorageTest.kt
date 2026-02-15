package `in`.nishantapps.nexusllm.utils

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets

@RunWith(RobolectricTestRunner::class)
class SecureStorageTest {

    @Test
    fun testEncryptionDecryption() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File(context.filesDir, "test_secret.txt")
        if (file.exists()) {
            file.delete()
        }

        val content = "Hello, Secret World!"

        // Encrypt
        try {
            val encryptedFile = SecureStorage.getEncryptedFile(context, file)
            val outputStream = encryptedFile.openFileOutput()
            OutputStreamWriter(outputStream, StandardCharsets.UTF_8).use { writer ->
                writer.write(content)
            }

            // Verify file exists
            assertTrue(file.exists())

            // Decrypt
            val encryptedFileRead = SecureStorage.getEncryptedFile(context, file)
            val inputStream = encryptedFileRead.openFileInput()
            val readContent = BufferedReader(InputStreamReader(inputStream, StandardCharsets.UTF_8)).use { reader ->
                reader.readText()
            }

            assertEquals(content, readContent)
        } catch (e: Exception) {
            // Robolectric sometimes has issues with KeyStore, print stack trace but maybe ignore if known issue
            e.printStackTrace()
            // If it fails due to Keystore not supported in this env, we might need to skip
            // But let's see if it passes.
            throw e
        }
    }

    @Test
    fun testSharedPreferences() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        try {
            val prefs = SecureStorage.getEncryptedSharedPreferences(context, "secret_prefs")

            prefs.edit().putString("key", "secret_value").commit()

            val readValue = prefs.getString("key", null)
            assertEquals("secret_value", readValue)
        } catch (e: Exception) {
            e.printStackTrace()
            throw e
        }
    }
}
