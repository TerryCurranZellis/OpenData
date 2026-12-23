/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.etl;

import com.towermarsh.opendata.core.database.DatabaseRepository;
import com.towermarsh.opendata.download.DataDownloader;
import com.towermarsh.opendata.model.DataFile;
import com.towermarsh.opendata.parser.DataParser;
import java.net.URI;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Exercises typed extraction and loading without a database.
 *
 * @author Terry Curran
 * @since 4.3.0
 * @version 4.6.0
 */
class GenericEtlServicesTest {

    /**
     * Verifies that the implementation extracts different record type.
     *
     * @throws Exception if extracts different record type fails
     */
    @Test
    void extractsDifferentRecordType() throws Exception {
        DataDownloader downloader = (source, destination)
                -> new DataFile(destination, 1, LocalDateTime.now());
        DataParser<Integer> parser = file -> List.of(12, 34);
        var service = new ExtractService<>(downloader, parser);

        assertEquals(List.of(12, 34), service.extract(URI.create("https://example.com/test"), Path.of("test")));
    }

    /**
     * Verifies that the implementation loads typed records.
     *
     * @throws Exception if loads typed records fails
     */
    @Test
    void loadsTypedRecords() throws Exception {
        DatabaseRepository<Number> repository = new DatabaseRepository<>() {
            /** {@inheritDoc} */
            @Override
            public long insert(String table, List<? extends Number> records) {
                return records.size();
            }

            /** {@inheritDoc} */
            @Override
            public boolean tableExists(String table) {
                return true;
            }
        };
        var result = new LoadService<>(repository).load("source", "table", List.of(1, 2, 3));
        assertEquals(3L, result.getRecordsProcessed());
        assertEquals(0L, result.getRecordsFailed());
    }

    /**
     * Verifies that the implementation refuses missing collaborators.
     */
    @Test
    void refusesMissingCollaborators() {
        assertThrows(NullPointerException.class,
                () -> new ExtractService<Integer>(null, file -> List.of(1)));
        assertThrows(NullPointerException.class,
                () -> new LoadService<Integer>(null));
    }
}
