package in.nishantapps.zentithllmai.utils;

public final class ModelNameUtils {
    private ModelNameUtils() {}

    // Pretty name with extension stripped if present
    public static String prettyFromFilename(String filename) {
        if (filename == null) return "";
        String name = filename;
        int dot = name.lastIndexOf('.');
        if (dot > 0) name = name.substring(0, dot);
        return prettifyTokens(name);
    }

    // Pretty name from raw text (safe to call on filenames too)
    public static String prettyFromRaw(String raw) {
        if (raw == null) return "";
        return prettifyTokens(raw);
    }

    // Pretty print a model name for display (from repo name or filename)
    public static String prettyModelName(String raw) {
        if (raw == null || raw.trim().isEmpty()) return "Model";
        String base = raw;

        // If it's a filename, drop known extensions
        int dot = base.lastIndexOf('.');
        if (dot > 0) {
            String ext = base.substring(dot).toLowerCase();
            if (ext.equals(".gguf") || ext.equals(".task") || ext.equals(".bin")) {
                base = base.substring(0, dot);
            }
        }

        // Normalize separators
        base = base.replace('-', ' ').replace('_', ' ');

        // Remove format/quantization/context tokens
        base = base.replaceAll("(?i)\\b(gguf|task|model|weight|weights)\\b", " ");
        base = base.replaceAll("(?i)\\bq\\d+(?:_[0-9a-z]+)*\\b", " "); // q4, q4_k_m, q8_0, etc
        base = base.replaceAll("(?i)\\b(int|i)\\d+\\b", " ");       // int4, i8
        base = base.replaceAll("(?i)\\bf(16|32)\\b", " ");             // f16, f32
        base = base.replaceAll("(?i)\\bekv\\d+\\b", " ");            // ekv4096, etc
        base = base.replaceAll("(?i)\\b(cp?m|k_m|k_s|k_l)\\b", " ");   // misc suffix noise

        // Collapse whitespace
        base = base.replaceAll("\\s+", " ").trim();
        if (base.isEmpty()) base = raw;

        // Title case tokens
        String pretty = prettyFromRaw(base);

        // Normalize 7b/13b -> 7B/13B and similar patterns inside tokens
        String[] tokens = pretty.split(" ");
        StringBuilder out = new StringBuilder();
        for (String t : tokens) {
            String fixed = t.replaceAll("(?<=\\d)b\\b", "B");
            if (out.length() > 0) out.append(' ');
            out.append(fixed);
        }
        pretty = out.toString();

        return pretty.isEmpty() ? "Model" : pretty;
    }

    private static String prettifyTokens(String input) {
        String name = input.replace('-', ' ').replace('_', ' ').trim();
        String[] parts = name.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            String out = p.substring(0, 1).toUpperCase() + (p.length() > 1 ? p.substring(1).toLowerCase() : "");
            if (sb.length() > 0) sb.append(' ');
            sb.append(out);
        }
        return sb.toString();
    }
}
