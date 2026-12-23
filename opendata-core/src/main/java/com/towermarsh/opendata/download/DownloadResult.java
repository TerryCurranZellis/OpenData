/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.download;

import com.towermarsh.opendata.model.DataFile;

/**
 * Immutable result of a download.
 *
 * @param successful whether the transfer succeeded
 * @param file downloaded file, if available
 * @param message human-readable result
 * @author Terry Curran
 * @version 4.6.0
 */
public record DownloadResult(
        boolean successful,
        DataFile file,
        String message) {

    /**
     * Indicates whether the download succeeded.
     *
     * @return success flag, for legacy JavaBeans callers
     */
    public boolean isSuccessful() {
        return successful;
    }

    /**
     * Returns the file metadata associated with the download result.
     *
     * @return downloaded file, for legacy JavaBeans callers
     */
    public DataFile getFile() {
        return file;
    }

    /**
     * Returns the human-readable download outcome.
     *
     * @return result message, for legacy JavaBeans callers
     */
    public String getMessage() {
        return message;
    }
}
