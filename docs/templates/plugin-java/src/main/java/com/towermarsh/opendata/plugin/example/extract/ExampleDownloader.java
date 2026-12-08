/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.example.extract;

import com.towermarsh.opendata.foundation.ApplicationIdentity;
import com.towermarsh.opendata.download.HttpDataDownloader;
import com.towermarsh.opendata.download.HttpDownloadOptions;
import com.towermarsh.opendata.exception.DownloadException;
import com.towermarsh.opendata.model.DataFile;
import com.towermarsh.opendata.plugin.example.ExampleConfiguration;
import java.time.Duration;
import java.util.Objects;

/**
 * Provider acquisition helper used by the extract stage.
 *
 * @author Terry Curran
 * @version 4.5.0
 */
public final class ExampleDownloader {

    private final ExampleConfiguration configuration;
    private final HttpDataDownloader downloader;

    /**
     * Creates a example downloader instance.
     *
     * @param configuration configuration
     */
    public ExampleDownloader( ExampleConfiguration configuration) {
        this.configuration = Objects.requireNonNull(
                configuration, "configuration");
        this.downloader = new HttpDataDownloader(new HttpDownloadOptions(
                Duration.ofSeconds(20),
                configuration.requestTimeout(),
                ApplicationIdentity.current().userAgent(),
                true,
                configuration.maximumBytes()));
    }

    /**
     * Download.
     *
     * @return result of download
     * @throws DownloadException if download fails
     */
    public DataFile download() throws DownloadException {
        return downloader.download(
                configuration.sourceUri(),
                configuration.downloadPath());
    }
}
