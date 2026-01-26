package in.nishantapps.zentithllmai.utils;

import java.io.File;
import java.io.IOException;

/**
 * Utility class for security-related operations.
 */
public class SecurityUtils {

    /**
     * Sanitizes a filename to ensure it only contains safe characters.
     * Allowed characters: A-Z, a-z, 0-9, ., _, -
     * This strips directory separators and potentially dangerous characters.
     *
     * @param filename The raw filename.
     * @return A sanitized version of the filename, or "unknown_file" if input is null/empty.
     */
    public static String sanitizeFilename(String filename) {
        if (filename == null || filename.trim().isEmpty()) {
            return "unknown_file";
        }

        // Extract just the name component if a full path was provided
        File f = new File(filename);
        String name = f.getName();

        // Replace any character that is NOT alphanumeric, dot, underscore, or hyphen with an underscore
        String safeName = name.replaceAll("[^a-zA-Z0-9._-]", "_");

        // Ensure we don't end up with empty name or just dots (which could be "." or "..")
        if (safeName.isEmpty() || safeName.equals(".") || safeName.equals("..")) {
            return "unsafe_filename";
        }

        return safeName;
    }

    /**
     * Validates that the destination file lies within the intended directory.
     * Prevents path traversal attacks by resolving canonical paths.
     *
     * @param directory The intended parent directory.
     * @param filename  The filename to be placed in the directory.
     * @return The File object if valid.
     * @throws SecurityException if the path is invalid (traversal attempt).
     * @throws IOException if canonical path resolution fails.
     */
    public static File validateFileDestination(File directory, String filename) throws IOException {
        File finalFile = new File(directory, filename);
        String canonicalDir = directory.getCanonicalPath();
        String canonicalFile = finalFile.getCanonicalPath();

        // Ensure directory path ends with separator for correct prefix check
        if (!canonicalDir.endsWith(File.separator)) {
            canonicalDir += File.separator;
        }

        if (!canonicalFile.startsWith(canonicalDir)) {
            throw new SecurityException("Path traversal attempt detected: " + filename);
        }

        return finalFile;
    }
}
