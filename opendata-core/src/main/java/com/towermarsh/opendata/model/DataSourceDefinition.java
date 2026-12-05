/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.model;

import java.util.Objects;

/**
 * Immutable definition of an OpenData source.
 *
 * @param name source name
 * @param description human-readable source description
 * @param url source URL
 * @author Terry Curran
 * @version 4.4.0
 */
public record DataSourceDefinition(
        String name,
        String description,
        String url) {

    /**
     * Validates source metadata.
     */
    public DataSourceDefinition {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(url, "url");
    }

    /**
     * @return source name; legacy JavaBeans accessor
     */
    public String getName() {
        return name;
    }

    /**
     * @return source description; legacy JavaBeans accessor
     */
    public String getDescription() {
        return description;
    }

    /**
     * @return source URL; legacy JavaBeans accessor
     */
    public String getUrl() {
        return url;
    }
}
