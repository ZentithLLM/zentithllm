package in.nishantapps.zentithllmai.utils;

import org.junit.Test;
import java.io.File;
import java.io.IOException;
import static org.junit.Assert.*;

public class SecurityUtilsTest {

    @Test
    public void testSanitizeFilename_Normal() {
        assertEquals("normal.txt", SecurityUtils.sanitizeFilename("normal.txt"));
        assertEquals("my-file.gguf", SecurityUtils.sanitizeFilename("my-file.gguf"));
        assertEquals("file_name.txt", SecurityUtils.sanitizeFilename("file_name.txt"));
    }

    @Test
    public void testSanitizeFilename_SpecialChars() {
        assertEquals("file_with_spaces.txt", SecurityUtils.sanitizeFilename("file with spaces.txt"));
        assertEquals("bad_chars__.txt", SecurityUtils.sanitizeFilename("bad$chars!@.txt"));
    }

    @Test
    public void testSanitizeFilename_PathTraversal() {
        // ".." is caught by the specific check
        assertEquals("unsafe_filename", SecurityUtils.sanitizeFilename(".."));
        assertEquals("unsafe_filename", SecurityUtils.sanitizeFilename("."));

        // "parent/child.txt" -> "child.txt" via File(name).getName()
        // Note: usage of separator depends on OS but forward slash works in Java generic paths usually
        assertEquals("child.txt", SecurityUtils.sanitizeFilename("parent/child.txt"));

        // "../passwd" -> "passwd" via File(name).getName()
        assertEquals("passwd", SecurityUtils.sanitizeFilename("../passwd"));
    }

    @Test
    public void testSanitizeFilename_Empty() {
        assertEquals("unknown_file", SecurityUtils.sanitizeFilename(""));
        assertEquals("unknown_file", SecurityUtils.sanitizeFilename(null));
        assertEquals("unknown_file", SecurityUtils.sanitizeFilename("   "));
    }

    @Test
    public void testValidateFileDestination_Valid() throws IOException {
        File tempDir = new File(System.getProperty("java.io.tmpdir"));
        File validFile = SecurityUtils.validateFileDestination(tempDir, "safe.txt");
        assertEquals(new File(tempDir, "safe.txt").getCanonicalPath(), validFile.getCanonicalPath());
    }

    @Test(expected = SecurityException.class)
    public void testValidateFileDestination_Traversal() throws IOException {
        File tempDir = new File(System.getProperty("java.io.tmpdir"));
        // This attempts to go up one level
        SecurityUtils.validateFileDestination(tempDir, "../unsafe.txt");
    }

    @Test(expected = SecurityException.class)
    public void testValidateFileDestination_TraversalDeep() throws IOException {
        File tempDir = new File(System.getProperty("java.io.tmpdir"));
        SecurityUtils.validateFileDestination(tempDir, "../../unsafe.txt");
    }
}
