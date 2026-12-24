/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.parser;

import com.towermarsh.opendata.parsing.PdfTextExtractorService;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Objects;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;

/**
 * Stateless PDFBox text extraction using the default stripper configuration. A
 * fresh document and stripper are used per call, including concurrent runs.
 * Native PDF font and character mappings determine extracted text; this service
 * does not transcode the binary input or normalise extracted text.
 *
 * @author Terry Curran
 * @since 4.5.1
 * @version 4.6.0
 */
public class PdfBoxTextExtractor implements PdfTextExtractorService {

    /**
     * Creates the PDFBox-backed text extraction service.
     */
    public PdfBoxTextExtractor() {
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String extract(Path file) throws IOException {
        Objects.requireNonNull(file, "file");
        try (var document = Loader.loadPDF(file.toFile())) {
            return new PDFTextStripper().getText(document);
        }
    }
}
