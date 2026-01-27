package in.nishantapps.zentithllmai.utils;

import org.junit.Test;
import java.io.File;
import java.io.IOException;

public class SecurityUtilsTest {

    @Test
    public void testValidateRedirectUrl_ValidHttp() {
        SecurityUtils.validateRedirectUrl("http://example.com");
    }

    @Test
    public void testValidateRedirectUrl_ValidHttps() {
        SecurityUtils.validateRedirectUrl("https://example.com/path?query=1");
    }

    @Test(expected = SecurityException.class)
    public void testValidateRedirectUrl_InvalidFile() {
        SecurityUtils.validateRedirectUrl("file:///etc/passwd");
    }

    @Test(expected = SecurityException.class)
    public void testValidateRedirectUrl_InvalidFtp() {
        SecurityUtils.validateRedirectUrl("ftp://example.com");
    }

    @Test
    public void testValidateFileDestination_Valid() throws IOException {
        File parent = new File(System.getProperty("java.io.tmpdir"));
        File child = new File(parent, "safe_model.gguf");
        SecurityUtils.validateFileDestination(child, parent);
    }

    @Test(expected = SecurityException.class)
    public void testValidateFileDestination_Traversal() throws IOException {
        File parent = new File(System.getProperty("java.io.tmpdir"));
        File child = new File(parent, "../etc/passwd");
        SecurityUtils.validateFileDestination(child, parent);
    }
}
