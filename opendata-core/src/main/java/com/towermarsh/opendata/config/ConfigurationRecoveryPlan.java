/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import java.util.List;
import java.util.Objects;

/**
 * Opaque recovery preview. Raw configuration is retained inside Core only.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.6.0
 */
public final class ConfigurationRecoveryPlan {

    /**
     * Captured destination snapshot used for conflict checking.
     */
    private final ConfigurationDatabaseSnapshot before;
    /**
     * Validated proposed destination snapshot.
     */
    private final ConfigurationDatabaseSnapshot after;
    /**
     * Identifier of the proposed recovery operation.
     */
    private final String operation;
    /**
     * Immutable preview containing safe report lines without property values.
     */
    private final List<String> report;

    /**
     * Binds a validated recovery proposal to its captured destination.
     *
     * @param before original destination
     * @param after proposed destination
     * @param operation operation identifier
     * @param report safe report lines
     */
    ConfigurationRecoveryPlan(ConfigurationDatabaseSnapshot before, ConfigurationDatabaseSnapshot after,
            String operation, List<String> report) {
        this.before = Objects.requireNonNull(before);
        this.after = Objects.requireNonNull(after);
        this.operation = Objects.requireNonNull(operation);
        this.report = List.copyOf(report);
    }

    /**
     * Returns a preview containing keys and version information, never values.
     *
     * @return immutable report
     */
    public List<String> report() {
        return report;
    }

    /**
     * Determines whether persistence is necessary.
     *
     * @return true if the destination would change
     */
    public boolean hasChanges() {
        return !before.equals(after);
    }

    /**
     * Returns the captured destination for conflict checking.
     *
     * @return captured destination baseline
     */
    ConfigurationDatabaseSnapshot before() {
        return before;
    }

    /**
     * Returns the intended configuration state after recovery.
     *
     * @return validated proposed destination
     */
    ConfigurationDatabaseSnapshot after() {
        return after;
    }

    /**
     * Identifies the recovery operation represented by this plan.
     *
     * @return operation identifier for revalidation and backup naming
     */
    String operation() {
        return operation;
    }
}
