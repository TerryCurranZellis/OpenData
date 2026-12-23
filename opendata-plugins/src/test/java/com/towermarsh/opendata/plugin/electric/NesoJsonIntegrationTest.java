/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.electric;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import com.towermarsh.opendata.parser.JsonDataParser;
import com.towermarsh.opendata.download.JdkHttpTransport;
import com.towermarsh.opendata.parsing.JsonParserService;
import java.io.IOException;
import java.time.Duration;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/**
 * Verifies real Core JSON parsing with the NESO provider without network access.
 * @author Terry Curran
 * @since 4.5.1
 * @version 4.6.0
 */
class NesoJsonIntegrationTest {

    /** Framework JSON parser used by the NESO integration tests. */
    private final JsonParserService parser = new JsonDataParser();

    /** Verifies CKAN filtering and secure URL resolution are preserved. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void mapsCkanCatalogue() throws IOException {
        var settings = new NesoSettings(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31),
                "https://example.org/api/3/action/package_show", "dataset",
                Duration.ofSeconds(1), Duration.ofSeconds(1));
        var client = new NesoCkanClient(settings, parser, new JdkHttpTransport());
        var resources = client.parseManifest("""
                {"success":true,"result":{"resources":[
                 {"name":"Historic 2025","format":"CSV","url":"http://example.org/data.csv"},
                 {"name":"Other","format":"CSV","url":"/other.csv"},
                 {"name":"Historic JSON","format":"JSON","url":"/other.json"},
                 {"name":"Historic DataStore","format":"CSV","url_type":"datastore",
                  "id":"12345678-1234-1234-1234-123456789abc"}]}}
                """, name -> name.startsWith("Historic"));
        assertEquals(2, resources.size());
        assertEquals("https://example.org/data.csv", resources.get(0).url());
        assertEquals("https://example.org/datastore/dump/12345678-1234-1234-1234-123456789abc", resources.get(1).url());
        assertThrows(IOException.class, () -> client.parseManifest("{\"success\":false}", name -> true));
    }
}
