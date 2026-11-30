/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.model;

import com.towermarsh.opendata.download.DownloadResult;
import java.nio.file.Path;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Verifies immutable value objects and legacy JavaBeans accessors. 
 *
 * @author Terry Curran
 * @since 4.3.0
 * @version 4.3.0
 */
class ValueRecordsTest {

    @Test
    void exposesRecordComponentsAndLegacyAccessors() {
        var timestamp = LocalDateTime.of(2026, 11, 30, 12, 0);
        var file = new DataFile(Path.of("input.csv"), 12, timestamp);
        var transfer = new DownloadResult(true, file, "ok");
        var imported = new ImportResult("dataset", 3, 1, true);
        assertEquals(Path.of("input.csv"), file.filePath());
        assertEquals(file.filePath(), file.getFilePath());
        assertEquals(file.size(), file.getSize());
        assertEquals(file.downloadedAt(), file.getDownloadedAt());
        assertTrue(transfer.isSuccessful());
        assertEquals(file, transfer.getFile());
        assertEquals("ok", transfer.getMessage());
        assertEquals("dataset", imported.getDatasetId());
        assertEquals(3, imported.getRecordsProcessed());
        assertEquals(1, imported.getRecordsFailed());
        assertTrue(imported.isSuccessful());
    }

    @Test
    void rejectsMissingDownloadPath() {
        assertThrows(NullPointerException.class,
                () -> new DataFile(null, 1, LocalDateTime.now()));
    }
}
