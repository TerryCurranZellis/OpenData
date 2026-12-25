/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.example.transform;

import com.towermarsh.opendata.transport.ResolvedDownload;
import java.io.IOException;
import java.nio.file.Files;
import com.towermarsh.opendata.foundation.TextEncoding;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Converts the downloaded example text file into typed records.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public final class ExampleTransformer {

    /** Creates the example transformer. */
    public ExampleTransformer() {
    }

    /**
     * Transform.
     *
     * @param source input source
     * @return result of transform
     * @throws IOException if transform fails
     */
    public List<ExampleRecord> transform(ResolvedDownload source)
            throws IOException {
        Objects.requireNonNull(source, "source");
        var records = new ArrayList<ExampleRecord>();
        try (var input = Files.newInputStream(source.localFile());
                var reader = TextEncoding.utf8Reader(input)) {
            long row = 0;
            String line;
            while ((line = reader.readLine()) != null) {
                row++;
                String value = line.trim();
                if (!value.isEmpty()) {
                    records.add(new ExampleRecord(row, value));
                }
            }
        }
        return List.copyOf(records);
    }
}
