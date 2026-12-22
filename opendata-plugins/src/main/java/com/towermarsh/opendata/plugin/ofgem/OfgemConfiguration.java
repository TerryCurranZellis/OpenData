/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.ofgem;

import static com.towermarsh.opendata.foundation.DurationConstants.TWO_MINUTES;
import com.towermarsh.opendata.config.model.HttpTimeoutProperty;
import com.towermarsh.opendata.config.model.PluginDefinition;
import com.towermarsh.opendata.config.model.PluginDirectoryProperty;
import com.towermarsh.opendata.config.model.PluginEndpointDefinition;
import com.towermarsh.opendata.validation.PluginPropertyValues;
import com.towermarsh.opendata.foundation.DataValues;
import com.towermarsh.opendata.foundation.HttpRetryPolicy;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Objects;

/**
 * Typed configuration used by the executable Ofgem plugin.
 *
 * @param publicationEndpoint configured publication endpoint definition
 * @param outputFilename downloaded workbook file name
 * @param connectTimeout HTTP connection timeout
 * @param requestTimeout HTTP request timeout
 * @param archiveOriginalFile whether the downloaded workbook is archived after a write run
 * @param workingDirectory directory used for the active download
 * @param archiveDirectory directory containing archived workbooks
 * @param retryPolicy HTTP retry settings
 *
 * @author Terry Curran
 * @version 4.6.0
 * @since 2.0.0
 */
public record OfgemConfiguration(
        PluginEndpointDefinition publicationEndpoint,
        String outputFilename,
        Duration connectTimeout,
        Duration requestTimeout,
        boolean archiveOriginalFile,
        Path workingDirectory,
        Path archiveDirectory,
        HttpRetryPolicy retryPolicy) {

    /**
     * Name of the Ofgem publication endpoint in the plugin definition.
     *
     * @since 2.0.0
     */
    public static final String ENDPOINT_NAME = "price-cap-publication";

    /**
     * Validates and normalises record components.
     *
     * @since 2.0.0
     */
    public OfgemConfiguration {
        Objects.requireNonNull(retryPolicy, "retryPolicy");
        Objects.requireNonNull(publicationEndpoint, "publicationEndpoint");
        outputFilename = DataValues.requireText(
                outputFilename,
                "download.output-filename");
        connectTimeout = DataValues.requirePositive(
                connectTimeout,
                HttpTimeoutProperty.CONNECT_TIMEOUT.key());
        requestTimeout = DataValues.requirePositive(
                requestTimeout,
                HttpTimeoutProperty.REQUEST_TIMEOUT.key());
        Objects.requireNonNull(workingDirectory, "workingDirectory");
        Objects.requireNonNull(archiveDirectory, "archiveDirectory");
    }

    /**
     * Creates configuration using the default retry policy.
     *
     * @param publicationEndpoint source endpoint
     * @param outputFilename local filename
     * @param connectTimeout connection timeout
     * @param requestTimeout request timeout
     * @param archiveOriginalFile archive flag
     * @param workingDirectory working directory
     * @param archiveDirectory archive directory
     */
    public OfgemConfiguration(PluginEndpointDefinition publicationEndpoint, String outputFilename,
            Duration connectTimeout, Duration requestTimeout, boolean archiveOriginalFile,
            Path workingDirectory, Path archiveDirectory) {
        this(publicationEndpoint, outputFilename, connectTimeout, requestTimeout,
                archiveOriginalFile, workingDirectory, archiveDirectory, HttpRetryPolicy.defaults());
    }

    /**
     * Builds typed Ofgem configuration from a resolved plugin definition.
     *
     * @param definition resolved plugin definition
     * @return typed Ofgem configuration
     * @since 2.0.0
     */
    public static OfgemConfiguration from( PluginDefinition definition) {
        Objects.requireNonNull(definition, "definition");
        if (!"ofgem".equalsIgnoreCase(definition.id())) {
            throw new IllegalArgumentException(
                    "Expected plugin id 'ofgem' but received '" + definition.id() + "'");
        }

        var properties = new PluginPropertyValues(definition);
        return new OfgemConfiguration(
                definition.requireEndpoint(ENDPOINT_NAME),
                properties.text(
                        "download.output-filename",
                        "ofgem-final-levelised-cap-rates.xlsx"),
                properties.httpTimeout(HttpTimeoutProperty.CONNECT_TIMEOUT),
                properties.httpTimeout(HttpTimeoutProperty.REQUEST_TIMEOUT, TWO_MINUTES),
                properties.booleanValue("archive.original-file", true),
                properties.path("download.working-directory", Path.of("work/ofgem")),
                properties.path(PluginDirectoryProperty.ARCHIVE.key(), Path.of("archive/ofgem")),
                properties.httpRetryPolicy());
    }

    /**
     * Returns the local workbook download path.
     *
     * @return local workbook download path
     * @since 2.0.0
     */
    public Path downloadPath() {
        return workingDirectory.resolve(outputFilename).normalize();
    }
}
