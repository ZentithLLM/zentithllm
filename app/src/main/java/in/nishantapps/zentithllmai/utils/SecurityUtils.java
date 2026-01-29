package in.nishantapps.zentithllmai.utils;

import java.io.File;
import java.io.IOException;

/**
 * Utility class for security-related operations.
 */
public class SecurityUtils {

    /**
     * Sanitizes a filename to remove path traversal characters and separators.
     * Replaces path separators and parent directory references with underscores.
     *
     * @param filename The original filename
     * @return Sanitized filename safe for use
     */
    public static String sanitizeFilename(String filename) {
        if (filename == null) return "unknown_file";
        // Remove null bytes
        filename = filename.replace("\0", "");
        // Replace path separators with underscore
        filename = filename.replaceAll("[/\\\\]", "_");
        // Replace ".." to prevent traversal
        filename = filename.replace("..", "_");
        // Trim whitespace
        return filename.trim();
    }

    /**
     * Validates that a file creation would result in a file strictly inside the target directory.
     *
     * @param directory The target directory
     * @param filename  The intended filename
     * @return The File object if valid
     * @throws SecurityException if path traversal is detected
     * @throws IOException       if canonical path resolution fails
     */
    public static File validateFileDestination(File directory, String filename) throws SecurityException, IOException {
        File destFile = new File(directory, filename);
        String canonicalDir = directory.getCanonicalPath();
        String canonicalDest = destFile.getCanonicalPath();

        // Ensure directory path ends with separator for correct prefix check
        if (!canonicalDir.endsWith(File.separator)) {
            canonicalDir += File.separator;
        }

        if (!canonicalDest.startsWith(canonicalDir)) {
            throw new SecurityException("Path traversal attempt detected: " + filename);
        }
        return destFile;
    }
}
