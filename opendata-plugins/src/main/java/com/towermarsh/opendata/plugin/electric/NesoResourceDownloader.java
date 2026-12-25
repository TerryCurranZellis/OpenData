/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.electric;

import static com.towermarsh.opendata.foundation.NumberFormatter.formatInteger;
import com.towermarsh.opendata.parsing.JsonParserService;
import com.towermarsh.opendata.transport.HttpTransport;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Downloads selected NESO catalogue resources and cleans partial downloads on
 * failure.
 *
 * @author Terry Curran
 * @since 4.4.0
 * @version 4.6.0
 */
public final class NesoResourceDownloader {

    /**
     * Creates a neso resource downloader instance.
     */
    private NesoResourceDownloader() {
        // Utility class.
    }

    /**
     * Downloads matching CSV resources into a temporary directory.
     *
     * @param jsonParser framework JSON service
     * @param transport shared HTTP transport
     * @param settings NESO dataset settings
     * @param pluginId provider identifier used in log messages and temporary
     * paths
     * @param filter catalogue resource name predicate
     * @param logger provider logger
     * @return downloaded resources
     * @throws IOException if discovery or download fails
     * @throws InterruptedException if interrupted
     */
    public static NesoExtraction download(
            JsonParserService jsonParser,
            HttpTransport transport,
            NesoSettings settings,
            String pluginId,
            Predicate<String> filter,
            Logger logger) throws IOException, InterruptedException {
        Objects.requireNonNull(settings, "settings");
        var client = new NesoCkanClient(settings, jsonParser, transport);
        var resources = client.listCsvResources(filter);
        if (resources.isEmpty()) {
            throw new IOException("No matching CSV resources found for NESO dataset " + settings.datasetId());
        }
        var directory = Files.createTempDirectory("opendata-" + pluginId + "-");
        var downloaded = new ArrayList<NesoResource>();
        try {
            var index = 0;
            for (var resource : resources) {
                downloaded.add(client.download(resource, directory, index++));
            }
        } catch (IOException | InterruptedException | RuntimeException exception) {
            new NesoExtraction(directory, downloaded).cleanUp();
            throw exception;
        }
        logger.log(Level.INFO, () -> pluginId + " extract: downloaded %s resource(s)"
                .formatted(formatInteger(downloaded.size())));
        return new NesoExtraction(directory, downloaded);
    }
}
