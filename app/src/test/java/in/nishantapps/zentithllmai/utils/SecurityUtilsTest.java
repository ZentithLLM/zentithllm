package in.nishantapps.zentithllmai.utils;

import org.junit.Test;
import org.junit.Rule;
import org.junit.rules.TemporaryFolder;
import java.io.File;
import java.io.IOException;

import static org.junit.Assert.*;

public class SecurityUtilsTest {

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void sanitizeFilename_removesPathSeparators() {
        assertEquals("some_file.txt", SecurityUtils.sanitizeFilename("some/file.txt"));
        assertEquals("some_file.txt", SecurityUtils.sanitizeFilename("some\\file.txt"));
    }

    @Test
    public void sanitizeFilename_removesParentReferences() {
        // ".." becomes "__" and "/" becomes "_"
        // "../evil.sh" -> ".._evil.sh" -> "___evil.sh"
        assertEquals("___evil.sh", SecurityUtils.sanitizeFilename("../evil.sh"));
        // "../../var/log/syslog" -> ".._.._var_log_syslog" -> "______var_log_syslog"
        assertEquals("______var_log_syslog", SecurityUtils.sanitizeFilename("../../var/log/syslog"));
    }

    @Test
    public void sanitizeFilename_handlesNullAndEmpty() {
        assertEquals("unknown_file", SecurityUtils.sanitizeFilename(null));
        assertEquals("unknown_file", SecurityUtils.sanitizeFilename(""));
        assertEquals("unknown_file", SecurityUtils.sanitizeFilename("   "));
    }

    @Test
    public void validateFileDestination_allowsValidPath() throws IOException {
        File root = folder.getRoot();
        File validFile = new File(root, "valid.txt");
        SecurityUtils.validateFileDestination(root, validFile);
        // No exception
    }

    @Test(expected = SecurityException.class)
    public void validateFileDestination_throwsOnPathTraversal() throws IOException {
        File root = folder.getRoot();
        // Create a file that resolves to outside the root
        // We use ".." to try to go up
        File evilFile = new File(root, "../evil.txt");

        SecurityUtils.validateFileDestination(root, evilFile);
    }
}
