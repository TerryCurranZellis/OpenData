/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.transport;

import com.towermarsh.opendata.config.model.LinkDiscoveryDefinition;
import com.towermarsh.opendata.exception.DownloadException;
import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;

/**
 * Static HTML link resolution and download using configured selection rules. No
 * HTML parser library types are exposed to providers.
 *
 * @author Terry Curran
 * @since 4.5.1
 * @version 4.5.1
 */
public interface HtmlDiscoveryService {

    /**
     * Selects one link from supplied HTML without network access.
     *
     * @param pageUri base URI for relative links
     * @param html source HTML
     * @param definition configured CSS and matching rules
     * @return selected target URI
     * @throws DownloadException if no link can be resolved
     */
    URI resolve(URI pageUri, String html, LinkDiscoveryDefinition definition) throws DownloadException;

    /**
     * Retrieves a publication page, resolves its selected link and downloads
     * the file.
     *
     * @param pageUri publication page
     * @param destination final local file
     * @param headers non-secret endpoint headers
     * @param requestTimeout per-request timeout
     * @param options transport and retry policy
     * @param definition configured link matching rules
     * @return completed file metadata
     * @throws DownloadException if discovery or download fails
     */
    ResolvedDownload download(URI pageUri, Path destination, Map<String, String> headers,
            Duration requestTimeout, HttpTransportOptions options, LinkDiscoveryDefinition definition)
            throws DownloadException;

    /**
     * Supplies an unavailable service for contexts that do not perform
     * discovery.
     *
     * @return explicit unavailable service
     */
    static HtmlDiscoveryService unavailable() {
        return new HtmlDiscoveryService() {
            /**
             * {@inheritDoc}
             */
            @Override
            public URI resolve(URI pageUri, String html, LinkDiscoveryDefinition definition) throws DownloadException {
                throw new DownloadException("HTML discovery service is not configured");
            }

            /**
             * {@inheritDoc}
             */
            @Override
            public ResolvedDownload download(URI pageUri, Path destination, Map<String, String> headers,
                    Duration requestTimeout, HttpTransportOptions options, LinkDiscoveryDefinition definition)
                    throws DownloadException {
                throw new DownloadException("HTML discovery service is not configured");
            }
        };
    }
}
