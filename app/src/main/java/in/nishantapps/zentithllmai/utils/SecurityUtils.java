package in.nishantapps.zentithllmai.utils;

import java.io.File;
import java.io.IOException;

/**
 * Utility class for security-related operations.
 */
public class SecurityUtils {

    /**
     * Sanitizes a display name to ensure it's safe to use as a filename.
     * Removes directory separators and potentially dangerous characters.
     *
     * @param displayName The display name from ContentProvider or other source.
     * @return A safe filename.
     */
    public static String getSafeFilename(String displayName) {
        if (displayName == null || displayName.trim().isEmpty()) {
            return "unknown_file";
        }

        String name = displayName;

        // Manually strip path for both slash types to handle cross-platform inputs
        int lastSlash = name.lastIndexOf('/');
        if (lastSlash >= 0) {
            name = name.substring(lastSlash + 1);
        }
        int lastBackSlash = name.lastIndexOf('\\');
        if (lastBackSlash >= 0) {
            name = name.substring(lastBackSlash + 1);
        }

        // Remove null bytes
        name = name.replace("\0", "");

        // Allow only alphanumeric, dot, underscore, hyphen, space
        name = name.replaceAll("[^a-zA-Z0-9._\\- ]", "_");

        // Ensure not empty after sanitization
        if (name.trim().isEmpty()) {
            return "sanitized_file";
        }

        // Prevent "." and ".." as filenames
        if (name.equals(".") || name.equals("..")) {
            return "sanitized_file";
        }

        return name;
    }

    /**
     * Validates that the destination file lies within the intended directory.
     *
     * @param destinationDir The intended parent directory.
     * @param filename       The filename to append to the directory.
     * @return The validated File object.
     * @throws SecurityException If a path traversal attempt is detected.
     * @throws IOException       If canonical path cannot be resolved.
     */
    public static File validateFileDestination(File destinationDir, String filename) throws IOException {
        File destFile = new File(destinationDir, filename);
        String destCanonicalPath = destFile.getCanonicalPath();
        String dirCanonicalPath = destinationDir.getCanonicalPath();

        if (!destCanonicalPath.startsWith(dirCanonicalPath)) {
            throw new SecurityException("Path traversal attempt detected! Destination: " + destCanonicalPath + " is not within " + dirCanonicalPath);
        }

        return destFile;
    }
}
