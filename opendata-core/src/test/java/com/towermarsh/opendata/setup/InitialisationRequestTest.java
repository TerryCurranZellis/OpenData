/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.setup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * Validates first-run request input and safe SQL Server JDBC construction.
 *
 * @author Terry Curran
 * @since 4.0.0
 * @version 4.4.0
 */
class InitialisationRequestTest {

    /**
     * Ensures the application URL targets the selected database only.
     */
    @Test
    void buildsValidatedJdbcUrl() {
        var request = request("testserver", "OpenData");
        assertEquals("jdbc:sqlserver://testserver:1433;databaseName=OpenData;encrypt=true;"
                + "trustServerCertificate=false;loginTimeout=15", request.jdbcUrl(request.database()));
    }

    /**
     * Rejects SQL identifiers and JDBC host strings that could alter SQL.
     */
    @Test
    void rejectsUnsafeIdentifiersAndHostValues() {
        assertThrows(IllegalArgumentException.class, () -> request("localhost;encrypt=false", "OpenData"));
        assertThrows(IllegalArgumentException.class, () -> request("localhost", "OpenData];DROP"));
    }

    /**
     * Rejects invalid port and empty secret values.
     */
    @Test
    void rejectsInvalidPortAndMissingPassword() {
        assertThrows(IllegalArgumentException.class,
                () -> new InitialisationRequest("localhost", 0, "OpenData", "sa", "admin",
                        "OpenData", "application", Path.of("key"), false));
        assertThrows(IllegalArgumentException.class,
                () -> new InitialisationRequest("localhost", 1433, "OpenData", "sa", "",
                        "OpenData", "application", Path.of("key"), false));
    }

    /**
     * Preserves significant whitespace in both SQL Server passwords.
     */
    @Test
    void preservesLeadingAndTrailingPasswordWhitespace() {
        var request = new InitialisationRequest("localhost", 1433,
                "OpenData", "sa", " admin pass ", "OpenData", " app pass ",
                Path.of("key"), false);
        assertEquals(" admin pass ", request.administratorPassword());
        assertEquals(" app pass ", request.applicationPassword());
    }

    /**
     * A string consisting only of whitespace is not a valid password.
     */
    @Test
    void rejectsWhitespaceOnlyPasswords() {
        assertThrows(IllegalArgumentException.class,
                () -> new InitialisationRequest("localhost", 1433,
                        "OpenData", "sa", "   ", "OpenData", "app",
                        Path.of("key"), false));
        assertThrows(IllegalArgumentException.class,
                () -> new InitialisationRequest("localhost", 1433,
                        "OpenData", "sa", "admin", "OpenData", "   ",
                        Path.of("key"), false));
    }

    /**
     * Creates a representative valid request.
     */
    private static InitialisationRequest request(String server, String database) {
        return new InitialisationRequest(server, 1433, database, "sa", "admin",
                "OpenData", "application", Path.of("config/keys/key"), false);
    }

    /**
     * Preserves the setup-specific leading-letter and length restrictions.
     */
    @Test
    void preservesSetupIdentifierPolicy() {
        assertEquals("OpenData", request("localhost", "\u2003OpenData\u2003").database());
        assertEquals("A".repeat(128), request("localhost", "A".repeat(128)).database());
        assertThrows(IllegalArgumentException.class, () -> request("localhost", "_OpenData"));
        assertThrows(IllegalArgumentException.class, () -> request("localhost", "A".repeat(129)));
    }
}
