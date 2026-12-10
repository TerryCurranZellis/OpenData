/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.core.database.SQLServerResource;
import com.towermarsh.opendata.database.DatabaseResourceManager;
import com.towermarsh.opendata.exception.ConfigurationException;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Validates ordinary GUI edits and applies only explicitly changed existing
 * values with an authenticated pre-change backup and stale-state detection.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
public final class ConfigurationEditService {

    /**
     * Captures an editing baseline through the existing configuration pool.
     *
     * @param database borrowed resource manager
     * @param application include SQL-backed application settings
     * @return opaque editing session
     * @throws IOException on snapshot failure
     */
    public ConfigurationEditSession capture(DatabaseResourceManager database,
            boolean application) throws IOException {
        return new ConfigurationEditSession(new JdbcConfigurationSnapshotStore(database)
                .capture(application, List.of(), true));
    }

    /**
     * Validates and commits pending edits for one scope. Missing and protected
     * properties must be handled by their dedicated workflows.
     *
     * @param session captured editing session
     * @param scope application or plugin-prefixed identifier
     * @param pending pending values
     * @return verified backup directory or empty for unchanged values
     * @throws IOException on backup or database failure
     */
    public Optional<Path> apply(ConfigurationEditSession session, String scope,
            Map<String, String> pending) throws IOException {
        var expected = session.scope(scope);
        if (expected == null) {
            throw new ConfigurationException("Select an editable configuration scope.");
        }
        var changes = validate(session, scope, pending);
        if (changes.isEmpty()) {
            return Optional.empty();
        }
        var cipher = new AesConfigurationPasswordCipher();
        var loader = new ApplicationBootstrapPropertiesLoader(cipher);
        if (loader.initialisationRequested()) {
            throw new ConfigurationException("Complete initial setup before editing configuration.");
        }
        var bootstrap = loader.load(Map.of());
        if (expected.applicationIncluded() && !bootstrap.useDatabaseProperties()) {
            throw new ConfigurationException("Application edits require database-backed settings.");
        }
        var codec = new ConfigurationBackupFile(cipher);
        var target = Path.of("config", "backups", "opendata-edit-"
                + Instant.now().toEpochMilli() + "-" + UUID.randomUUID());
        try (var database = SQLServerResource.initialise(bootstrap.toDatabasePoolConfiguration())) {
            var backup = codec.write(target, expected);
            new JdbcConfigurationSnapshotStore(database).applyEdits(expected, scope, changes, backup, codec);
            return Optional.of(backup);
        }
    }

    /**
     * Validates the complete proposed scope, including coupled settings. Does
     * not apply synchronisation, add missing properties or change versions.
     *
     * @param session captured editing baseline
     * @param scope selected scope
     * @param pending proposed replacement values
     * @return immutable changed values only
     */
    static Map<String, String> validate(ConfigurationEditSession session, String scope,
            Map<String, String> pending) {
        var expected = session.scope(scope);
        if (expected == null) {
            throw new ConfigurationException("Select an editable configuration scope.");
        }
        var changes = new LinkedHashMap<String, String>();
        pending.forEach((key, value) -> {
            if (!session.policy().canEdit(scope, key) || !ConfigurationEditPolicy.safeValue(value)) {
                throw new ConfigurationException("Property is not eligible for ordinary editing: " + key);
            }
            var normalised = value.trim();
            if (normalised.isEmpty() && !"property.end-date.value".equals(key)) {
                throw new ConfigurationException("Enter a nonblank value for " + key);
            }
            if (!normalised.equals(session.policy().original(scope, key))) {
                changes.put(key, normalised);
            }
        });
        if (changes.isEmpty()) {
            return Map.of();
        }
        if (expected.applicationIncluded()) {
            var values = new LinkedHashMap<String, String>();
            expected.application().forEach((key, value) -> values.put(key, value.value()));
            values.putAll(changes);
            ConfigurationSynchronisationPlanner.validateApplication(values);
        } else {
            var state = expected.plugins().values().iterator().next();
            var values = new LinkedHashMap<>(state.properties());
            values.putAll(changes);
            try {
                var definition = new PropertiesPluginDefinitionLoader().parse(values);
                new PluginDefinitionValidator().validate(definition);
                ConfigurationSynchronisationPlanner.validateProvider(state.descriptor(), definition);
            } catch (ReflectiveOperationException | RuntimeException exception) {
                throw new ConfigurationException("Proposed plugin values failed validation; review property types and limits.");
            }
        }
        return Map.copyOf(changes);
    }
}
