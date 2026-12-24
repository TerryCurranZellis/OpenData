/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests offline, non-secret database identity diagnostics.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
class ConfiguredDatabaseIdentityTest {

    /** Temporary deployment directory for isolated bootstrap tests. */
    @TempDir
    Path directory;

    /**
     * Verifies that the configured target is read without decrypting a password
     * or connecting to SQL Server.
     *
     * @throws IOException if writing the test bootstrap file fails
     */
    @Test
    void readsConfiguredDatabaseWithoutConnecting() throws IOException {
        var file = directory.resolve("application.properties");
        Files.writeString(file, """
                init=false
                database.url=jdbc:sqlserver://unreachable.invalid;databaseName=OpenData_Test;user=secret-user;password=secret
                database.password=not-a-valid-encrypted-password
                """, StandardCharsets.UTF_8);
        assertEquals(new ConfiguredDatabaseIdentity("Microsoft SQL Server", "OpenData_Test"),
                ConfiguredDatabaseIdentity.fromBootstrapFile(file));
    }

    /** Verifies that driver-supported aliases and escaped names are respected. */
    @Test
    void handlesAliasAndEscapedDatabaseName() {
        assertEquals(new ConfiguredDatabaseIdentity("Microsoft SQL Server", "Open;Data"),
                ConfiguredDatabaseIdentity.fromJdbcUrl("jdbc:sqlserver://localhost;DATABASE={Open;Data}"));
    }

    /** Verifies that an unspecified database is not guessed from the pool name. */
    @Test
    void reportsServerDefaultWhenNameIsAbsent() {
        assertEquals(new ConfiguredDatabaseIdentity("Microsoft SQL Server", "Server default (not specified)"),
                ConfiguredDatabaseIdentity.fromJdbcUrl("jdbc:sqlserver://localhost"));
    }

    /** Verifies that an unsupported JDBC URL is never echoed to the dialogue. */
    @Test
    void doesNotEchoUnsupportedUrl() {
        assertEquals(new ConfiguredDatabaseIdentity("Unknown", "Unavailable"),
                ConfiguredDatabaseIdentity.fromJdbcUrl("jdbc:other://secret-host;password=secret"));
    }

    /**
     * Verifies that a missing file or incomplete setup is not reported as a
     * configured deployment.
     *
     * @throws IOException if writing the test bootstrap file fails
     */
    @Test
    void handlesMissingAndUninitialisedBootstrap() throws IOException {
        var file = directory.resolve("application.properties");
        var expected = new ConfiguredDatabaseIdentity("Not configured", "Not configured");
        assertEquals(expected, ConfiguredDatabaseIdentity.fromBootstrapFile(file));
        Files.writeString(file, """
                init=true
                database.url=jdbc:sqlserver://localhost;databaseName=OpenData
                """, StandardCharsets.UTF_8);
        assertEquals(expected, ConfiguredDatabaseIdentity.fromBootstrapFile(file));
    }

    /**
     * Verifies that malformed configuration does not prevent the About dialog
     * from opening.
     *
     * @throws IOException if writing the test bootstrap file fails
     */
    @Test
    void handlesMalformedBootstrap() throws IOException {
        var file = directory.resolve("application.properties");
        Files.writeString(file, "database.url=\\uZZZZ", StandardCharsets.UTF_8);
        assertEquals(new ConfiguredDatabaseIdentity("Unavailable", "Unavailable"),
                ConfiguredDatabaseIdentity.fromBootstrapFile(file));
    }
}
