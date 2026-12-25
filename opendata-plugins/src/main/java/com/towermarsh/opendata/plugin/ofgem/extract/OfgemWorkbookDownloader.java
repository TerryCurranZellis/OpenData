/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.ofgem.extract;

import com.towermarsh.opendata.transport.HtmlDiscoveryService;
import com.towermarsh.opendata.transport.ResolvedDownload;
import com.towermarsh.opendata.transport.HttpTransportOptions;
import com.towermarsh.opendata.exception.DownloadException;
import com.towermarsh.opendata.plugin.ofgem.OfgemConfiguration;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Ofgem-specific discovery, download, and optional source-file archiving.
 *
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public final class OfgemWorkbookDownloader {

    /** Logger for workbook discovery and archival diagnostics. */
    private static final Logger LOGGER
            = Logger.getLogger(OfgemWorkbookDownloader.class.getName());

    /** Validated source configuration controlling discovery, download and archiving. */
    private final OfgemConfiguration configuration;

    /**
     * Creates a downloader using validated Ofgem source settings.
     *
     * @param configuration validated source settings
     */
    public OfgemWorkbookDownloader( OfgemConfiguration configuration) {
        this.configuration = Objects.requireNonNull(configuration, "configuration");
    }

    /**
     * Discovers and downloads the current published price-cap workbook.
     *
     * @param htmlDiscovery shared HTML discovery service
     * @return completed workbook download
     * @throws com.towermarsh.opendata.exception.DownloadException if the operation fails
     */
    public ResolvedDownload download(HtmlDiscoveryService htmlDiscovery) throws DownloadException {
        var endpoint = configuration.publicationEndpoint();
        var discovery = endpoint.linkDiscovery().orElseThrow(()
                -> new IllegalArgumentException("Ofgem publication endpoint requires link discovery"));
        LOGGER.log(Level.INFO, () -> "Discovering current Ofgem price-cap workbook from " + endpoint.uri());
        return htmlDiscovery.download(
                endpoint.uri(),
                configuration.downloadPath(),
                endpoint.headers(),
                configuration.requestTimeout(),
                HttpTransportOptions.standard(configuration.connectTimeout(), configuration.retryPolicy()),
                discovery);
    }

    /**
     * Archives a downloaded workbook when archival is enabled.
     *
     * @param downloadedFile completed workbook file
     * @param effectiveFrom start of the workbook's price-cap period
     * @throws IOException if the operation fails
     */
    public void archive( Path downloadedFile, LocalDate effectiveFrom)
            throws IOException {
        Objects.requireNonNull(downloadedFile, "downloadedFile");
        Objects.requireNonNull(effectiveFrom, "effectiveFrom");
        if (!configuration.archiveOriginalFile()) {
            return;
        }
        Path archive = configuration.archiveDirectory()
                .resolve(effectiveFrom.toString())
                .resolve(configuration.outputFilename())
                .normalize();
        var archiveParent = archive.getParent();
        if (archiveParent == null) {
            throw new IOException("Archive path must include a parent directory: " + archive);
        }
        Files.createDirectories(archiveParent);
        Files.copy(downloadedFile, archive, StandardCopyOption.REPLACE_EXISTING);
        LOGGER.log(Level.INFO, () -> "Archived Ofgem workbook to " + archive.toAbsolutePath());
    }
}
