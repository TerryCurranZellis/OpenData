/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.architecture;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * Guards Maven and source boundaries between API, Core, providers and Launcher.
 *
 * @author Terry Curran
 * @since 4.1.0
 * @version 4.6.0
 */
class ModuleBoundariesTest {

    /** Pattern locating declared dependencies on OpenData reactor modules. */
    private static final Pattern DEPENDENCY = Pattern.compile(
            "(?s)<dependency>\\s*<groupId>\\s*(?:com\\.towermarsh|\\$\\{project\\.groupId\\})"
            + "\\s*</groupId>\\s*<artifactId>\\s*(opendata-[^<]+)\\s*</artifactId>(.*?)</dependency>");
    /** Pattern identifying explicitly test-scoped Maven dependencies. */
    private static final Pattern TEST_SCOPE = Pattern.compile("<scope>\\s*test\\s*</scope>");

    /**
     * Verifies that every module's declared Maven dependencies follow the
     * rules.
     *
     * @throws IOException when a project file cannot be read
     */
    @Test
    void mavenDependenciesRespectModuleBoundaries() throws IOException {
        var root = repositoryRoot();
        checkPom(root.resolve("opendata-api/pom.xml"), Set.of(), Set.of());
        checkPom(root.resolve("opendata-core/pom.xml"), Set.of("opendata-api"), Set.of());
        checkPom(root.resolve("opendata-plugins/pom.xml"), Set.of("opendata-api"), Set.of("opendata-core"));
        checkPom(root.resolve("opendata-launcher/pom.xml"),
                Set.of("opendata-api", "opendata-core", "opendata-plugins"), Set.of());
    }

    /**
     * Verifies that the startup-only launcher contains no Java tests or JUnit
     * dependency.
     *
     * @throws IOException if the launcher cannot be inspected
     */
    @Test
    void launcherDoesNotOwnTests() throws IOException {
        var launcher = repositoryRoot().resolve("opendata-launcher");
        var testSources = launcher.resolve("src/test/java");
        if (Files.isDirectory(testSources)) {
            try (var files = Files.walk(testSources)) {
                assertFalse(files.anyMatch(path -> path.toString().endsWith(".java")));
            }
        }
        assertFalse(Files.readString(launcher.resolve("pom.xml")).contains("org.junit.jupiter"));
    }

    /**
     * Verifies the reactor has exactly the four supported modules and no Common
     * dependency.
     *
     * @throws IOException when a POM cannot be read
     */
    @Test
    void reactorContainsExactlyFourModules() throws IOException {
        var root = repositoryRoot();
        var pom = Files.readString(root.resolve("pom.xml"));
        var matcher = Pattern.compile("<module>\\s*([^<]+?)\\s*</module>").matcher(pom);
        var modules = new java.util.ArrayList<String>();
        while (matcher.find()) {
            modules.add(matcher.group(1));
        }
        assertEquals(4, modules.size());
        assertEquals(Set.of("opendata-api", "opendata-core", "opendata-plugins", "opendata-launcher"),
                Set.copyOf(modules));
        assertFalse(pom.contains("<artifactId>opendata-common</artifactId>"));
        assertFalse(Files.exists(root.resolve("opendata-common/pom.xml")));
    }

    /**
     * Verifies Java module descriptors follow the internal dependency
     * direction.
     *
     * @throws IOException when a descriptor cannot be read
     */
    @Test
    void moduleDescriptorsRespectInternalDependencies() throws IOException {
        var root = repositoryRoot();
        var requirement = Pattern.compile("requires\\s+(?:(?:transitive|static)\\s+)*"
                + "com\\.towermarsh\\.opendata\\.(\\w+)\\s*;");
        for (var module : List.of("opendata-api", "opendata-core")) {
            var descriptor = Files.readString(root.resolve(module + "/src/main/java/module-info.java"));
            var matcher = requirement.matcher(descriptor);
            var dependencies = new java.util.HashSet<String>();
            while (matcher.find()) {
                dependencies.add(matcher.group(1));
            }
            assertEquals(module.equals("opendata-api") ? Set.of() : Set.of("api"), dependencies, module);
        }
    }

    /**
     * Catches forbidden source imports even when Maven dependencies are
     * missing.
     *
     * @throws IOException when a source file cannot be read
     */
    @Test
    void productionSourcesDoNotImportForbiddenModules() throws IOException {
        var root = repositoryRoot();
        checkImports(root.resolve("opendata-api/src/main/java"),
                "import com.towermarsh.opendata.common.",
                "import com.towermarsh.opendata.core.");
        for (var module : List.of("opendata-api", "opendata-core", "opendata-plugins", "opendata-launcher")) {
            checkImports(root.resolve(module + "/src/main/java"),
                    "import com.towermarsh.opendata.common.",
                    "import com.towermarsh.opendata.util.");
        }
    }

