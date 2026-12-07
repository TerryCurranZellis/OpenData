/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.common.csv;

import java.io.StringReader;
import java.math.BigDecimal;
import org.apache.commons.csv.CSVFormat;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests generic CSV field conversion.
 *
 * @author Terry Curran
 * @version 4.5.0
 */
class CsvFieldsTest {

    /** Verifies ordered aliases, exact decimal conversion and missing values. */
    @Test
    void convertsTypedFields() throws Exception {
        try (var parser = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).get()
                .parse(new StringReader("first,second,empty\n 1.2300 ,2,\n"))) {
            var row = parser.iterator().next();
            assertEquals(new BigDecimal("1.2300"),
                    CsvFields.nullable(row, String::isBlank, BigDecimal::new, "first", "second"));
            var result = CsvFields.nullable(row, String::isBlank, Integer::valueOf, "missing", "second");
            assertEquals(Integer.valueOf(2), result);
            assertNull(CsvFields.nullable(row, String::isBlank, Integer::valueOf, "empty"));
            assertThrows(IllegalArgumentException.class, () -> CsvFields.field(row, "missing"));
        }
    }
}
