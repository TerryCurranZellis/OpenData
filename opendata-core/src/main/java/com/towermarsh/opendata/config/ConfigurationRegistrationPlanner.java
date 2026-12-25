/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Plans insert-only application seeding and new plugin registration. Existing
 * configuration, including intentionally empty values, is authoritative.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
final class ConfigurationRegistrationPlanner {

    /**
     * Plans a complete additive registration against the captured database.
     *
     * @param before captured installation
     * @param bootstrap resolved connection settings
     * @param registrations validated requested definitions
     * @param cipher installation cipher, including an explicit setup key
     * @param seedApplication whether application defaults must be seeded
     * @return proposed snapshot with no existing values replaced
     */
    static ConfigurationDatabaseSnapshot plan(ConfigurationDatabaseSnapshot before,
            ApplicationBootstrapProperties bootstrap, List<PluginRegistration> registrations,
            ConfigurationPasswordCipher cipher, boolean seedApplication) {
        var application = new LinkedHashMap<>(before.application());
        if (seedApplication) {
            seed(application, bootstrap, cipher);
        }
        var plugins = new LinkedHashMap<>(before.plugins());
        var requested = new HashSet<String>();
        for (var registration : registrations) {
            var descriptor = registration.descriptor();
            var id = descriptor.id();
            if (!requested.add(id)) {
                throw new ConfigurationException("Duplicate requested plugin: " + id);
            }
            var existing = plugins.get(id);
            if (existing != null) {
                if (!existing.descriptor().implementationClass().equals(descriptor.implementationClass())) {
                    throw new ConfigurationException("Registered plugin implementation differs: " + id
                            + ". Use a dedicated migration workflow.");
                }
                continue;
            }
            var properties = new LinkedHashMap<>(registration.properties());
            properties.put("plugin.enabled", Boolean.toString(descriptor.enabled()));
            if (!id.equals(properties.get("plugin.id"))
                    || !descriptor.implementationClass().equals(properties.get("plugin.implementation-class"))
                    || !Integer.toString(descriptor.configurationVersion()).equals(
                            properties.getOrDefault("plugin.configuration-version", "1"))) {
                throw new ConfigurationException("New plugin definition disagrees with registry metadata: " + id);
            }
            properties.put("plugin.configuration-version", Integer.toString(descriptor.configurationVersion()));
            var definition = new PropertiesPluginDefinitionLoader().parse(properties);
            new PluginDefinitionValidator().validate(definition);
            plugins.put(id, new ConfigurationDatabaseSnapshot.PluginState(descriptor, properties));
        }
        return new ConfigurationDatabaseSnapshot(before.server(), before.database(), true, true, application, plugins);
    }

    /**
     * Selects a recoverable pre-change scope, excluding an unseeded application
     * table. A completely empty installation has no configuration to back up.
     *
     * @param before full captured installation
     * @return recoverable snapshot, or empty if there are no stored values
     */
    static java.util.Optional<ConfigurationDatabaseSnapshot> backupScope(ConfigurationDatabaseSnapshot before) {
        if (!before.application().isEmpty()) {
            return java.util.Optional.of(before);
        }
        if (!before.plugins().isEmpty()) {
            return java.util.Optional.of(new ConfigurationDatabaseSnapshot(before.server(), before.database(),
                    false, true, Map.of(), before.plugins()));
        }
        return java.util.Optional.empty();
    }

    /**
     * Seeds missing operational defaults and installation identity. Existing
     * connection credentials must match before completing or switching setup;
     * neither an existing SQL password nor an encryption flag is replaced.
     *
     * @param application mutable copy of stored application properties
     * @param bootstrap requested installation connection
     * @param cipher explicit installation cipher
     */
    private static void seed(Map<String, ConfigurationDatabaseSnapshot.StoredProperty> application,
            ApplicationBootstrapProperties bootstrap, ConfigurationPasswordCipher cipher) {
        requireMatch(application, "database.url", bootstrap.databaseUrl());
        requireMatch(application, "database.user", bootstrap.databaseUser());
        requireMatch(application, "application.use-database-properties", "true");
        var password = application.get("database.password");
        if (password != null) {
            if (!password.encrypted() || !cipher.isEncrypted(password.value())
                    || !Objects.equals(cipher.decrypt(password.value()), bootstrap.databasePassword())) {
                throw new ConfigurationException("Existing database credential or AES key differs; manual recovery is required.");
            }
        } else {
            var encrypted = cipher.encrypt(bootstrap.databasePassword());
            if (!cipher.isEncrypted(encrypted)
                    || !Objects.equals(cipher.decrypt(encrypted), bootstrap.databasePassword())) {
                throw new ConfigurationException("An encrypted application password is required.");
            }
            application.put("database.password", new ConfigurationDatabaseSnapshot.StoredProperty(encrypted, true));
        }
        new ConfigurationCatalogue().applicationDefaults().forEach((key, value)
                -> application.putIfAbsent(key, new ConfigurationDatabaseSnapshot.StoredProperty(value, false)));
        bootstrap.withUseDatabaseProperties(true).toFileValues(application.get("database.password").value())
                .forEach((key, value) -> application.putIfAbsent(key,
                        new ConfigurationDatabaseSnapshot.StoredProperty(value, false)));
        var values = new LinkedHashMap<String, String>();
        application.forEach((key, value) -> values.put(key, value.value()));
        // The new key may not yet be discoverable via the deployment file.
        // Validate using the already authenticated password, never log it.
        values.put("database.password", bootstrap.databasePassword());
        ConfigurationSynchronisationPlanner.validateApplication(values);
    }

    /**
     * Refuses a conflicting existing bootstrap identity or configuration mode.
     *
     * @param application installed properties
     * @param key identity property
     * @param expected required value
     */
    private static void requireMatch(Map<String, ConfigurationDatabaseSnapshot.StoredProperty> application,
            String key, String expected) {
        var value = application.get(key);
        if (value != null && (value.encrypted() || !expected.equals(value.value()))) {
            throw new ConfigurationException("Existing installation setting differs: " + key
                    + ". Manual recovery is required.");
        }
    }

    /**
     * Prevents instantiation of the pure planning utility.
     */
    private ConfigurationRegistrationPlanner() {
    }
}
