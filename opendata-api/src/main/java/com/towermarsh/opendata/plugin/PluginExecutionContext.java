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
import com.towermarsh.opendata.parsing.PdfTextExtractorService;
import com.towermarsh.opendata.transport.HttpTransport;
import com.towermarsh.opendata.transport.HtmlDiscoveryService;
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
 * @param httpTransport framework HTTP transport service
 * @param htmlDiscovery framework HTML discovery service
 * @param pdfTextExtractor framework PDF text extraction service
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
        JsonParserService jsonParser,
        HttpTransport httpTransport,
        HtmlDiscoveryService htmlDiscovery,
        PdfTextExtractorService pdfTextExtractor) {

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
     * @param httpTransport framework HTTP transport service
     * @param htmlDiscovery framework HTML discovery service
     * @param pdfTextExtractor framework PDF text extraction service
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
        Objects.requireNonNull(httpTransport, "httpTransport");
        Objects.requireNonNull(htmlDiscovery, "htmlDiscovery");
        Objects.requireNonNull(pdfTextExtractor, "pdfTextExtractor");
    }

    /**
     * Creates a context for consumers that do not require file parsing.
     *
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
     *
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
     *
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

    /**
     * Creates a context with all parsing services and no HTTP transport.
     *
     * @param runId run identifier
     * @param descriptor plugin descriptor
     * @param definition resolved configuration
     * @param database database access
     * @param clock execution clock
     * @param dryRun whether writes are suppressed
     * @param csvParser framework CSV service
     * @param excelParser framework Excel service
     * @param jsonParser framework JSON service
     */
    public PluginExecutionContext(UUID runId, PluginDescriptor descriptor,
            PluginDefinition definition, DatabaseResourceManager database, Clock clock,
            boolean dryRun, CsvParserService csvParser, ExcelParserService excelParser, JsonParserService jsonParser) {
        this(runId, descriptor, definition, database, clock, dryRun, csvParser, excelParser,
                jsonParser, HttpTransport.unavailable());
    }

    /**
     * Creates a context with parsing and HTTP support but no HTML discovery.
     *
     * @param runId run identifier
     * @param descriptor plugin descriptor
     * @param definition resolved configuration
     * @param database database access
     * @param clock execution clock
     * @param dryRun whether writes are suppressed
     * @param csvParser framework CSV service
     * @param excelParser framework Excel service
     * @param jsonParser framework JSON service
     * @param httpTransport shared HTTP transport
     */
    public PluginExecutionContext(UUID runId, PluginDescriptor descriptor,
            PluginDefinition definition, DatabaseResourceManager database, Clock clock,
            boolean dryRun, CsvParserService csvParser, ExcelParserService excelParser,
            JsonParserService jsonParser, HttpTransport httpTransport) {
        this(runId, descriptor, definition, database, clock, dryRun, csvParser, excelParser,
                jsonParser, httpTransport, HtmlDiscoveryService.unavailable());
    }

    /**
     * Creates a context with the existing services but without PDF extraction.
     *
     * @param runId run identifier
     * @param descriptor plugin descriptor
     * @param definition resolved configuration
     * @param database database access
     * @param clock execution clock
     * @param dryRun whether writes are suppressed
     * @param csvParser framework CSV service
     * @param excelParser framework Excel service
     * @param jsonParser framework JSON service
     * @param httpTransport shared HTTP transport
     * @param htmlDiscovery shared HTML discovery
     */
    public PluginExecutionContext(UUID runId, PluginDescriptor descriptor,
            PluginDefinition definition, DatabaseResourceManager database, Clock clock,
            boolean dryRun, CsvParserService csvParser, ExcelParserService excelParser,
            JsonParserService jsonParser, HttpTransport httpTransport, HtmlDiscoveryService htmlDiscovery) {
        this(runId, descriptor, definition, database, clock, dryRun, csvParser, excelParser,
                jsonParser, httpTransport, htmlDiscovery, PdfTextExtractorService.unavailable());
    }
}