    /**
     * Verifies that shared property validation has a single API owner.
     */
    @Test
    void pluginPropertyValidationBelongsToApi() {
        var root = repositoryRoot();
        var relative = "src/main/java/com/towermarsh/opendata/validation/PluginPropertyValues.java";
        assertTrue(Files.isRegularFile(root.resolve("opendata-api").resolve(relative)));
        assertFalse(Files.exists(root.resolve("opendata-core").resolve(relative)));
    }

    /**
     * Checks for accidental provider implementation imports in shared modules
     * and forbidden Core imports in provider implementations.
     *
     * @throws IOException when production sources cannot be read
     */
    @Test
    void providersAndSharedModulesDoNotImportForbiddenImplementations() throws IOException {
        var root = repositoryRoot();
        var providerClass = Pattern.compile(
                "^import\\s+(?:static\\s+)?com\\.towermarsh\\.opendata\\.plugin\\.[a-z][a-z0-9]*\\.");
        for (var module : List.of("opendata-api", "opendata-core")) {
            checkMatchingImports(root.resolve(module + "/src/main/java"), providerClass);
        }
        checkImports(root.resolve("opendata-plugins/src/main/java"),
                "import com.towermarsh.opendata.core.",
                "import com.towermarsh.opendata.gui.",
                "import com.towermarsh.opendata.app.",
                "import com.towermarsh.opendata.parser.",
                "import org.apache.commons.csv.",
                "import org.apache.poi.",
                "import com.fasterxml.jackson.databind.",
                "import com.fasterxml.jackson.core.");
    }

    /**
     * Prevents the reintroduction of provider-owned JDK HTTP clients or Core
     * transport imports.
     */
    @Test
    void httpTransportBelongsToCore() throws IOException {
        var root = repositoryRoot();
        for (var module : List.of("opendata-api", "opendata-plugins")) {
            var sourceRoot = root.resolve(module + "/src/main/java");
            try (var sources = Files.walk(sourceRoot)) {
                for (var source : sources.filter(path -> path.toString().endsWith(".java")).toList()) {
                    var contents = Files.readString(source);
                    assertFalse(contents.contains("HttpClient.newBuilder("), () -> "HTTP client outside Core: " + source);
                    assertFalse(contents.contains("HttpClient.newHttpClient("), () -> "HTTP client outside Core: " + source);
                }
            }
            checkImports(sourceRoot, "import com.towermarsh.opendata.download.JdkHttpTransport;");
        }
    }

    /**
     * Verifies prepared JDBC batch execution and typed binders have one API
     * owner.
     */
    @Test
    void jdbcBatchExecutionBelongsToApi() throws IOException {
        var root = repositoryRoot();
        var api = root.resolve("opendata-api/src/main/java/com/towermarsh/opendata/database");
        for (var name : List.of("JdbcBatchExecutor.java", "JdbcStatementBinder.java")) {
            assertTrue(Files.isRegularFile(api.resolve(name)));
        }
        for (var module : List.of("opendata-api", "opendata-core", "opendata-plugins")) {
            var sourceRoot = root.resolve(module + "/src/main/java");
            checkImports(sourceRoot, "import com.towermarsh.opendata.common.database.jdbc.JdbcBatchExecutor;",
                    "import com.towermarsh.opendata.common.database.jdbc.JdbcStatementBinder;");
            try (var sources = Files.walk(sourceRoot)) {
                for (var source : sources.filter(path -> path.toString().endsWith(".java")).toList()) {
                    if (source.equals(api.resolve("JdbcBatchExecutor.java"))) {
                        continue;
                    }
                    var content = Files.readString(source);
                    assertFalse(content.contains(".executeBatch("), () -> "Duplicate JDBC batch execution: " + source);
                    assertFalse(content.contains(".addBatch("), () -> "Duplicate JDBC batch binding: " + source);
                }
            }
        }
    }

    /**
     * Verifies the relocated query and upsert contracts have one API owner.
     */
    @Test
    void jdbcQueryHelpersBelongToApi() throws IOException {
        var root = repositoryRoot();
        var api = root.resolve("opendata-api/src/main/java/com/towermarsh/opendata/database");
        for (var name : List.of("AbstractJdbcUpsertAdapter", "JdbcUpsertAdapter", "JdbcCompletedFileKeys")) {
            assertTrue(Files.isRegularFile(api.resolve(name + ".java")));
            for (var module : List.of("opendata-core", "opendata-plugins")) {
                checkImports(root.resolve(module + "/src/main/java"),
                        "import com.towermarsh.opendata.common.database.jdbc." + name + ";");
            }
        }
    }

