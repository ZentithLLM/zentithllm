package in.nishantapps.zentithllmai.utils;

import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;

public class SecurityUtilsTest {

    @Rule
    public TemporaryFolder tempFolder = new TemporaryFolder();

    @Test
    public void testSanitizeFilename_RemovesSeparators() {
        String unsafe = "some/file/path.txt";
        String safe = SecurityUtils.sanitizeFilename(unsafe);
        Assert.assertEquals("some_file_path.txt", safe);

        unsafe = "some\\windows\\path.txt";
        safe = SecurityUtils.sanitizeFilename(unsafe);
        Assert.assertEquals("some_windows_path.txt", safe);
    }

    @Test
    public void testSanitizeFilename_RemovesParentDir() {
        String unsafe = "../../etc/passwd";
        String safe = SecurityUtils.sanitizeFilename(unsafe);
        // 1. replace / \ with _ -> .._.._etc_passwd
        // 2. replace .. with _ -> ____etc_passwd
        Assert.assertEquals("____etc_passwd", safe);
    }

    @Test
    public void testSanitizeFilename_NormalFile() {
        String normal = "model.gguf";
        Assert.assertEquals("model.gguf", SecurityUtils.sanitizeFilename(normal));
    }

    @Test
    public void testValidateFileDestination_Valid() throws IOException {
        File root = tempFolder.getRoot();
        File valid = SecurityUtils.validateFileDestination(root, "valid.txt");
        Assert.assertEquals(new File(root, "valid.txt").getCanonicalPath(), valid.getCanonicalPath());
    }

    @Test(expected = SecurityException.class)
    public void testValidateFileDestination_Traversal() throws IOException {
        File root = tempFolder.getRoot();
        // This should throw because it tries to go out of root
        SecurityUtils.validateFileDestination(root, "../outside.txt");
    }

    @Test(expected = SecurityException.class)
    public void testValidateFileDestination_ComplexTraversal() throws IOException {
        File root = tempFolder.getRoot();
        // Assuming we are not at the system root, this likely traverses out
        SecurityUtils.validateFileDestination(root, "subdir/../../outside.txt");
    }
}
