/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
import com.sun.source.doctree.DocCommentTree;
import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.ModuleTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.VariableTree;
import com.sun.source.util.DocTrees;
import com.sun.source.util.JavacTask;
import com.sun.source.util.TreePath;
import com.sun.source.util.TreePathScanner;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaFileObject;
import javax.tools.ToolProvider;

/**
 * Parses all current OpenData Java sources with the JDK compiler front end.
 * Reports missing or empty declaration documentation without resolving dependencies.
 * Generated and implicit members are not source declarations.
 *
 * @author Terry Curran
 * @since 4.5.1
 * @version 4.6.0
 */
public final class JavaDocumentationAudit {

    /** Maven modules included in the source audit. */
    private static final List<String> MODULES = List.of(
            "opendata-api", "opendata-core", "opendata-plugins", "opendata-launcher");

    /** Prevents instantiation of the command-line audit. */
    private JavaDocumentationAudit() {
    }

    /**
     * Audits source declarations and exits nonzero if any findings are reported.
     * @param args optional repository root (defaults to the working directory)
     * @throws IOException if source files cannot be read
     */
    public static void main(String[] args) throws IOException {
        if (args.length > 1) {
            throw new IllegalArgumentException("Usage: java scripts/JavaDocumentationAudit.java [repository-root]");
        }
        var root = Path.of(args.length == 0 ? "." : args[0]).toAbsolutePath().normalize();
        var sources = new ArrayList<Path>();
        var findings = new ArrayList<String>();
        for (var module : MODULES) {
            for (var sourceSet : List.of("main", "test")) {
                var sourceRoot = root.resolve(module).resolve("src").resolve(sourceSet).resolve("java");
                if (!Files.isDirectory(sourceRoot)) {
                    if (!(module.equals("opendata-launcher") && sourceSet.equals("test"))) {
                        findings.add(root.relativize(sourceRoot) + ": missing source directory");
                    }
                    continue;
                }
                collect(root, sourceRoot, sourceSet.equals("main"), sources, findings);
            }
        }
        var compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            throw new IllegalStateException("A full JDK is required.");
        }
        var diagnostics = new DiagnosticCollector<JavaFileObject>();
        int declarations = 0;
        try (var manager = compiler.getStandardFileManager(diagnostics, null, StandardCharsets.UTF_8)) {
            var task = (JavacTask) compiler.getTask(null, manager, diagnostics,
                    List.of("-proc:none"), null, manager.getJavaFileObjectsFromPaths(sources));
            var docs = DocTrees.instance(task);
            for (var unit : task.parse()) {
                var scanner = new Scanner(root, unit, docs, findings);
                scanner.scan(unit, null);
                declarations += scanner.declarations;
            }
        }
        for (var diagnostic : diagnostics.getDiagnostics()) {
            if (diagnostic.getKind() == Diagnostic.Kind.ERROR) {
                var source = diagnostic.getSource();
                var file = source == null ? "<compiler>" : root.relativize(Path.of(source.toUri())).toString();
                findings.add(file + ":" + diagnostic.getLineNumber() + ": parse error: " + diagnostic.getMessage(null));
            }
        }
        findings.stream().sorted().forEach(System.out::println);
        System.out.printf("Java documentation audit: %d source files, %d declarations, %d finding(s).%n",
                sources.size(), declarations, findings.size());
        if (!findings.isEmpty()) {
            System.exit(1);
        }
    }

    /**
     * Collects Java files and checks package-descriptor presence in production packages.
     * @param root repository root
     * @param sourceRoot module source directory
     * @param production whether package descriptors are required
     * @param sources accumulated source paths
     * @param findings accumulated diagnostics
     * @throws IOException if a source directory cannot be traversed
     */
    private static void collect(Path root, Path sourceRoot, boolean production,
            List<Path> sources, List<String> findings) throws IOException {
        Set<Path> packages = new TreeSet<>();
        try (var paths = Files.walk(sourceRoot)) {
            for (var path : paths.filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".java")).sorted().toList()) {
                sources.add(path);
                if (production && !path.getFileName().toString().equals("module-info.java")) {
                    packages.add(path.getParent());
                }
            }
        }
        for (var directory : packages) {
            var descriptor = directory.resolve("package-info.java");
            if (!Files.isRegularFile(descriptor)) {
                findings.add(root.relativize(descriptor) + ": missing package descriptor");
            }
        }
    }

    /** Visits named types, explicit members, packages and modules. */
    private static final class Scanner extends TreePathScanner<Void, Void> {
        /** Source path relative to the repository root. */
        private final Path file;
        /** Parsed compilation unit. */
        private final CompilationUnitTree unit;
        /** Compiler documentation service. */
        private final DocTrees docs;
        /** Shared collection of audit findings. */
        private final List<String> findings;
        /** Number of explicit declarations checked in this unit. */
        private int declarations;

        /**
         * Creates a declaration scanner for one parsed compilation unit.
         * @param root repository root
         * @param unit parsed source
         * @param docs compiler documentation service
         * @param findings accumulated diagnostics
         */
        private Scanner(Path root, CompilationUnitTree unit, DocTrees docs, List<String> findings) {
            this.file = root.relativize(Path.of(unit.getSourceFile().toUri()));
            this.unit = unit;
            this.docs = docs;
            this.findings = findings;
        }

        /** {@inheritDoc} */
        @Override
        public Void visitCompilationUnit(CompilationUnitTree node, Void unused) {
            if (file.getFileName().toString().equals("package-info.java") && node.getPackage() != null) {
                check(new TreePath(getCurrentPath(), node.getPackage()), "package " + node.getPackageName());
            }
            return super.visitCompilationUnit(node, unused);
        }

        /** {@inheritDoc} */
        @Override
        public Void visitModule(ModuleTree node, Void unused) {
            check(getCurrentPath(), "module " + node.getName());
            return super.visitModule(node, unused);
        }

        /** {@inheritDoc} */
        @Override
        public Void visitClass(ClassTree node, Void unused) {
            if (!node.getSimpleName().toString().isEmpty()) {
                check(getCurrentPath(), "type " + node.getSimpleName());
            }
            return super.visitClass(node, unused);
        }

        /** {@inheritDoc} */
        @Override
        public Void visitMethod(MethodTree node, Void unused) {
            var owner = getCurrentPath().getParentPath().getLeaf();
            var name = node.getName().toString();
            if (name.equals("<init>") && owner instanceof ClassTree type) {
                name = type.getSimpleName().toString();
            }
            check(getCurrentPath(), "method/constructor " + name + "(" + node.getParameters().size() + " parameters)");
            return super.visitMethod(node, unused);
        }

        /**
         * Checks explicit fields and enum constants, but not local variables,
         * parameters or record components (documented on the record).
         *
         * @param node variable declaration
         * @param unused unused scanner argument
         * @return scanner result
         */
        @Override
        public Void visitVariable(VariableTree node, Void unused) {
            var owner = getCurrentPath().getParentPath().getLeaf();
            if (owner instanceof ClassTree type
                    && (type.getKind() != Tree.Kind.RECORD
                    || node.getModifiers().getFlags().contains(javax.lang.model.element.Modifier.STATIC))) {
                check(getCurrentPath(), "field " + node.getName());
            }
            return super.visitVariable(node, unused);
        }

        /**
         * Reports an absent or empty documentation comment on one source declaration.
         * @param path compiler path to declaration
         * @param label readable declaration identity
         */
        private void check(TreePath path, String label) {
            Tree declaration = path.getLeaf();
            var position = docs.getSourcePositions().getStartPosition(unit, declaration);
            if (position < 0) {
                return;
            }
            declarations++;
            DocCommentTree comment = docs.getDocCommentTree(path);
            if (comment == null || (comment.getFullBody().stream().allMatch(part -> part.toString().isBlank())
                    && comment.getBlockTags().isEmpty())) {
                findings.add(file + ":" + unit.getLineMap().getLineNumber(position) + ": missing Javadoc: " + label);
            }
        }
    }
}
