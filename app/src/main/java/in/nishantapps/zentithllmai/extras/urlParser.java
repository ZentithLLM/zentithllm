package in.nishantapps.zentithllmai.extras;

public class urlParser {

    /**
     * Extracts the repo name (without org).
     * Example: "https://huggingface.co/litert-community/Llama-3.2-1B-Instruct/resolve/main/file.task"
     * returns "Llama-3.2-1B-Instruct"
     */
    public static String getRepoName(String url) {
        String[] parts = url.split("/");
        if (parts.length > 4) {
            return parts[4]; // repo name only
        }
        throw new IllegalArgumentException("Invalid Hugging Face URL: " + url);
    }

    /**
     * Extracts the revision (branch/commit).
     * Example: ".../resolve/main/file.task"
     * returns "main"
     */
    public static String getRevision(String url) {
        String[] parts = url.split("/");
        for (int i = 0; i < parts.length; i++) {
            if ("resolve".equals(parts[i]) && i + 1 < parts.length) {
                return parts[i + 1];
            }
        }
        throw new IllegalArgumentException("Revision not found in URL: " + url);
    }

    /**
     * Extracts the filename.
     * Example: ".../resolve/main/Llama-3.2-1B-Instruct_multi-prefill.task"
     * returns "Llama-3.2-1B-Instruct_multi-prefill.task"
     */
    public static String getFilename(String url) {
        String[] parts = url.split("/");
        if (parts.length > 0) {
            return parts[parts.length - 1]; // last segment
        }
        throw new IllegalArgumentException("Filename not found in URL: " + url);
    }
}
