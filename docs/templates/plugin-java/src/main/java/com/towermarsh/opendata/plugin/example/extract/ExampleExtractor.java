/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.example.extract;

import com.towermarsh.opendata.plugin.PluginExecutionContext;
import java.io.IOException;
import com.towermarsh.opendata.transport.ResolvedDownload;
import java.util.Objects;

/**
 * Obtains the example source representation.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public final class ExampleExtractor {

    /** Source acquisition helper. */
    private final ExampleDownloader downloader;

    /**
     * Creates a example extractor instance.
     *
     * @param downloader downloader
     */
    public ExampleExtractor(ExampleDownloader downloader) {
        this.downloader = Objects.requireNonNull(
                downloader, "downloader");
    }

    /**
     * Obtains the source using shared transport.
     * @param context execution context supplying transport
     *
     * @return result of extract
     * @throws IOException if acquisition fails
     * @throws InterruptedException if interrupted
     */
    public ResolvedDownload extract(PluginExecutionContext context)
            throws IOException, InterruptedException {
        return downloader.download(context);
    }
}
