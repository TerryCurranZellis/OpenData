/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.model;

import java.util.Objects;

/**
 * Immutable dataset definition owned by one source.
 *
 * @param datasetId unique identifier
 * @param name dataset name
 * @param source owning data source
 * @author Terry Curran
 * @version 4.4.0
 */
public record DatasetDefinition(
        String datasetId,
        String name,
        DataSourceDefinition source) {

    /**
     * Validates required dataset metadata.
     */
    public DatasetDefinition {
        Objects.requireNonNull(datasetId, "datasetId");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(source, "source");
    }

    /**
     * @return dataset identifier; legacy JavaBeans accessor
     */
    public String getDatasetId() {
        return datasetId;
    }

    /**
     * @return dataset name; legacy JavaBeans accessor
     */
    public String getName() {
        return name;
    }

    /**
     * @return source definition; legacy JavaBeans accessor
     */
    public DataSourceDefinition getSource() {
        return source;
    }
}