    /**
     * Verifies SQL script loading, execution and registration have one API
     * owner.
     */
    @Test
    void sqlScriptExecutionBelongsToApi() throws IOException {
        var root = repositoryRoot();
        var api = root.resolve("opendata-api/src/main/java/com/towermarsh/opendata/database");
        for (var name : List.of("SqlScriptExecutor", "SqlResourcePluginRegistrar")) {
            assertTrue(Files.isRegularFile(api.resolve(name + ".java")));
            for (var module : List.of("opendata-core", "opendata-plugins")) {
                checkImports(root.resolve(module + "/src/main/java"),
                        "import com.towermarsh.opendata.common.database." + name + ";");
            }
        }
    }

    /**
     * Verifies transaction and persistence infrastructure has a single API
     * owner.
     */
    @Test
    void jdbcTransactionsBelongToApi() throws IOException {
        var root = repositoryRoot();
        var api = root.resolve("opendata-api/src/main/java/com/towermarsh/opendata/database");
        for (var name : List.of("JdbcConnectionCleanup", "JdbcTransaction", "JdbcTransactionTemplate",
                "JdbcTransactions", "JdbcUpsertExecutor", "JdbcUpsertResult", "PersistenceResult")) {
            assertTrue(Files.isRegularFile(api.resolve(name + ".java")));
        }
        for (var module : List.of("opendata-api", "opendata-core", "opendata-plugins")) {
            var sourceRoot = root.resolve(module + "/src/main/java");
            checkImports(sourceRoot, "import com.towermarsh.opendata.common.database.jdbc.");
            try (var sources = Files.walk(sourceRoot)) {
                for (var source : sources.filter(path -> path.toString().endsWith(".java")).toList()) {
                    if (source.equals(api.resolve("JdbcTransactions.java"))) {
                        continue;
                    }
                    var content = Files.readString(source);
                    assertFalse(content.contains(".setAutoCommit("), () -> "Duplicate transaction lifecycle: " + source);
                    assertFalse(content.contains(".rollback("), () -> "Duplicate transaction rollback: " + source);
                }
            }
        }
    }

    /**
     * Verifies foundational utilities have a single API owner.
     */
    @Test
    void foundationalUtilitiesBelongToApi() throws IOException {
        var root = repositoryRoot();
        var api = root.resolve("opendata-api/src/main/java/com/towermarsh/opendata/foundation");
        for (var name : List.of("DateTimeParsers", "FileOperations", "DurationConstants",
                "DurationFormat", "DurationFormatter", "NumberFormatter", "CurrencyConstants",
                "CurrencyFormatter", "CurrencyResolution", "MonetaryPrecision", "ByteOrderMark",
                "TextEncoding", "UnicodeText", "DiscoveryTextNormalizer")) {
            assertTrue(Files.isRegularFile(api.resolve(name + ".java")));
            assertUniqueSourceOwner(root, name, "opendata-api");
        }
        for (var module : List.of("opendata-api", "opendata-core", "opendata-plugins")) {
            checkImports(root.resolve(module + "/src/main/java"),
                    "import com.towermarsh.opendata.util.");
        }
    }

    /**
     * Verifies PDFBox and generic PDF text extraction belong to Core alone.
     */
    @Test
    void pdfTextExtractionBelongsToCore() throws IOException {
        var root = repositoryRoot();
        assertTrue(Files.isRegularFile(root.resolve(
                "opendata-api/src/main/java/com/towermarsh/opendata/parsing/PdfTextExtractorService.java")));
        assertTrue(Files.isRegularFile(root.resolve(
                "opendata-core/src/main/java/com/towermarsh/opendata/parser/PdfBoxTextExtractor.java")));
        assertFalse(Files.exists(root.resolve(
                "opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopus/common/extract/PdfTextExtractor.java")));
        for (var module : List.of("opendata-api", "opendata-plugins")) {
            checkImports(root.resolve(module + "/src/main/java"), "import org.apache.pdfbox.",
                    "import com.towermarsh.opendata.parser.PdfBoxTextExtractor;");
            assertFalse(Files.readString(root.resolve(module + "/pom.xml")).contains("<artifactId>pdfbox</artifactId>"));
        }
    }

