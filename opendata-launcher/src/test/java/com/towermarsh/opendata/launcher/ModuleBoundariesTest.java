/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.launcher;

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
 * Guards Maven and source boundaries between API, Common, Core and providers.
 *
 * @author Terry Curran
 * @since 4.1.0
 * @version 4.5.1
 */
class ModuleBoundariesTest {

    private static final Pattern DEPENDENCY = Pattern.compile(
            "(?s)<dependency>\\s*<groupId>\\s*(?:com\\.towermarsh|\\$\\{project\\.groupId\\})"
            + "\\s*</groupId>\\s*<artifactId>\\s*(opendata-[^<]+)\\s*</artifactId>");

    /**
     * Verifies that every module's declared Maven dependencies follow the rules.
     *
     * @throws IOException when a project file cannot be read
     */
    @Test
    void mavenDependenciesRespectModuleBoundaries() throws IOException {
        var root = repositoryRoot();
        checkPom(root.resolve("opendata-api/pom.xml"),
                Set.of("opendata-core", "opendata-common", "opendata-launcher"), true);
        checkPom(root.resolve("opendata-common/pom.xml"),
                Set.of("opendata-api", "opendata-core", "opendata-launcher"), true);
        checkPom(root.resolve("opendata-core/pom.xml"),
                Set.of("opendata-common", "opendata-launcher"), true);

        checkPom(root.resolve("opendata-plugins/pom.xml"),
                Set.of("opendata-common", "opendata-core", "opendata-launcher"), false);
    }

    /**
     * Verifies that Core does not require Common through the Java module system.
     *
     * @throws IOException when the module descriptor cannot be read
     */
    @Test
    void coreModuleDescriptorRequiresOnlyApi() throws IOException {
        var descriptor = Files.readString(repositoryRoot().resolve("opendata-core/src/main/java/module-info.java"));
        assertFalse(descriptor.contains("requires com.towermarsh.opendata.common"),
                "Core must not require Common");
    }

    /**
     * Catches forbidden source imports even when Maven dependencies are missing.
     *
     * @throws IOException when a source file cannot be read
     */
    @Test
    void productionSourcesDoNotImportForbiddenModules() throws IOException {
        var root = repositoryRoot();
        checkImports(root.resolve("opendata-api/src/main/java"),
                "import com.towermarsh.opendata.common.",
                "import com.towermarsh.opendata.core.");
        checkImports(root.resolve("opendata-common/src/main/java"),
                "import com.towermarsh.opendata.core.");
        checkImports(root.resolve("opendata-core/src/main/java"),
                "import com.towermarsh.opendata.common.",
                "import com.towermarsh.opendata.util.");
    }

