import com.sun.source.util.JavacTask;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Parses every source file with the installed JDK without resolving Minecraft dependencies. */
public final class ParseJavaSources {
    private ParseJavaSources() {}

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Usage: ParseJavaSources <source-root>");
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) throw new IllegalStateException("A full JDK is required (javac was not found).");

        List<File> files = new ArrayList<>();
        try (var paths = Files.walk(Path.of(args[0]))) {
            paths.filter(path -> path.toString().endsWith(".java"))
                    .sorted().forEach(path -> files.add(path.toFile()));
        }
        if (files.isEmpty()) throw new IllegalStateException("No Java sources were found.");

        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        try (StandardJavaFileManager manager = compiler.getStandardFileManager(diagnostics, null, null)) {
            Iterable<? extends JavaFileObject> units = manager.getJavaFileObjectsFromFiles(files);
            JavacTask task = (JavacTask) compiler.getTask(null, manager, diagnostics,
                    List.of("-proc:none", "--release", "21"), null, units);
            int parsed = 0;
            for (var ignored : task.parse()) parsed++;
            for (Diagnostic<? extends JavaFileObject> diagnostic : diagnostics.getDiagnostics()) {
                System.err.printf(Locale.ROOT, "%s %s:%d: %s%n", diagnostic.getKind(),
                        diagnostic.getSource(), diagnostic.getLineNumber(), diagnostic.getMessage(Locale.ROOT));
            }
            boolean errors = diagnostics.getDiagnostics().stream()
                    .anyMatch(diagnostic -> diagnostic.getKind() == Diagnostic.Kind.ERROR);
            if (errors) System.exit(1);
            System.out.println("PASS: Java syntax parsed for " + parsed + " source files (type/API checks require Gradle).");
        }
    }
}
