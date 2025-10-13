package in.nishantapps.zentithllmai.adapters;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import io.noties.prism4j.GrammarLocator;
import io.noties.prism4j.Prism4j;
import io.noties.prism4j.Prism4j.Grammar;


/**
 * Grammar locator for Prism4j syntax highlighting
 * This class provides syntax highlighting support for multiple programming languages
 * 
 * Supported languages:
 * - Java, JavaScript, TypeScript
 * - Python, C/C++, C#, Kotlin, Swift
 * - Go, Rust, PHP, Ruby, Scala
 * - HTML, CSS, XML, JSON, YAML
 * - SQL, Bash/Shell, Markdown
 * 
 * Usage in markdown:
 * ```java
 * public class Example {
 *     public static void main(String[] args) {
 *         System.out.println("Hello World!");
 *     }
 * }
 * ```
 * 
 * Tables are supported with the following syntax:
 * | Header 1 | Header 2 | Header 3 |
 * |----------|----------|----------|
 * | Row 1    | Data 1   | Data 2   |
 * | Row 2    | Data 3   | Data 4   |
 */
public class CustomGrammarLocator implements GrammarLocator {

    @Nullable
    @Override
    public Grammar grammar(@NonNull Prism4j prism4j, @NonNull String language) {
        // Use Prism4j's built-in grammar locator to find the grammar
        // This delegates to the annotation processor generated grammars
        
        switch (language.toLowerCase()) {
            case "java":
                return prism4j.grammar("java");
            case "javascript":
            case "js":
                return prism4j.grammar("javascript");
            case "python":
            case "py":
                return prism4j.grammar("python");
            case "cpp":
            case "c++":
                return prism4j.grammar("cpp");
            case "c":
                return prism4j.grammar("c");
            case "csharp":
            case "cs":
                return prism4j.grammar("csharp");
            case "kotlin":
            case "kt":
                return prism4j.grammar("kotlin");
            case "swift":
                return prism4j.grammar("swift");
            case "go":
                return prism4j.grammar("go");
            case "rust":
                return prism4j.grammar("rust");
            case "php":
                return prism4j.grammar("php");
            case "ruby":
                return prism4j.grammar("ruby");
            case "scala":
                return prism4j.grammar("scala");
            case "typescript":
            case "ts":
                return prism4j.grammar("typescript");
            case "html":
                return prism4j.grammar("markup");
            case "css":
                return prism4j.grammar("css");
            case "xml":
                return prism4j.grammar("markup");
            case "json":
                return prism4j.grammar("json");
            case "yaml":
            case "yml":
                return prism4j.grammar("yaml");
            case "sql":
                return prism4j.grammar("sql");
            case "bash":
            case "shell":
                return prism4j.grammar("bash");
            case "markdown":
            case "md":
                return prism4j.grammar("markdown");
            default:
                return null;
        }
    }
    
    @NonNull
    @Override
    public Set<String> languages() {
        Set<String> langs = new HashSet<>();
        Collections.addAll(langs,
            "java", "javascript", "js", "python", "py", "cpp", "c++", "c", 
            "csharp", "cs", "kotlin", "kt", "swift", "go", "rust", "php", 
            "ruby", "scala", "typescript", "ts", "html", "css", "xml", 
            "json", "yaml", "yml", "sql", "bash", "shell", "markdown", "md"
        );
        return langs;
    }
}