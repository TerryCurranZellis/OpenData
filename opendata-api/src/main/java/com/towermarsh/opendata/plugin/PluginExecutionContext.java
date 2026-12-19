/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin;

import com.towermarsh.opendata.config.model.PluginDefinition;
import com.towermarsh.opendata.database.DatabaseResourceManager;
import com.towermarsh.opendata.parsing.CsvParserService;
import com.towermarsh.opendata.parsing.ExcelParserService;
import com.towermarsh.opendata.parsing.JsonParserService;
import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

/**
 * Isolated dependencies and configuration for one plugin task.
 *
 * @param runId plugin run identifier
 * @param descriptor installed plugin descriptor
 * @param definition resolved plugin definition for this execution
 * @param database database resource manager available to the plugin
 * @param clock clock used for time-based operations
 * @param dryRun whether the plugin is executing in dry-run mode
 * @param csvParser framework CSV parsing service
 * @param excelParser framework Excel parsing service
 * @param jsonParser framework JSON parsing service
 *
 * @author Terry Curran
 * @since 1.0.0
 * @version 4.5.1
 */
public record PluginExecutionContext(
        UUID runId,
        PluginDescriptor descriptor,
        PluginDefinition definition,
        DatabaseResourceManager database,
        Clock clock,
        boolean dryRun,
        CsvParserService csvParser,
        ExcelParserService excelParser,
        JsonParserService jsonParser) {

    /**
     * Validates that all required per-run dependencies are present.
     *
     * @param runId unique identifier for this execution
     * @param descriptor selected installed plugin
     * @param definition resolved plugin configuration
     * @param database database access contract for the run
     * @param clock execution clock
     * @param dryRun whether writes must be suppressed
     * @param csvParser framework CSV parsing service
     * @param excelParser framework Excel parsing service
     * @param jsonParser framework JSON parsing service
     */
    public PluginExecutionContext {
        Objects.requireNonNull(runId, "runId");
        Objects.requireNonNull(descriptor, "descriptor");
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(database, "database");
        Objects.requireNonNull(clock, "clock");
        Objects.requireNonNull(csvParser, "csvParser");
        Objects.requireNonNull(excelParser, "excelParser");
        Objects.requireNonNull(jsonParser, "jsonParser");
    }
    /**
     * Creates a context for consumers that do not require file parsing.
     * @param runId run identifier
     * @param descriptor plugin descriptor
     * @param definition resolved configuration
     * @param database database access
     * @param clock execution clock
     * @param dryRun whether writes are suppressed
     */
    public PluginExecutionContext(UUID runId, PluginDescriptor descriptor,
            PluginDefinition definition, DatabaseResourceManager database, Clock clock, boolean dryRun) {
        this(runId, descriptor, definition, database, clock, dryRun, CsvParserService.unavailable());
    }
    /**
     * Creates a context with CSV support for consumers not requiring Excel.
     * @param runId run identifier
     * @param descriptor plugin descriptor
     * @param definition resolved configuration
     * @param database database access
     * @param clock execution clock
     * @param dryRun whether writes are suppressed
     * @param csvParser framework CSV service
     */
    public PluginExecutionContext(UUID runId, PluginDescriptor descriptor,
            PluginDefinition definition, DatabaseResourceManager database, Clock clock,
            boolean dryRun, CsvParserService csvParser) {
        this(runId, descriptor, definition, database, clock, dryRun, csvParser, ExcelParserService.unavailable());
    }
    /**
     * Creates a context with CSV and Excel support.
     * @param runId run identifier
     * @param descriptor plugin descriptor
     * @param definition resolved configuration
     * @param database database access
     * @param clock execution clock
     * @param dryRun whether writes are suppressed
     * @param csvParser framework CSV service
     * @param excelParser framework Excel service
     */
    public PluginExecutionContext(UUID runId, PluginDescriptor descriptor,
            PluginDefinition definition, DatabaseResourceManager database, Clock clock,
            boolean dryRun, CsvParserService csvParser, ExcelParserService excelParser) {
        this(runId, descriptor, definition, database, clock, dryRun, csvParser, excelParser, JsonParserService.unavailable());
    }
}