    /**
     * Verifies HTML parsing belongs to Core alone.
     */
    @Test
    void htmlDiscoveryBelongsToCore() throws IOException {
        var root = repositoryRoot();
        for (var module : List.of("opendata-api", "opendata-plugins")) {
            checkImports(root.resolve(module + "/src/main/java"), "import org.jsoup.",
                    "import com.towermarsh.opendata.discovery.JsoupHtmlLinkDiscoverer;");
        }
    }

    /**
     * Verifies CSV infrastructure has one implementation owner.
     */
    @Test
    void csvParsingBelongsToCore() throws IOException {
        var root = repositoryRoot();
        checkImports(root.resolve("opendata-api/src/main/java"),
                "import org.apache.commons.csv.", "import org.apache.poi.");
    }

    /**
     * Enforces the four-package provider structure while preserving shared
     * Electric and Octopus family implementation packages.
     *
     * @throws IOException when source directories cannot be read
     */
    @Test
    void providerPackagesFollowFourPackageLayout() throws IOException {
        var root = repositoryRoot().resolve("opendata-plugins/src");
        var providers = List.of("electricdemand", "electricsupply", "octopus",
                "octopusadjustment", "ofgem", "openmeteo");
        var allowed = Set.of("", "extract", "transform", "load");
        for (var sourceSet : List.of("main", "test")) {
            var pluginRoot = root.resolve(sourceSet + "/java/com/towermarsh/opendata/plugin");
            for (var provider : providers) {
                var providerRoot = pluginRoot.resolve(provider);
                if ("test".equals(sourceSet) && !Files.isDirectory(providerRoot)) {
                    continue;
                }
                var actual = new java.util.HashSet<String>();
                try (var files = Files.walk(providerRoot)) {
                    for (var file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                        var relative = providerRoot.relativize(file.getParent())
                                .toString().replace('\\', '/');
                        if ("octopus".equals(provider)
                                && (relative.equals("common") || relative.startsWith("common/"))) {
                            continue;
                        }
                        assertTrue(allowed.contains(relative),
                                () -> "Unexpected provider package: " + file);
                        actual.add(relative);
                    }
                }
                if ("main".equals(sourceSet)) {
                    assertEquals(allowed, actual, "Missing provider package: " + provider);
                }
            }
        }
    }

    /**
     * Ensures API has only test dependencies and JDK module requirements.
     *
     * @throws IOException if project sources cannot be read
     */
    @Test
    void apiProductionDependenciesAreJdkOnly() throws IOException {
        var api = repositoryRoot().resolve("opendata-api");
        var dependencies = Pattern.compile("(?s)<dependency>(.*?)</dependency>")
                .matcher(Files.readString(api.resolve("pom.xml")));
        while (dependencies.find()) {
            assertTrue(TEST_SCOPE.matcher(dependencies.group(1)).find(),
                    "API dependency must be test-scoped: " + dependencies.group(1));
        }
        var descriptor = Files.readString(api.resolve("src/main/java/module-info.java"));
        var requirements = Pattern.compile("requires\\s+(?:(?:transitive|static)\\s+)*([\\w.]+)\\s*;")
                .matcher(descriptor);
        var jdkModules = java.lang.module.ModuleFinder.ofSystem();
        while (requirements.find()) {
            assertTrue(jdkModules.find(requirements.group(1)).isPresent(),
                    "Non-JDK API module: " + requirements.group(1));
        }
    }

    /**
     * Guards production package and compilation-unit ownership across modules.
     * Test packages may intentionally overlap for classpath integration tests.
     *
     * @throws IOException if source directories cannot be read
     */
    @Test
    void productionPackagesAndTypesHaveUniqueOwners() throws IOException {
        var root = repositoryRoot();
        var packages = new java.util.HashMap<String, String>();
        var types = new java.util.HashMap<String, Path>();
        var declaration = Pattern.compile("(?m)^\\s*package\\s+([\\w.]+)\\s*;");
        for (var module : productionModules()) {
            var sourceRoot = root.resolve(module + "/src/main/java");
            try (var files = Files.walk(sourceRoot)) {
                for (var file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                    var name = file.getFileName().toString();
                    if ("module-info.java".equals(name)) {
                        continue;
                    }
                    var matcher = declaration.matcher(Files.readString(file));
                    assertTrue(matcher.find(), "Missing package declaration: " + file);
                    var pkg = matcher.group(1);
                    var previousModule = packages.putIfAbsent(pkg, module);
                    assertTrue(previousModule == null || previousModule.equals(module),
                            "Split production package: " + pkg + " in " + previousModule + " and " + module);
                    if (!"package-info.java".equals(name)) {
                        var previousFile = types.putIfAbsent(pkg + "." + name, file);
                        assertTrue(previousFile == null,
                                "Duplicate compilation unit: " + previousFile + " and " + file);
                    }
                }
            }
        }
    }

