/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.config.model.HttpTimeoutProperty;
import com.towermarsh.opendata.config.model.PluginDirectoryProperty;
import com.towermarsh.opendata.foundation.HttpRetryPolicy;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Conservative allowlist for ordinary operational edits. Credentials, identity,
 * endpoint settings, metadata and arbitrary SQL identifiers are excluded.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.6.0
 */
final class ConfigurationEditPolicy {

    /**
     * Allowlist of application property keys eligible for ordinary editing.
     */
    private static final Set<String> APPLICATION
            = Set.of(
                    "database.pool.max-total", "database.pool.max-idle", "database.pool.min-idle",
                    "database.pool.max-wait-seconds", "execution.max-parallel-plugins",
                    "execution.shutdown-timeout-seconds", "logging.directory",
                    "logging.file-limit-bytes", "logging.file-count", "logging.append");

    /**
     * Allowlist of plugin property names eligible for ordinary editing.
     */
    private static final Set<String> PLUGIN
            = Set.of(
                    "start-date", "end-date", HttpTimeoutProperty.CONNECT_TIMEOUT.key(),
                    HttpTimeoutProperty.REQUEST_TIMEOUT.key(),
                    HttpRetryPolicy.MAX_ATTEMPTS_KEY, HttpRetryPolicy.INITIAL_DELAY_KEY, "location-key",
                    "location-name", "latitude", "longitude", "timezone", "default-start-days-ago",
                    "include-current-date", "database.batch-size", "database.lock-timeout-seconds",
                    "download.output-filename", "download.follow-redirects", "archive.original-file",
                    "excel.sheet-selection", "excel.evaluate-formulas", "download.working-directory",
                    PluginDirectoryProperty.INPUT.key(), PluginDirectoryProperty.WORKING.key(),
                    PluginDirectoryProperty.ARCHIVE.key());

    /**
     * Rejects encryption markers and common embedded credential patterns.
     * Ordinary editing is not a secure credential entry workflow.
     *
     * @param value candidate value
     * @return true if no prohibited marker is present
     */
    static boolean safeValue(String value) {
        return value != null && !ConfigurationValueProtection.containsSecretMarker(value);
    }

    /**
     * Captured installation configuration against which edits are evaluated.
     */
    private final ConfigurationDatabaseSnapshot baseline;
    /**
     * Immutable packaged definitions for plugin scopes present in the baseline.
     */
    private final Map<String, PluginRegistration> releases;

    /**
     * Resolves the packaged catalogue only for captured plugin scopes.
     *
     * @param baseline captured configuration
     */
    ConfigurationEditPolicy(ConfigurationDatabaseSnapshot baseline) {
        this.baseline = baseline;
        var packaged = new LinkedHashMap<String, PluginRegistration>();
        if (!baseline.plugins().isEmpty()) {
            var catalogue = new ConfigurationCatalogue();
            for (var descriptor : catalogue.plugins()) {
                if (baseline.plugins().containsKey(descriptor.id())) {
                    packaged.put(descriptor.id(), catalogue.plugin(descriptor.id()));
                }
            }
        }
        releases = Map.copyOf(packaged);
    }

    /**
     * Determines whether an installed property is supported for ordinary
     * editing.
     *
     * @param scope selected configuration scope
     * @param key flattened property key
     * @return true for eligible, non-sensitive, current-version installed
     * values
     */
    boolean canEdit(String scope, String key) {
        if ("application".equals(scope)) {
            var value = baseline.application().get(key);
            return baseline.applicationIncluded() && APPLICATION.contains(key)
                    && value != null && !value.encrypted() && safeValue(value.value());
        }
        if (!scope.startsWith("plugin:") || !key.startsWith("property.") || !key.endsWith(".value")
                || key.length() <= 15 || !PLUGIN.contains(key.substring(9, key.length() - 6))) {
            return false;
        }
        var id = scope.substring(7);
        var state = baseline.plugins().get(id);
        var release = releases.get(id);
        if (state == null || release == null) {
            return false;
        }
        var raw = state.properties();
        var defaults = release.properties();
        var prefix = key.substring(0, key.length() - 6);
        return state.descriptor().configurationVersion() == release.descriptor().configurationVersion()
                && state.descriptor().implementationClass().equals(release.descriptor().implementationClass())
                && state.descriptor().implementationClass().equals(raw.get("plugin.implementation-class"))
                && id.equals(raw.get("plugin.id"))
                && Integer.toString(state.descriptor().configurationVersion()).equals(raw.get("plugin.configuration-version"))
                && defaults.containsKey(key) && raw.containsKey(key)
                && defaults.containsKey(prefix + ".type")
                && defaults.get(prefix + ".type").equalsIgnoreCase(raw.get(prefix + ".type"))
                && !"true".equalsIgnoreCase(raw.get(prefix + ".sensitive"))
                && !"true".equalsIgnoreCase(defaults.get(prefix + ".sensitive"))
                && safeValue(raw.get(key)) && safeValue(defaults.get(key));
    }

    /**
     * Resolves the declared input type for an eligible key.
     *
     * @param scope selected configuration scope
     * @param key flattened property key
     * @return declared type or empty for an unsupported property
     */
    String type(String scope, String key) {
        if (!canEdit(scope, key)) {
            return "";
        }
        if ("application".equals(scope)) {
            return switch (key) {
                case "logging.directory" ->
                    "PATH";
                case "logging.append" ->
                    "BOOLEAN";
                default ->
                    "INTEGER";
            };
        }
        return releases.get(scope.substring(7)).properties()
                .get(key.substring(0, key.length() - 6) + ".type");
    }

    /**
     * Returns the captured value for an eligible key.
     *
     * @param scope selected scope
     * @param key property key
     * @return original value, or null for an ineligible key
     */
    String original(String scope, String key) {
        if (!canEdit(scope, key)) {
            return null;
        }
        if ("application".equals(scope)) {
            return baseline.application().get(key).value();
        }
        return baseline.plugins().get(scope.substring(7)).properties().get(key);
    }

}
