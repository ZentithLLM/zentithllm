package in.nishantapps.zentithllmai.utils;

import org.junit.Test;
import java.io.File;
import java.io.IOException;
import static org.junit.Assert.*;

public class SecurityUtilsTest {

    @Test
    public void testGetSafeFilename_removesPath() {
        assertEquals("test.txt", SecurityUtils.getSafeFilename("/path/to/test.txt"));
        // Note: Windows path handling depends on the OS separator, but name extraction usually works
        // We test basic alphanumeric preservation
        assertEquals("simple.txt", SecurityUtils.getSafeFilename("simple.txt"));
    }

    @Test
    public void testGetSafeFilename_sanitizesChars() {
        // Replaces colon, slashes with underscore (or just removes path component and sanitizes remainder)
        // If "test:file.txt" is passed, File.getName() on Linux might keep it as is, then sanitization replaces :
        assertEquals("test_file.txt", SecurityUtils.getSafeFilename("test:file.txt"));
    }

    @Test
    public void testGetSafeFilename_handlesNullOrEmpty() {
        assertEquals("unknown_file", SecurityUtils.getSafeFilename(null));
        assertEquals("unknown_file", SecurityUtils.getSafeFilename(""));
        assertEquals("unknown_file", SecurityUtils.getSafeFilename("   "));
    }

    @Test
    public void testValidateFileDestination_valid() throws IOException {
        File dir = new File(System.getProperty("java.io.tmpdir"));
        // Create a subdirectory to test within
        File subDir = new File(dir, "security_test");
        subDir.mkdirs();

        try {
            File validFile = SecurityUtils.validateFileDestination(subDir, "safe.txt");
            assertEquals(new File(subDir, "safe.txt").getCanonicalPath(), validFile.getCanonicalPath());
        } finally {
            subDir.delete();
        }
    }

    @Test(expected = SecurityException.class)
    public void testValidateFileDestination_traversal() throws IOException {
        File dir = new File(System.getProperty("java.io.tmpdir"));
        // This attempts to go up one directory
        SecurityUtils.validateFileDestination(dir, "../outside.txt");
    }

    @Test(expected = SecurityException.class)
    public void testValidateFileDestination_traversalDeep() throws IOException {
        File dir = new File(System.getProperty("java.io.tmpdir"));
        SecurityUtils.validateFileDestination(dir, "../../etc/passwd");
    }
}