    /**
     * Protects the JSON validation adapter and selected provider-specific policies.
     *
     * @throws IOException if source directories cannot be read
     */
    @Test
    void unicodeParserAndProviderPoliciesHaveCorrectOwners() throws IOException {
        var root = repositoryRoot();
        assertUniqueSourceOwner(root, "DataParser", "opendata-core");
        assertUniqueSourceOwner(root, "DataParserFactory", "opendata-core");
        assertUniqueSourceOwner(root, "UnicodeJsonParser", "opendata-core");
        assertUniqueSourceOwner(root, "OpenMeteoNumbers", "opendata-plugins");
        assertUniqueSourceOwner(root, "OfgemDisplayDifference", "opendata-plugins");
        assertUniqueSourceOwner(root, "NesoCsv", "opendata-plugins");
    }

    /**
     * Returns the four production source owners.
     *
     * @return supported Maven module names
     */
    private static List<String> productionModules() {
        return List.of("opendata-api", "opendata-core", "opendata-plugins", "opendata-launcher");
    }

    /**
     * Checks that a named shared or provider-specific source has exactly one owner.
     *
     * @param root repository root
     * @param name Java compilation-unit name without extension
     * @param owner expected module
     * @throws IOException if source directories cannot be read
     */
    private static void assertUniqueSourceOwner(Path root, String name, String owner) throws IOException {
        var owners = new java.util.ArrayList<String>();
        for (var module : productionModules()) {
            try (var files = Files.walk(root.resolve(module + "/src/main/java"))) {
                files.filter(path -> path.getFileName().toString().equals(name + ".java"))
                        .forEach(path -> owners.add(module));
            }
        }
        assertEquals(List.of(owner), owners, "Unexpected source ownership: " + name);
    }

    /**
     * Rejects imports matching a provider implementation package pattern.
     *
     * @param sourceRoot module Java source directory
     * @param forbiddenPattern forbidden Java import
     * @throws IOException when a source cannot be read
     */
    private static void checkMatchingImports(Path sourceRoot, Pattern forbiddenPattern) throws IOException {
        try (var sources = Files.walk(sourceRoot)) {
            for (var source : sources.filter(file -> file.toString().endsWith(".java")).toList()) {
                for (var line : Files.readAllLines(source)) {
                    assertFalse(forbiddenPattern.matcher(line.stripLeading()).find(),
                            () -> source + " illegally imports provider implementation: " + line);
                }
            }
        }
    }

    /**
     * Checks internal Maven dependencies for forbidden module identifiers.
     *
     * @param pom POM file to inspect
     * @param allowed permitted internal Maven artifacts
     * @param testOnly extra internal artifacts allowed only in test scope
     * @throws IOException when the POM cannot be read
     */
    private static void checkPom(Path pom, Set<String> allowed, Set<String> testOnly) throws IOException {
        var matcher = DEPENDENCY.matcher(Files.readString(pom));
        while (matcher.find()) {
            var dependency = matcher.group(1);
            var testScoped = TEST_SCOPE.matcher(matcher.group(2)).find();
            assertTrue(allowed.contains(dependency) || (testScoped && testOnly.contains(dependency)),
                    pom + " declares forbidden dependency " + dependency);
        }
    }

    /**
     * Checks Java source imports for illegal source dependencies.
     *
     * @param sourceRoot source directory
     * @param forbiddenPrefixes forbidden import prefixes
     * @throws IOException when source files cannot be read
     */
    private static void checkImports(Path sourceRoot, String... forbiddenPrefixes) throws IOException {
        try (var files = Files.walk(sourceRoot)) {
            for (var path : files.filter(file -> file.toString().endsWith(".java")).toList()) {
                for (var line : Files.readAllLines(path)) {
                    var trimmed = line.stripLeading().replaceFirst("^import\\s+static\\s+", "import ");
                    for (var prefix : forbiddenPrefixes) {
                        assertFalse(trimmed.startsWith(prefix),
                                path + " imports forbidden package: " + trimmed);
                    }
                }
            }
        }
    }

    /**
     * Finds the reactor root from an IDE or the Maven Core project directory.
     *
     * @return project root containing all Maven modules
     */
    private static Path repositoryRoot() {
        var current = Path.of("").toAbsolutePath().normalize();
        while (current != null && !Files.isRegularFile(current.resolve("opendata-api/pom.xml"))) {
            current = current.getParent();
        }
        assertNotNull(current, "OpenData multi-module repository root was not found");
        return current;
    }
}
