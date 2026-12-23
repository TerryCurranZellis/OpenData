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
 * @version 4.6.0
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
     * Returns the identifier of this dataset.
     *
     * @return dataset identifier; legacy JavaBeans accessor
     */
    public String getDatasetId() {
        return datasetId;
    }

    /**
     * Returns the dataset display name.
     *
     * @return dataset name; legacy JavaBeans accessor
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the associated source definition.
     *
     * @return source definition; legacy JavaBeans accessor
     */
    public DataSourceDefinition getSource() {
        return source;
    }
}
