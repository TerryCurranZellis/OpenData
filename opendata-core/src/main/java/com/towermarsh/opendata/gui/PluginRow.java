/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.gui;

import com.towermarsh.opendata.foundation.DateTimeParsers;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Objects;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * Presentation model for one plugin displayed in the JavaFX main-window table.
 *
 * <p>
 * Batch 3 maps persistent registry and run-audit information into this
 * JavaFX-specific model. Database objects remain outside the presentation
 * layer.</p>
 *
 * @author Terry Curran
 * @since 3.3.0
 * @version 4.6.0
 */
public final class PluginRow {

    /** Observable selection state used by the table checkbox. */
    private final BooleanProperty selected;
    /** Observable plugin identifier. */
    private final StringProperty pluginId;
    /** Observable plugin description. */
    private final StringProperty description;
    /** Observable display text for enabled or disabled state. */
    private final StringProperty enabledState;
    /** Observable last-run status, blank when no run exists. */
    private final StringProperty lastRunStatus;
    /** Observable formatted last-run timestamp, blank when no run exists. */
    private final StringProperty lastRunDate;

    /**
     * Creates a row for display in the plugin table.
     *
     * @param selected whether the row is selected for a future action
     * @param pluginId plugin identifier
     * @param description plugin description
     * @param enabledState enabled or disabled state for display
     * @param lastRunStatus status of the most recent run, or blank if never run
     * @param lastRunDate date/time of the most recent run, or blank if never
     * run
     */
    public PluginRow(
            boolean selected,
            String pluginId,
            String description,
            String enabledState,
            String lastRunStatus,
            String lastRunDate) {
        this.selected = new SimpleBooleanProperty(selected);
        this.pluginId = new SimpleStringProperty(pluginId);
        this.description = new SimpleStringProperty(description);
        this.enabledState = new SimpleStringProperty(enabledState);
        this.lastRunStatus = new SimpleStringProperty(lastRunStatus);
        this.lastRunDate = new SimpleStringProperty(lastRunDate);
    }

    /**
     * Converts one backend table entry into a JavaFX presentation row.
     *
     * <p>
     * Plugin run timestamps are stored in SQL Server as UTC. They are shown
     * using the workstation's local time zone.</p>
     *
     * @param entry backend table entry
     * @return JavaFX row
     */
    public static PluginRow from(PluginTableEntry entry) {
        Objects.requireNonNull(entry, "entry");
        var status = entry.lastRunStatus()
                .map(value -> titleCase(value.displayName()))
                .orElse("");
        var date = entry.lastRunStartedAtUtc()
                .map(value -> DateTimeParsers.formatLastRun(value
                        .atOffset(ZoneOffset.UTC)
                        .atZoneSameInstant(ZoneId.systemDefault())))
                .orElse("");
        return new PluginRow(
                false,
                entry.pluginId(),
                entry.description(),
                entry.enabled() ? "Enabled" : "Disabled",
                status,
                date);
    }

    /**
     * Title case.
     *
     * @param value value of value
     * @return result of title case
     */
    private static String titleCase(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    /**
     * Selection property used by the table checkbox.
     *
     * @return selection property
     */
    @SuppressFBWarnings(
            value = "EI_EXPOSE_REP",
            justification = "JavaFX property accessor intentionally exposes the live property for binding."
    )
    /**
     * Selected property.
     *
     * @return result of selected property
     */
    public BooleanProperty selectedProperty() {
        return selected;
    }

    /**
     * Returns the current row-selection state.
     *
     * @return {@code true} when the row is selected
     */
    public boolean isSelected() {
        return selected.get();
    }

    /**
     * Updates the row-selection state.
     *
     * @param selectedState new selected state
     */
    public void setSelected(boolean selectedState) {
        selected.set(selectedState);
    }

    /**
     * Plugin identifier property.
     *
     * @return plugin identifier property
     */
    @SuppressFBWarnings(
            value = "EI_EXPOSE_REP",
            justification = "JavaFX property accessor intentionally exposes the live property for binding."
    )
    /**
     * Plugin id property.
     *
     * @return result of plugin id property
     */
    public StringProperty pluginIdProperty() {
        return pluginId;
    }

    /**
     * Plugin description property.
     *
     * @return description property
     */
    @SuppressFBWarnings(
            value = "EI_EXPOSE_REP",
            justification = "JavaFX property accessor intentionally exposes the live property for binding."
    )
    /**
     * Description property.
     *
     * @return result of description property
     */
    public StringProperty descriptionProperty() {
        return description;
    }

    /**
     * Enabled-state display property.
     *
     * @return enabled-state property
     */
    @SuppressFBWarnings(
            value = "EI_EXPOSE_REP",
            justification = "JavaFX property accessor intentionally exposes the live property for binding."
    )
    /**
     * Enabled state property.
     *
     * @return result of enabled state property
     */
    public StringProperty enabledStateProperty() {
        return enabledState;
    }

    /**
     * Most-recent run status property.
     *
     * @return run status property
     */
    @SuppressFBWarnings(
            value = "EI_EXPOSE_REP",
            justification = "JavaFX property accessor intentionally exposes the live property for binding."
    )
    /**
     * Last run status property.
     *
     * @return result of last run status property
     */
    public StringProperty lastRunStatusProperty() {
        return lastRunStatus;
    }

    /**
     * Most-recent run date property.
     *
     * @return run date property
     */
    @SuppressFBWarnings(
            value = "EI_EXPOSE_REP",
            justification = "JavaFX property accessor intentionally exposes the live property for binding."
    )
    /**
     * Last run date property.
     *
     * @return result of last run date property
     */
    public StringProperty lastRunDateProperty() {
        return lastRunDate;
    }
}
