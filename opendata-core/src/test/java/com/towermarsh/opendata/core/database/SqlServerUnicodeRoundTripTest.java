/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.database;

import java.nio.charset.StandardCharsets;
import java.sql.DriverManager;
import java.util.List;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Opt-in real Microsoft JDBC Unicode storage probe. Uses only a batch-local
 * table variable, no application data, schema changes or persistent fixtures.
 * Connection settings are supplied locally through environment variables.
 *
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
@EnabledIfEnvironmentVariable(named = "OPENDATA_TEST_JDBC_URL", matches = ".+")
class SqlServerUnicodeRoundTripTest {

    /**
     * Verifies explicit national parameters and reads, including long values,
     * supplementary text, empty strings, nulls and unchanged ASCII identifiers.
     * Exercises both driver string-parameter policies without changing the
     * application's configured connection string.
     *
     * @throws Exception if the driver or database rejects the probe
     */
    @Test
    void preservesUnicodeWithBothDriverPolicies() throws Exception {
        var url = System.getenv("OPENDATA_TEST_JDBC_URL");
        // Do not permit a URL option to override the two tested settings.
        assertTrue(!url.toLowerCase(java.util.Locale.ROOT).contains("sendstringparametersasunicode"),
                "Omit sendStringParametersAsUnicode from the test URL");
        for (var flag : List.of("true", "false")) {
            var properties = new Properties();
            properties.setProperty("sendStringParametersAsUnicode", flag);
            var user = System.getenv("OPENDATA_TEST_JDBC_USER");
            var password = System.getenv("OPENDATA_TEST_JDBC_PASSWORD");
            if (user != null) {
                properties.setProperty("user", user);
            }
            if (password != null) {
                properties.setProperty("password", password);
            }
            try (var connection = DriverManager.getConnection(url, properties);
                    var statement = connection.prepareStatement("""
                        SET NOCOUNT ON;
                        DECLARE @probe TABLE (
                            bounded_value nvarchar(200) COLLATE DATABASE_DEFAULT,
                            large_value nvarchar(max) COLLATE DATABASE_DEFAULT,
                            nullable_value nvarchar(100) COLLATE DATABASE_DEFAULT,
                            empty_value nvarchar(100) COLLATE DATABASE_DEFAULT,
                            code varchar(100) COLLATE DATABASE_DEFAULT
                        );
                        INSERT @probe VALUES (?, ?, ?, ?, ?);
                        SELECT bounded_value, large_value, nullable_value, empty_value, code,
                               CONVERT(varbinary(max), bounded_value), DATALENGTH(large_value)
                        FROM @probe;
                        """)) {
                var sample = "Llŷn café cafe\u0301 中文 Ελληνικά \uD83D\uDE80 £€ a\uFEFFb ";
                var longValue = sample.repeat(300);
                statement.setNString(1, sample);
                statement.setNString(2, longValue);
                statement.setNString(3, null);
                statement.setNString(4, "");
                statement.setString(5, "MPAN_001");
                try (var rows = statement.executeQuery()) {
                    assertTrue(rows.next());
                    assertEquals(sample, rows.getNString(1));
                    assertEquals(longValue, rows.getNString(2));
                    assertNull(rows.getNString(3));
                    assertEquals("", rows.getNString(4));
                    assertEquals("MPAN_001", rows.getString(5));
                    assertArrayEquals(sample.getBytes(StandardCharsets.UTF_16LE), rows.getBytes(6));
                    assertEquals(longValue.length() * 2L, rows.getLong(7));
                }
            }
        }
    }
}
