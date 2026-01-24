package in.nishantapps.zentithllmai.utils;

import org.junit.Test;

import java.io.File;
import java.io.IOException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class SecurityUtilsTest {

    @Test
    public void testGetSafeFilename_removesPath() {
        assertEquals("secret.db", SecurityUtils.getSafeFilename("../../secret.db"));
        assertEquals("secret.db", SecurityUtils.getSafeFilename("/data/secret.db"));
        assertEquals("secret.db", SecurityUtils.getSafeFilename("C:\\Windows\\secret.db"));
    }

    @Test
    public void testGetSafeFilename_sanitizesCharacters() {
        // Only alphanumeric, dot, underscore, hyphen, space are allowed.
        // Everything else becomes _
        assertEquals("file_name.txt", SecurityUtils.getSafeFilename("file$name.txt"));
        assertEquals("file_name.txt", SecurityUtils.getSafeFilename("file;name.txt"));
        assertEquals("file_name.txt", SecurityUtils.getSafeFilename("file&name.txt"));
    }

    @Test
    public void testGetSafeFilename_handlesNullOrEmpty() {
        assertEquals("unknown_file", SecurityUtils.getSafeFilename(null));
        assertEquals("unknown_file", SecurityUtils.getSafeFilename(""));
        assertEquals("unknown_file", SecurityUtils.getSafeFilename("   "));
    }

    @Test
    public void testGetSafeFilename_handlesReservedNames() {
        assertEquals("sanitized_file", SecurityUtils.getSafeFilename("."));
        assertEquals("sanitized_file", SecurityUtils.getSafeFilename(".."));
    }

    @Test
    public void testValidateFileDestination_validPath() throws IOException {
        File tempDir = new File(System.getProperty("java.io.tmpdir"));
        File validFile = SecurityUtils.validateFileDestination(tempDir, "test.txt");
        assertEquals(new File(tempDir, "test.txt").getCanonicalPath(), validFile.getCanonicalPath());
    }

    @Test
    public void testValidateFileDestination_traversalAttempt() {
        File tempDir = new File(System.getProperty("java.io.tmpdir"));

        // This relies on the fact that ".." actually goes up in the filesystem.
        // We expect SecurityException.
        assertThrows(SecurityException.class, () -> {
            SecurityUtils.validateFileDestination(tempDir, "../passwd");
        });
    }
}
