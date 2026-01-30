package in.nishantapps.zentithllmai.utils;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;

import static org.junit.Assert.assertEquals;

public class SecurityUtilsTest {

    @Rule
    public TemporaryFolder tempFolder = new TemporaryFolder();

    @Test
    public void testSanitizeFilename() {
        assertEquals("test.gguf", SecurityUtils.sanitizeFilename("test.gguf"));
        assertEquals("test.gguf", SecurityUtils.sanitizeFilename("/path/to/test.gguf"));
        assertEquals("test.gguf", SecurityUtils.sanitizeFilename("../test.gguf"));
        // Note: On Linux, backslash is a valid char, but our custom logic handles it.
        assertEquals("test.gguf", SecurityUtils.sanitizeFilename("C:\\path\\to\\test.gguf"));
        assertEquals("imported_model.gguf", SecurityUtils.sanitizeFilename(null));
        assertEquals("imported_model.gguf", SecurityUtils.sanitizeFilename(""));
        assertEquals("file", SecurityUtils.sanitizeFilename("/var/lib/file"));
    }

    @Test
    public void testValidateFileDestination_Valid() throws IOException {
        File folder = tempFolder.newFolder("models");
        File file = new File(folder, "model.gguf");
        // Should not throw
        SecurityUtils.validateFileDestination(folder, file);
    }

    @Test(expected = SecurityException.class)
    public void testValidateFileDestination_Traversal() throws IOException {
        File folder = tempFolder.newFolder("models");
        File file = new File(folder, "../passwd");
        SecurityUtils.validateFileDestination(folder, file);
    }

    @Test(expected = SecurityException.class)
    public void testValidateFileDestination_TraversalDeep() throws IOException {
        File folder = tempFolder.newFolder("models");
        File file = new File(folder, "../../etc/shadow");
        SecurityUtils.validateFileDestination(folder, file);
    }
}
