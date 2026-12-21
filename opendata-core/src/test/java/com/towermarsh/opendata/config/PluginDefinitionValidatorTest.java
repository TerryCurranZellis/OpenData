/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.config.model.AuthenticationType;
import com.towermarsh.opendata.config.model.CredentialLocation;
import com.towermarsh.opendata.config.model.CredentialReference;
import com.towermarsh.opendata.config.model.DatasetFormat;
import com.towermarsh.opendata.config.model.DownloadStrategyType;
import com.towermarsh.opendata.config.model.EndpointType;
import com.towermarsh.opendata.config.model.HttpMethod;
import com.towermarsh.opendata.config.model.PluginDefinition;
import com.towermarsh.opendata.config.model.PluginEndpointDefinition;
import com.towermarsh.opendata.exception.ConfigurationException;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests structural validation independently of provider configuration.
 *
 * @author Terry Curran
 * @since 4.5.1
 * @version 4.5.1
 */
class PluginDefinitionValidatorTest {

    /**
     * Checks case-independent endpoint uniqueness even in a Turkish default
     * locale.
     */
    @Test
    @ResourceLock("java.util.Locale.default")
    void rejectsDuplicateEndpointsRegardlessOfLocale() {
        var original = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            var definition = definition(List.of(endpoint("INLET", Optional.empty(), DownloadStrategyType.DIRECT_HTTP),
                    endpoint("inlet", Optional.empty(), DownloadStrategyType.DIRECT_HTTP)), Map.of());
            var failure = assertThrows(ConfigurationException.class, () -> new PluginDefinitionValidator().validate(definition));
            assertEquals("Duplicate endpoint name: inlet", failure.getMessage());
        } finally {
            Locale.setDefault(original);
        }
    }

    /**
     * Checks credential lookup uses the same canonical case as configuration
     * loading.
     */
    @Test
    @ResourceLock("java.util.Locale.default")
    void resolvesCredentialRegardlessOfLocale() {
        var original = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            var credential = new CredentialReference("inlet", AuthenticationType.API_KEY,
                    "environment", "TEST_KEY", CredentialLocation.HEADER, "X-Api-Key");
            var definition = definition(List.of(endpoint("source", Optional.of("INLET"),
                    DownloadStrategyType.DIRECT_HTTP)), Map.of("inlet", credential));
            assertDoesNotThrow(() -> new PluginDefinitionValidator().validate(definition));
        } finally {
            Locale.setDefault(original);
        }
    }

    /**
     * Ensures HTML discovery still requires its selection rules.
     */
    @Test
    void rejectsMissingDiscoveryRules() {
        var definition = definition(List.of(endpoint("source", Optional.empty(),
                DownloadStrategyType.HTML_LINK_DISCOVERY)), Map.of());
        var failure = assertThrows(ConfigurationException.class, () -> new PluginDefinitionValidator().validate(definition));
        assertEquals("Endpoint 'source' requires link-discovery rules.", failure.getMessage());
    }

    /**
     * Builds a minimal source endpoint without link-discovery rules.
     *
     * @param name endpoint name
     * @param credential optional credential reference
     * @param strategy download strategy
     * @return endpoint fixture
     */
    private static PluginEndpointDefinition endpoint(String name, Optional<String> credential, DownloadStrategyType strategy) {
        return new PluginEndpointDefinition(name, EndpointType.FILE, URI.create("https://example.invalid/data.csv"),
                HttpMethod.GET, DatasetFormat.CSV, strategy, true, 1, credential, Map.of(), Map.of(), Optional.empty());
    }

    /**
     * Builds a definition containing the supplied endpoint and credential
     * fixtures.
     *
     * @param endpoints endpoints to validate
     * @param credentials canonical credential lookup
     * @return definition fixture
     */
    private static PluginDefinition definition(List<PluginEndpointDefinition> endpoints,
            Map<String, CredentialReference> credentials) {
        return new PluginDefinition("sample", "Sample", "", "example.SamplePlugin", true, 1,
                "sample-data", endpoints, Map.of(), credentials);
    }
}