    /** Verifies that shared property validation has a single API owner. */
    @Test
    void pluginPropertyValidationBelongsToApi() {
        var root = repositoryRoot();
        var relative = "src/main/java/com/towermarsh/opendata/validation/PluginPropertyValues.java";
        assertTrue(Files.isRegularFile(root.resolve("opendata-api").resolve(relative)));
        assertFalse(Files.exists(root.resolve("opendata-common").resolve(relative)));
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
        for (var module : List.of("opendata-api", "opendata-common", "opendata-core")) {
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

    /** Prevents the reintroduction of provider-owned JDK HTTP clients or Core transport imports. */
    @Test
    void httpTransportBelongsToCore() throws IOException {
        var root = repositoryRoot();
        for (var module : List.of("opendata-api", "opendata-common", "opendata-plugins")) {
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
        var retired = root.resolve("opendata-common/src/main/java/com/towermarsh/opendata/download/strategy");
        assertFalse(Files.exists(retired.resolve("DirectHttpDownloadStrategy.java")));
        assertFalse(Files.exists(retired.resolve("ResolvedDownload.java")));
        assertFalse(Files.exists(retired.resolve("HtmlLinkResolver.java")));
        assertFalse(Files.exists(retired.resolve("HtmlLinkDiscoveryStrategy.java")));
    }

    /** Verifies prepared JDBC batch execution and typed binders have one API owner. */
    @Test
    void jdbcBatchExecutionBelongsToApi() throws IOException {
        var root = repositoryRoot();
        var api = root.resolve("opendata-api/src/main/java/com/towermarsh/opendata/database");
        var common = root.resolve("opendata-common/src/main/java/com/towermarsh/opendata/common/database/jdbc");
        for (var name : List.of("JdbcBatchExecutor.java", "JdbcStatementBinder.java")) {
            assertTrue(Files.isRegularFile(api.resolve(name)));
            assertFalse(Files.exists(common.resolve(name)));
        }
        for (var module : List.of("opendata-api", "opendata-common", "opendata-core", "opendata-plugins")) {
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

    /** Verifies the relocated query and upsert contracts have one API owner. */
    @Test
    void jdbcQueryHelpersBelongToApi() throws IOException {
        var root = repositoryRoot();
        var api = root.resolve("opendata-api/src/main/java/com/towermarsh/opendata/database");
        var common = root.resolve("opendata-common/src/main/java/com/towermarsh/opendata/common/database/jdbc");
        for (var name : List.of("AbstractJdbcUpsertAdapter", "JdbcUpsertAdapter", "JdbcCompletedFileKeys")) {
            assertTrue(Files.isRegularFile(api.resolve(name + ".java")));
            assertFalse(Files.exists(common.resolve(name + ".java")));
            for (var module : List.of("opendata-common", "opendata-core", "opendata-plugins")) {
                checkImports(root.resolve(module + "/src/main/java"),
                        "import com.towermarsh.opendata.common.database.jdbc." + name + ";");
            }
        }
    }

    /** Verifies SQL script loading, execution and registration have one API owner. */
    @Test
    void sqlScriptExecutionBelongsToApi() throws IOException {
        var root = repositoryRoot();
        var api = root.resolve("opendata-api/src/main/java/com/towermarsh/opendata/database");
        var common = root.resolve("opendata-common/src/main/java/com/towermarsh/opendata/common/database");
        for (var name : List.of("SqlScriptExecutor", "SqlResourcePluginRegistrar")) {
            assertTrue(Files.isRegularFile(api.resolve(name + ".java")));
            assertFalse(Files.exists(common.resolve(name + ".java")));
            for (var module : List.of("opendata-core", "opendata-common", "opendata-plugins")) {
                checkImports(root.resolve(module + "/src/main/java"),
                        "import com.towermarsh.opendata.common.database." + name + ";");
            }
        }
        assertFalse(Files.exists(common.resolve("package-info.java")));
    }

    /** Verifies transaction and persistence infrastructure has a single API owner. */
    @Test
    void jdbcTransactionsBelongToApi() throws IOException {
        var root = repositoryRoot();
        var api = root.resolve("opendata-api/src/main/java/com/towermarsh/opendata/database");
        var common = root.resolve("opendata-common/src/main/java/com/towermarsh/opendata/common/database/jdbc");
        for (var name : List.of("JdbcConnectionCleanup", "JdbcTransaction", "JdbcTransactionTemplate",
                "JdbcTransactions", "JdbcUpsertExecutor", "JdbcUpsertResult", "PersistenceResult")) {
            assertTrue(Files.isRegularFile(api.resolve(name + ".java")));
            assertFalse(Files.exists(common.resolve(name + ".java")));
        }
        assertFalse(Files.exists(common.resolve("package-info.java")));
        for (var module : List.of("opendata-api", "opendata-core", "opendata-common", "opendata-plugins")) {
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

    /** Verifies foundational utilities have a single API owner and Common contains no Java source. */
    @Test
    void foundationalUtilitiesBelongToApi() throws IOException {
        var root = repositoryRoot();
        var api = root.resolve("opendata-api/src/main/java/com/towermarsh/opendata/foundation");
        for (var name : List.of("DateTimeParsers", "FileOperations")) {
            assertTrue(Files.isRegularFile(api.resolve(name + ".java")));
        }
        try (var sources = Files.walk(root.resolve("opendata-common/src/main/java"))) {
            assertFalse(sources.anyMatch(path -> path.toString().endsWith(".java")),
                    "Common must contain no production Java source after P7-C09A");
        }
        for (var module : List.of("opendata-api", "opendata-core", "opendata-plugins")) {
            checkImports(root.resolve(module + "/src/main/java"),
                    "import com.towermarsh.opendata.util.");
        }
    }

    /** Verifies HTML parsing belongs to Core alone. */
    @Test
    void htmlDiscoveryBelongsToCore() throws IOException {
        var root = repositoryRoot();
        for (var module : List.of("opendata-api", "opendata-common", "opendata-plugins")) {
            checkImports(root.resolve(module + "/src/main/java"), "import org.jsoup.",
                    "import com.towermarsh.opendata.discovery.JsoupHtmlLinkDiscoverer;");
        }
    }

    /** Verifies CSV infrastructure has one implementation owner. */
    @Test
    void csvParsingBelongsToCore() throws IOException {
        var root = repositoryRoot();
        var oldPackage = root.resolve("opendata-common/src/main/java/com/towermarsh/opendata/common/csv");
        assertFalse(Files.exists(oldPackage.resolve("CsvRecordReader.java")));
        assertFalse(Files.exists(oldPackage.resolve("CsvFields.java")));
        checkImports(root.resolve("opendata-api/src/main/java"),
                "import org.apache.commons.csv.", "import org.apache.poi.");
        checkImports(root.resolve("opendata-common/src/main/java"),
                "import org.apache.commons.csv.", "import org.apache.poi.");
    }

    /**
     * Enforces the four-package provider structure while preserving shared
     * Electric and Octopus family implementation packages.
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
     * Rejects imports matching a provider implementation package pattern.
     *
     * @param sourceRoot module Java source directory
     * @param forbiddenPattern forbidden Java import
     * @throws IOException when a source cannot be read
     */
    private static void checkMatchingImports( Path sourceRoot, Pattern forbiddenPattern) throws IOException {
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
     * @param forbidden forbidden Maven artifacts
     * @param forbidProviders whether provider implementation dependencies are forbidden
     * @throws IOException when the POM cannot be read
     */
    private static void checkPom( Path pom, Set<String> forbidden, boolean forbidProviders) throws IOException {
        var matcher = DEPENDENCY.matcher(Files.readString(pom));
        while (matcher.find()) {
            var dependency = matcher.group(1);
            assertFalse(forbidden.contains(dependency)
                    || (forbidProviders && (dependency.equals("opendata-plugins") || dependency.startsWith("opendata-plugin-"))),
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
    private static void checkImports( Path sourceRoot, String... forbiddenPrefixes) throws IOException {
        try (var files = Files.walk(sourceRoot)) {
            for (var path : files.filter(file -> file.toString().endsWith(".java")).toList()) {
                for (var line : Files.readAllLines(path)) {
                    var trimmed = line.stripLeading();
                    for (var prefix : forbiddenPrefixes) {
                        assertFalse(trimmed.startsWith(prefix),
                                path + " imports forbidden package: " + trimmed);
                    }
                }
            }
        }
    }

    /**
     * Finds the reactor root from an IDE or the Maven launcher project directory.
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
