/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.gui;

import com.towermarsh.opendata.config.ConfigurationEditSession;
import java.util.List;

/**
 * Immutable, display-only configuration snapshot. Values are masked before
 * crossing the gateway boundary; this is not a migration plan or backup.
 *
 * @param sections available configuration scopes
 * @param editSession opaque editing baseline
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
record ConfigurationManagementSnapshot(
        List<Section> sections,
        ConfigurationEditSession editSession) {

    /**
     * Copies sections for immutable display.
     */
    ConfigurationManagementSnapshot {
        sections = List.copyOf(sections);
    }

    /**
     * Configuration scope displayed in the navigation tree.
     *
     * @param id stable scope identity
     * @param name display name
     * @param source source and version summary
     * @param rows safe display rows
     */
    record Section(
            String id,
            String name,
            String source,
            List<Row> rows) {

        /**
         * Copies the rows for immutable navigation.
         */
        Section {
            rows = List.copyOf(rows);
        }

        /**
         * Returns the section name for navigation tree display.
         *
         * @return display name
         */
        @Override
        public String toString() {
            return name;
        }
    }

    /**
     * One display-only comparison row.
     *
     * @param property configuration property key
     * @param current installed value
     * @param defaultValue release value
     * @param type declared type where known
     * @param status comparison status
     * @param description release property description
     */
    record Row(
            String property,
            String current,
            String defaultValue,
            String type,
            String status,
            String description) {

    }
}
