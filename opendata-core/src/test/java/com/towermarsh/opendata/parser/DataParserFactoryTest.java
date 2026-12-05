/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.parser;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.towermarsh.opendata.exception.ImportException;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * @author Terry Curran
 * @version 4.4.0
 */
class DataParserFactoryTest {

    /**
     * Verifies that the implementation selects csv and excel parsers.
     *
     * @throws Exception if selects csv and excel parsers fails
     */
    @Test
    void selectsCsvAndExcelParsers() throws Exception {
        assertInstanceOf(CsvDataParser.class,
                DataParserFactory.forFile(Path.of("data.csv")));
        assertInstanceOf(ExcelDataParser.class,
                DataParserFactory.forFile(Path.of("data.xlsx")));
        assertInstanceOf(ExcelDataParser.class,
                DataParserFactory.forFile(Path.of("data.xls")));
    }

    /**
     * Verifies that the implementation rejects unsupported extension.
     */
    @Test
    void rejectsUnsupportedExtension() {
        assertThrows(ImportException.class,
                () -> DataParserFactory.forFile(Path.of("data.pdf")));
    }
}
