package `in`.nishantapps.nexusllm.utils

import java.io.File
import java.io.IOException

object SecurityUtils {
    /**
     * Sanitizes a filename by removing path separators and ".."
     */
    fun sanitizeFilename(name: String): String {
        return name.replace(File.separator, "_")
            .replace("/", "_") // Ensure forward slash is handled even on Windows
            .replace("\\", "_") // Ensure backslash is handled
            .replace("..", "_")
    }

    /**
     * Validates that the file destination is inside the target directory.
     * Prevents path traversal attacks.
     */
    fun validateFileDestination(file: File, directory: File): Boolean {
        return try {
            val fileCanonical = file.canonicalPath
            val dirCanonical = directory.canonicalPath

            if (fileCanonical.startsWith(dirCanonical)) {
                // Double check to avoid /tmp/foo vs /tmp/foobar issue
                return fileCanonical == dirCanonical || fileCanonical.startsWith(dirCanonical + File.separator)
            }
            return false
        } catch (e: IOException) {
            false
        }
    }
}
