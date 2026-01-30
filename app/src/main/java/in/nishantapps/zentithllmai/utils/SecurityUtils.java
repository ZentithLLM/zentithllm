package in.nishantapps.zentithllmai.utils;

import java.io.File;
import java.io.IOException;

public class SecurityUtils {

    /**
     * Sanitizes a filename to ensure it contains only the name component.
     * Removes any directory path components.
     *
     * @param displayName The raw filename potentially containing path characters.
     * @return The sanitized filename.
     */
    public static String sanitizeFilename(String displayName) {
        if (displayName == null || displayName.isEmpty()) {
            return "imported_model.gguf";
        }
        // Use File.getName() to extract just the filename
        File f = new File(displayName);
        String name = f.getName();

        // Additional check for backslash (Windows separator) which might not be handled by File on Linux
        int lastBackslash = name.lastIndexOf('\\');
        if (lastBackslash >= 0) {
            name = name.substring(lastBackslash + 1);
        }

        return name.isEmpty() ? "imported_model.gguf" : name;
    }

    /**
     * Validates that a target file lies within the intended directory.
     * Prevents Path Traversal attacks.
     *
     * @param directory The intended parent directory.
     * @param file      The target file.
     * @throws SecurityException If the file is outside the directory or path resolution fails.
     */
    public static void validateFileDestination(File directory, File file) {
        try {
            String canonicalDir = directory.getCanonicalPath();
            String canonicalFile = file.getCanonicalPath();

            // Ensure directory path ends with separator to prevent partial name matches
            // e.g., /tmp/dir vs /tmp/dir_suffix
            if (!canonicalDir.endsWith(File.separator)) {
                canonicalDir += File.separator;
            }

            if (!canonicalFile.startsWith(canonicalDir)) {
                throw new SecurityException("Path traversal attempt detected: File is outside the intended directory.");
            }
        } catch (IOException e) {
            throw new SecurityException("Failed to resolve canonical path", e);
        }
    }
}
