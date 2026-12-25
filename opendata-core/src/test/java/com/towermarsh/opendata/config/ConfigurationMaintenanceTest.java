/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.core.plugin.ClasspathPluginRegistry;
import com.towermarsh.opendata.core.plugin.PluginRegistryException;
import com.towermarsh.opendata.setup.InitialisationRequest;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regression checks for shared maintenance conventions and credential safety.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.6.0
 */
class ConfigurationMaintenanceTest {

    /** Isolated temporary directory for configuration maintenance and backup paths. */
    @TempDir
    Path directory;

    /**
     * Automatic destinations are unique, adjacent to the bootstrap and not
     * created eagerly.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void allocatesUniqueBackupDestinations() {
        var bootstrap = directory.resolve("application.properties");
        var first = ConfigurationMaintenance.backupTarget(bootstrap, "registration-before");
        var second = ConfigurationMaintenance.backupTarget(bootstrap, "registration-before");
        assertEquals(directory.resolve("backups"), first.getParent());
        assertTrue(first.getFileName().toString().startsWith("opendata-registration-before-"));
        assertNotEquals(first, second);
        assertFalse(Files.exists(first));
        assertThrows(IllegalArgumentException.class,
                () -> ConfigurationMaintenance.backupTarget(bootstrap, "../escape"));
    }

    /**
     * External-only installations may list an empty catalogue, while explicit
     * named lookup and a strict registry still reject missing definitions.
     *
     * @throws Exception on class loader close failure
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void supportsExternalOnlyCatalogue() throws Exception {
        try (var loader = new URLClassLoader(new URL[0], null)) {
            var resolver = new PluginRegistrationResolver(loader);
            assertTrue(resolver.packagedPlugins().isEmpty());
            assertTrue(resolver.resolveAllPackaged().isEmpty());
            assertThrows(PluginRegistryException.class, () -> resolver.resolvePackaged(List.of("ofgem")));
            assertThrows(PluginRegistryException.class, () -> new ClasspathPluginRegistry(loader));
        }
    }

    /**
     * Diagnostic representations must never disclose passwords or connection
     * details.
     */
    @Test
    void redactsCredentialBearingRecords() {
        var bootstrap = new ApplicationBootstrapProperties("4.5.0",
                "jdbc:sqlserver://private-server", "private-login", "private-password", true);
        var request = new InitialisationRequest("localhost", 1433, "OpenData",
                "admin", "private-admin", "OpenData", "private-password", directory.resolve("key"), false);
        assertFalse(bootstrap.toString().contains("private-"));
        assertFalse(bootstrap.toDatabasePoolConfiguration().toString().contains("private-"));
        assertFalse(request.toString().contains("private-"));
    }

    /**
     * Shared masking handles declared sensitivity and common credential
     * markers.
     */
    @Test
    void protectsDiagnosticValues() {
        var properties = Map.of("property.custom.value", "private-value",
                "property.custom.sensitive", "true", "property.location-name.value", "{aes}ciphertext",
                "property.account-number.value", "123456", "property.timezone.value", "Europe/London");
        assertTrue(ConfigurationValueProtection.shouldMask("property.custom.value", properties));
        assertTrue(ConfigurationValueProtection.shouldMask("property.location-name.value", properties));
        assertTrue(ConfigurationValueProtection.shouldMask("property.account-number.value", properties));
        assertFalse(ConfigurationValueProtection.shouldMask("property.timezone.value", properties));
    }
}
