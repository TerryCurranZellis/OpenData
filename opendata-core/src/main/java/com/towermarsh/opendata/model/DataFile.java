/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.model;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Immutable downloaded-file metadata.
 *
 * @param filePath local file path
 * @param size size in bytes
 * @param downloadedAt download timestamp
 * @author Terry Curran
 * @version 4.6.0
 */
public record DataFile(
        Path filePath,
        long size,
        LocalDateTime downloadedAt) {

    /**
     * Validates required components.
     */
    public DataFile {
        Objects.requireNonNull(filePath, "filePath");
        Objects.requireNonNull(downloadedAt, "downloadedAt");
    }

    /**
     * Returns the local path of the downloaded file.
     *
     * @return local file path, for legacy JavaBeans callers
     */
    public Path getFilePath() {
        return filePath;
    }

    /**
     * Returns the downloaded file size.
     *
     * @return file size, for legacy JavaBeans callers
     */
    public long getSize() {
        return size;
    }

    /**
     * Returns the recorded download timestamp.
     *
     * @return timestamp, for legacy JavaBeans callers
     */
    public LocalDateTime getDownloadedAt() {
        return downloadedAt;
    }
}
