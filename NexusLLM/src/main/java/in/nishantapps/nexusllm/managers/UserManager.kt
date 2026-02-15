package `in`.nishantapps.nexusllm.managers

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import `in`.nishantapps.nexusllm.utils.SecureStorage
import java.io.File
import java.io.InputStream

class UserManager(private val context: Context) {
    // Use encrypted prefs
    private val prefs = SecureStorage.getEncryptedSharedPreferences(context, "encrypted_user_prefs")

    init {
        // Migration logic for prefs from old plain file
        val oldPrefs = context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
        // Check if old prefs has data
        if (oldPrefs.contains("user_name") || oldPrefs.contains("user_avatar_uri")) {
            val editor = prefs.edit()
            if (oldPrefs.contains("user_name")) {
                editor.putString("user_name", oldPrefs.getString("user_name", "User"))
            }
            if (oldPrefs.contains("user_avatar_uri")) {
                editor.putString("user_avatar_uri", oldPrefs.getString("user_avatar_uri", null))
            }
            editor.apply()
            // Clear old prefs to avoid confusion and complete migration
            oldPrefs.edit().clear().apply()
        }
    }

    var userName: String
        get() = prefs.getString("user_name", "User") ?: "User"
        set(value) = prefs.edit().putString("user_name", value).apply()

    var userAvatarUri: String?
        get() = prefs.getString("user_avatar_uri", null)
        set(value) = prefs.edit().putString("user_avatar_uri", value).apply()

    fun saveAvatarToInternalStorage(uri: Uri): String? {
        return try {
            val contentResolver = context.contentResolver
            val inputStream: InputStream? = contentResolver.openInputStream(uri)
            val file = File(context.filesDir, "user_avatar.jpg")

            // Write encrypted
            val encryptedFile = SecureStorage.getEncryptedFile(context, file)
            val outputStream = encryptedFile.openFileOutput()

            inputStream?.use { input ->
                outputStream.use { output ->
                    input.copyTo(output)
                }
            }
            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun getAvatarBitmap(): Bitmap? {
        val uri = userAvatarUri ?: return null
        val file = File(uri)
        if (!file.exists()) return null

        return try {
             // Try encrypted read
             val encryptedFile = SecureStorage.getEncryptedFile(context, file)
             val inputStream = encryptedFile.openFileInput()
             BitmapFactory.decodeStream(inputStream)
        } catch (e: Exception) {
             // Fallback to plain text read (migration scenario)
             try {
                 val bitmap = BitmapFactory.decodeFile(uri)
                 // Optional: Migrate to encrypted immediately if read was successful?
                 // For now, we just return the bitmap.
                 bitmap
             } catch (e2: Exception) {
                 null
             }
        }
    }
}
