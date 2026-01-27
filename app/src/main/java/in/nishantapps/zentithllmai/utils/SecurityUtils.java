package in.nishantapps.zentithllmai.utils;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.Locale;

public class SecurityUtils {

    /**
     * Validates that the redirected URL is secure (HTTP/HTTPS only).
     * @param url The redirect URL to check.
     * @throws SecurityException if the URL is insecure.
     */
    public static void validateRedirectUrl(String url) {
        if (url == null) return;
        try {
            URL u = new URL(url);
            String protocol = u.getProtocol().toLowerCase(Locale.ROOT);
            if (!"http".equals(protocol) && !"https".equals(protocol)) {
                throw new SecurityException("Insecure redirect protocol: " + protocol);
            }
        } catch (Exception e) {
             if (e instanceof SecurityException) throw (SecurityException)e;
             throw new SecurityException("Invalid redirect URL: " + e.getMessage());
        }
    }

    /**
     * Validates that a file path is within the intended directory to prevent path traversal.
     * @param targetFile The file to check.
     * @param parentDir The expected parent directory.
     * @throws SecurityException if the file is outside the parent directory.
     * @throws IOException if canonical path resolution fails.
     */
    public static void validateFileDestination(File targetFile, File parentDir) throws IOException {
        String canonicalPath = targetFile.getCanonicalPath();
        String canonicalParent = parentDir.getCanonicalPath();

        if (!canonicalParent.endsWith(File.separator)) {
            canonicalParent += File.separator;
        }

        if (!canonicalPath.startsWith(canonicalParent)) {
            throw new SecurityException("Path traversal attempt detected: " + targetFile.getName());
        }
    }
}
