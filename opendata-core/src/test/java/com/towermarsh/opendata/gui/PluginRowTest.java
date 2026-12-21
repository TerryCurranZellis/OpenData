/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.towermarsh.opendata.core.plugin.PluginRunStatus;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Tests conversion from backend table data to JavaFX display values.
 *
 * @author Terry Curran
 * @version 4.4.0
 */
class PluginRowTest {

    /**
     * Verifies that the implementation maps persistent state to display values.
     */
    @Test
    void mapsPersistentStateToDisplayValues() {
        var entry = new PluginTableEntry(
                "ofgem",
                "Ofgem Energy Price Cap",
                true,
                Optional.of(PluginRunStatus.SUCCESS),
                Optional.of(LocalDateTime.of(2026, 8, 13, 18, 45)));

        var row = PluginRow.from(entry);

        assertEquals("ofgem", row.pluginIdProperty().get());
        assertEquals("Ofgem Energy Price Cap", row.descriptionProperty().get());
        assertEquals("Enabled", row.enabledStateProperty().get());
        assertEquals("Success", row.lastRunStatusProperty().get());
    }

    /**
     * Verifies that the implementation keeps run columns blank for plugin that
     * has never run.
     */
    @Test
    void keepsRunColumnsBlankForPluginThatHasNeverRun() {
        var entry = new PluginTableEntry(
                "octopus",
                "Octopus Energy Statements",
                false,
                Optional.empty(),
                Optional.empty());

        var row = PluginRow.from(entry);

        assertEquals("Disabled", row.enabledStateProperty().get());
        assertEquals("", row.lastRunStatusProperty().get());
        assertEquals("", row.lastRunDateProperty().get());
    }

    /**
     * Verifies that the implementation updates selection state.
     */
    @Test
    void updatesSelectionState() {
        var row = new PluginRow(false, "ofgem", "Ofgem", "Enabled", "", "");

        row.setSelected(true);

        assertEquals(true, row.isSelected());
    }
}
