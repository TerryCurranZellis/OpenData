/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.etl;

import com.towermarsh.opendata.download.DataDownloader;
import com.towermarsh.opendata.exception.DownloadException;
import com.towermarsh.opendata.exception.ImportException;
import com.towermarsh.opendata.parser.DataParser;
import java.net.URI;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/**
 * Extracts data from external OpenData sources.
 *
 * <p>
 * The extract phase downloads a dataset and converts it into an internal record
 * structure.</p>
 *
 *
 * @param <T> extracted record type
 * @author Terry Curran
 * @version 4.6.0
 */
public final class ExtractService<T> {

    /**
     * Downloader retrieving the remote dataset to a local file.
     */
    private final DataDownloader downloader;
    /**
     * Generic parser converting the downloaded file to typed records.
     */
    private final DataParser<T> parser;

    /**
     * Creates an extract service.
     *
     * @param downloader file downloader
     * @param parser data parser
     */
    public ExtractService(DataDownloader downloader, DataParser<T> parser) {
        this.downloader = Objects.requireNonNull(downloader, "downloader");
        this.parser = Objects.requireNonNull(parser, "parser");
    }

    /**
     * Extracts records from a remote dataset.
     *
     * @param source source URL
     * @param destination local file
     * @return extracted records
     *
     * @throws DownloadException download failure
     * @throws ImportException parsing failure
     */
    public List<T> extract(URI source, Path destination)
            throws DownloadException, ImportException {
        var file = downloader.download(source, destination);
        return parser.parse(file.getFilePath());
    }
}
