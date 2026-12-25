/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Opaque captured configuration baseline for an editing session. Only
 * eligibility checks cross the presentation boundary, never raw snapshots.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.6.0
 */
public final class ConfigurationEditSession {

    /**
     * Captured database snapshot kept private to the edit session.
     */
    private final ConfigurationDatabaseSnapshot baseline;
    /**
     * Eligibility and original-value checks for proposed configuration changes.
     */
    private final ConfigurationEditPolicy policy;

    /**
     * Captures the immutable baseline and release editing policy.
     *
     * @param baseline consistent SQL snapshot
     */
    ConfigurationEditSession(ConfigurationDatabaseSnapshot baseline) {
        this.baseline = Objects.requireNonNull(baseline, "baseline");
        policy = new ConfigurationEditPolicy(baseline);
    }

    /**
     * Returns only the names of SQL application properties marked encrypted.
     * The captured ciphertext and raw encryption flags remain private.
     *
     * @return immutable set of protected property keys
     */
    public Set<String> encryptedApplicationKeys() {
        return baseline.application().entrySet().stream()
                .filter(entry -> entry.getValue().encrypted())
                .map(Map.Entry::getKey)
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Checks that a displayed row is eligible and matches the captured original
     * value. Masked or changed rows cannot be staged.
     *
     * @param scope selected application or plugin scope
     * @param key flattened property key
     * @param displayed displayed stored value
     * @return true if the row may be edited
     */
    public boolean canEdit(String scope, String key, String displayed) {
        return policy.canEdit(scope, key)
                && Objects.equals(policy.original(scope, key), displayed);
    }

    /**
     * Returns the declared type of an eligible property for the input prompt.
     *
     * @param scope selected configuration scope
     * @param key flattened property key
     * @return declared type or empty for an unsupported property
     */
    public String type(String scope, String key) {
        return policy.type(scope, key);
    }

    /**
     * Rejects common credential markers before staging an ordinary GUI value.
     * Complete type and cross-property validation occurs at Apply.
     *
     * @param value candidate non-sensitive value
     * @return true if no prohibited marker is present
     */
    public boolean acceptsOrdinaryValue(String value) {
        return ConfigurationEditPolicy.safeValue(value);
    }

    /**
     * Returns the captured subset for one selected editable scope.
     *
     * @param scope application or plugin-prefixed identifier
     * @return selected baseline, or null for an unsupported scope
     */
    ConfigurationDatabaseSnapshot scope(String scope) {
        if ("application".equals(scope) && baseline.applicationIncluded()) {
            return new ConfigurationDatabaseSnapshot(baseline.server(), baseline.database(),
                    true, false, baseline.application(), Map.of());
        }
        if (scope.startsWith("plugin:")) {
            var id = scope.substring(7);
            var state = baseline.plugins().get(id);
            if (state != null) {
                return new ConfigurationDatabaseSnapshot(baseline.server(), baseline.database(),
                        false, false, Map.of(), Map.of(id, state));
            }
        }
        return null;
    }

    /**
     * Supplies the internal release eligibility policy.
     *
     * @return policy bound to the captured baseline
     */
    ConfigurationEditPolicy policy() {
        return policy;
    }
}
