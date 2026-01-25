package in.nishantapps.zentithllmai.utils;

import java.io.File;
import java.io.IOException;

public class SecurityUtils {

    /**
     * Sanitizes a filename to ensure it is safe to use.
     * Extracts the file name and replaces potentially unsafe characters.
     *
     * @param filename The input filename or path.
     * @return A sanitized filename containing only safe characters.
     */
    public static String getSafeFilename(String filename) {
        if (filename == null || filename.trim().isEmpty()) {
            return "unknown_file";
        }
        // Extract just the filename component
        String name = new File(filename).getName();

        // Replace any character that is not alphanumeric, dot, underscore, or hyphen with an underscore
        return name.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    /**
     * Validates that the destination file is strictly within the intended directory.
     * Prevents path traversal attacks by resolving canonical paths.
     *
     * @param directory The directory where the file should be located.
     * @param filename  The filename (which might contain relative paths).
     * @return A valid File object pointing to the safe destination.
     * @throws SecurityException If a path traversal attempt is detected.
     * @throws IOException If canonical path resolution fails.
     */
    public static File validateFileDestination(File directory, String filename) throws IOException {
        File destFile = new File(directory, filename);
        String canonicalDest = destFile.getCanonicalPath();
        String canonicalDir = directory.getCanonicalPath();

        // Ensure directory path ends with separator to prevent partial prefix matches
        // e.g., /tmp/dir vs /tmp/dir_suffix
        if (!canonicalDir.endsWith(File.separator)) {
            canonicalDir += File.separator;
        }

        if (!canonicalDest.startsWith(canonicalDir)) {
            throw new SecurityException("Path traversal attempt detected: " + filename);
        }
        return destFile;
    }
}
