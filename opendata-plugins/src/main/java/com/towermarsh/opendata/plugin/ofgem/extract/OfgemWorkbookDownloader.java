/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.ofgem.extract;

import com.towermarsh.opendata.download.strategy.HtmlLinkDiscoveryStrategy;
import com.towermarsh.opendata.transport.ResolvedDownload;
import com.towermarsh.opendata.transport.HttpTransport;
import com.towermarsh.opendata.exception.DownloadException;
import com.towermarsh.opendata.plugin.ofgem.OfgemConfiguration;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.Objects;
import java.util.logging.Logger;

/**
 * Ofgem-specific discovery, download, and optional source-file archiving.
 *
 *
 * @author Terry Curran
 * @version 4.5.1
 */
public final class OfgemWorkbookDownloader {

    private static final Logger LOGGER
            = Logger.getLogger(OfgemWorkbookDownloader.class.getName());

    private final OfgemConfiguration configuration;

    /**
     *
     * @param configuration configuration
     */
    public OfgemWorkbookDownloader( OfgemConfiguration configuration) {
        this.configuration = Objects.requireNonNull(configuration, "configuration");
    }

    /**
     *
     * @param transport shared HTTP transport
     * @return completed workbook download
     * @throws com.towermarsh.opendata.exception.DownloadException if the operation fails
     */
    public ResolvedDownload download(HttpTransport transport) throws DownloadException {
        var endpoint = configuration.publicationEndpoint();
        var discovery = endpoint.linkDiscovery().orElseThrow(()
                -> new IllegalArgumentException("Ofgem publication endpoint requires link discovery"));
        LOGGER.info(() -> "Discovering current Ofgem price-cap workbook from " + endpoint.uri());
        return new HtmlLinkDiscoveryStrategy(transport, configuration.connectTimeout(), configuration.retryPolicy()).download(
                endpoint.uri(),
                configuration.downloadPath(),
                endpoint.headers(),
                configuration.requestTimeout(),
                discovery);
    }

    /**
     *
     * @param downloadedFile downloadedFile
     * @param effectiveFrom effectiveFrom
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
        LOGGER.info(() -> "Archived Ofgem workbook to " + archive.toAbsolutePath());
    }
}
