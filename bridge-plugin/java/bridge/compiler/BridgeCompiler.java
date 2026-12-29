package bridge.compiler;

import bridge.asm.HierarchicalWriter;
import bridge.asm.HierarchyScanner;
import bridge.asm.TypeMap;
import org.codehaus.plexus.util.DirectoryScanner;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.ClassNode;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static bridge.compiler.ForkVisitor.*;

public final class BridgeCompiler {
    private static final String CLASS_PATTERN = "**/*.class";
    private static final int SCAN_OPTIONS = ClassReader.SKIP_CODE | ClassReader.SKIP_FRAMES | ClassReader.SKIP_DEBUG;
    private static final int SKIP_TRANSFORM = -1;

    private BridgeCompiler() {}

    private static int parseFlags(List<String> options) {
        int flags = 0;
        for (String flag : options) {
            switch (flag.replaceAll("[\\s\\-]", "_").toUpperCase(Locale.ROOT)) {
                case "NO_DEBUG":
                    flags |= NO_NAMED_PARAMS | NO_NAMED_LOCALS | NO_SOURCE_EXT | NO_SOURCE_NAMES | NO_MODULE_VERSIONS | NO_LINE_NUMBERS;
                    break;
                case "NO_NAMED_PARAMETERS":
                case "NO_NAMED_PARAMS":
                    flags |= NO_NAMED_PARAMS;
                    break;
                case "NO_NAMED_LOCALS":
                    flags |= NO_NAMED_LOCALS;
                    break;
                case "NO_SOURCE":
                    flags |= NO_SOURCE_EXT | NO_SOURCE_NAMES;
                    break;
                case "NO_SOURCE_NAMES":
                case "NO_SOURCE_NAME":
                    flags |= NO_SOURCE_NAMES;
                    break;
                case "NO_SOURCE_EXT":
                case "NO_SOURCE_EXTENSION":
                case "NO_SOURCE_EXTENSIONS":
                    flags |= NO_SOURCE_EXT;
                    break;
                case "NO_MODULE_VERSION":
                case "NO_MODULE_VERSIONS":
                    flags |= NO_MODULE_VERSIONS;
                    break;
                case "NO_LINE_NUMBERS":
                    flags |= NO_LINE_NUMBERS;
                    break;
                case "FORCE_COMPILE":
                case "FORCE_RECOMPILE":
                    break;
                case "NO_COMPILE":
                case "NO_RECOMPILE":
                case "SKIP_COMPILE":
                case "SKIP_RECOMPILE":
                    return SKIP_TRANSFORM;
                default:
                    System.err.println("Unknown Bridge compiler flag: " + flag);
            }
        }
        return flags;
    }

    public static void compile(Path classes, List<Path> classpath, List<String> includes, List<String> excludes,
                               List<String> options) throws IOException {
        int flags = parseFlags(options);
        if (flags == SKIP_TRANSFORM || !Files.isDirectory(classes)) return;
        String[] includePatterns = includes.isEmpty() ? new String[] {CLASS_PATTERN} : includes.toArray(new String[0]);

        TypeMap types = new TypeMap();
        Set<String> scanned = new HashSet<>();
        for (String name : scan(classes, new String[] {CLASS_PATTERN}, null)) {
            scanned.add(name.replace(File.separatorChar, '/'));
            try (InputStream input = Files.newInputStream(classes.resolve(name))) {
                new ClassReader(input).accept(new BridgeScanner(types), SCAN_OPTIONS);
            }
        }
        for (Path dependency : classpath) {
            scanDependency(dependency, types, scanned);
        }

        for (String name : scan(classes, includePatterns, excludes.toArray(new String[0]))) {
            Path input = classes.resolve(name);
            ClassNode code = new ClassNode();
            BridgeVisitor visitor = new BridgeVisitor(code, types);
            try (InputStream stream = Files.newInputStream(input)) {
                new ClassReader(stream).accept(visitor, ClassReader.EXPAND_FRAMES);
            }
            for (Map.Entry<Integer, Boolean> fork : visitor.forks.entrySet()) {
                int release = fork.getKey();
                HierarchicalWriter writer = new HierarchicalWriter(types, ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS);
                code.accept(new ForkVisitor(writer, visitor, release, flags));

                Path output = input;
                if (fork.getValue()) {
                    output = classes.resolve("META-INF/versions/" + release + '/' + visitor.name + ".class");
                    Files.createDirectories(output.getParent());
                }
                Files.write(output, writer.toByteArray());
            }
        }
    }

    private static String[] scan(Path directory, String[] includes, String[] excludes) {
        DirectoryScanner scanner = new DirectoryScanner();
        scanner.setBasedir(directory.toFile());
        scanner.setIncludes(includes);
        scanner.setExcludes(excludes);
        scanner.scan();
        return scanner.getIncludedFiles();
    }

    private static void scanDependency(Path dependency, TypeMap types, Set<String> scanned) throws IOException {
        if (Files.isDirectory(dependency)) {
            for (String name : scan(dependency, new String[] {CLASS_PATTERN}, null)) {
                if (!scanned.add(name.replace(File.separatorChar, '/'))) continue;
                try (InputStream input = Files.newInputStream(dependency.resolve(name))) {
                    new ClassReader(input).accept(new HierarchyScanner(types), SCAN_OPTIONS);
                }
            }
        } else if (dependency.toString().endsWith(".jar") && Files.isRegularFile(dependency)) {
            try (ZipInputStream input = new ZipInputStream(Files.newInputStream(dependency))) {
                for (ZipEntry entry; (entry = input.getNextEntry()) != null;) {
                    if (!entry.getName().endsWith(".class") || !scanned.add(entry.getName())) continue;
                    new ClassReader(input).accept(new HierarchyScanner(types), SCAN_OPTIONS);
                }
            }
        }
    }
}
