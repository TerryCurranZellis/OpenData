/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Tests shared plugin-table selection helpers.
 *
 * @author Terry Curran
 * @version 4.5.1
 */
class PluginSelectionSupportTest {

    /**
     * Verifies that the implementation selects and counts all rows.
     */
    @Test
    void selectsAndCountsAllRows() {
        var rows = List.of(
                new PluginRow(false, "ofgem", "Ofgem", "Enabled", "", ""),
                new PluginRow(true, "openmeteo", "Open-Meteo", "Enabled", "", ""));

        assertEquals(1, PluginSelectionSupport.countSelected(rows));
        assertTrue(PluginSelectionSupport.anySelected(rows));
        assertFalse(PluginSelectionSupport.allSelected(rows));

        PluginSelectionSupport.setAllSelected(rows, true);

        assertEquals(2, PluginSelectionSupport.countSelected(rows));
        assertTrue(PluginSelectionSupport.allSelected(rows));

        PluginSelectionSupport.setAllSelected(rows, true);
        assertEquals(2, PluginSelectionSupport.countSelected(rows));
        assertTrue(PluginSelectionSupport.allSelected(rows));

        PluginSelectionSupport.setAllSelected(rows, false);
        assertEquals(0, PluginSelectionSupport.countSelected(rows));
        assertFalse(PluginSelectionSupport.anySelected(rows));
    }

    /**
     * Verifies that bulk selection of an empty table does not select any rows.
     */
    @Test
    void handlesEmptySelection() {
        var rows = List.<PluginRow>of();
        PluginSelectionSupport.setAllSelected(rows, true);
        assertEquals(0, PluginSelectionSupport.countSelected(rows));
        assertFalse(PluginSelectionSupport.allSelected(rows));
    }
}
