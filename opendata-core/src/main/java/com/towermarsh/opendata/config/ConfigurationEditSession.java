/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import java.util.Map;
import java.util.Objects;

/**
 * Opaque captured configuration baseline for an editing session. Only
 * eligibility checks cross the presentation boundary, never raw snapshots.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
public final class ConfigurationEditSession {

    private final ConfigurationDatabaseSnapshot baseline;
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
     * Checks that a displayed row is eligible and matches the captured
     * original value. Masked or changed rows cannot be staged.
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
