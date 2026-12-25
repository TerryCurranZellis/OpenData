/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Properties;

/**
 * Immutable application identity shared by all OpenData modules.
 *
 * @param productName HTTP-safe application product name
 * @param version running application version
 * @param projectUrl project URL, or empty when metadata is unavailable
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.6.0
 */
public record ApplicationIdentity(
        String productName,
        String version,
        String projectUrl) {

    /** Immutable application identity resolved once from runtime metadata. */
    private static final ApplicationIdentity CURRENT = load();

    /**
     * Returns the identity of the running application.
     *
     * @return shared immutable identity
     */
    public static ApplicationIdentity current() {
        return CURRENT;
    }

    /**
     * Loads metadata from the owning API module, including on the module path.
     *
     * @return resolved application identity
     */
    private static ApplicationIdentity load() {
        var metadata = new Properties();
        try (var input = ApplicationIdentity.class.getResourceAsStream("/application-metadata.properties")) {
            if (input != null) {
                try (var reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
                    metadata.load(reader);
                }
            }
        } catch (IOException ignored) {
            // Manifest and development defaults remain available.
        }
        var manifestVersion = ApplicationIdentity.class.getPackage().getImplementationVersion();
        var version = manifestVersion == null || manifestVersion.isBlank()
                ? value(metadata, "application.version", "development") : manifestVersion;
        return new ApplicationIdentity(
                value(metadata, "application.name", "OpenData"),
                version,
                value(metadata, "application.url", ""));
    }

    /**
     * Rejects missing, blank or unfiltered metadata values.
     *
     * @param metadata loaded properties
     * @param key property key
     * @param fallback default when no resolved value exists
     * @return resolved value
     */
    private static String value(Properties metadata, String key, String fallback) {
        var value = metadata.getProperty(key, "").trim();
        return value.isEmpty() || value.startsWith("@") || value.startsWith("${")
                ? fallback : value;
    }

    /**
     * Validates application identity components.
     *
     * @param productName application product name
     * @param version running application version
     * @param projectUrl project URL
     */
    public ApplicationIdentity {
        Objects.requireNonNull(productName, "productName");
        Objects.requireNonNull(version, "version");
        Objects.requireNonNull(projectUrl, "projectUrl");
    }

    /**
     * Returns the standard outbound HTTP User-Agent.
     *
     * @return product, running version and optional project URL
     */
    public String userAgent() {
        var product = productName + "/" + version;
        return projectUrl.isBlank() ? product : product + " (+" + projectUrl + ")";
    }
}
