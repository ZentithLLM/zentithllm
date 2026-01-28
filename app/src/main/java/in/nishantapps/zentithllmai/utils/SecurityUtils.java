package in.nishantapps.zentithllmai.utils;

import java.io.File;
import java.io.IOException;

public class SecurityUtils {

    /**
     * Sanitizes a filename by removing path separators and other unsafe characters.
     * Prevents path traversal attacks where a filename might contain "../".
     *
     * @param filename The original filename.
     * @return A sanitized filename safe to use within a directory.
     */
    public static String sanitizeFilename(String filename) {
        if (filename == null) return "unknown_file";

        // Replace path separators with underscores
        String sanitized = filename.replaceAll("[/\\\\]", "_");

        // Replace ".." with "__" to be extra safe against weird interpretations,
        // though removing separators is usually enough.
        sanitized = sanitized.replace("..", "__");

        // Ensure it's not empty after sanitization
        if (sanitized.trim().isEmpty()) {
            return "unknown_file";
        }
        return sanitized;
    }

    /**
     * Validates that a destination file lies within the intended directory.
     * Prevents path traversal attacks.
     *
     * @param directory The intended parent directory.
     * @param file The file to check.
     * @throws SecurityException If the file is outside the directory.
     * @throws IOException If canonical path resolution fails.
     */
    public static void validateFileDestination(File directory, File file) throws IOException {
        String canonicalDir = directory.getCanonicalPath();
        String canonicalFile = file.getCanonicalPath();

        // Ensure directory path ends with separator for correct prefix check
        if (!canonicalDir.endsWith(File.separator)) {
            canonicalDir += File.separator;
        }

        if (!canonicalFile.startsWith(canonicalDir)) {
            throw new SecurityException("Path traversal attempt detected: " + file.getName());
        }
    }
}
