/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.parsing;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Extracts text from a PDF without imposing a provider-specific document model.
 * Implementations own and close the PDF document. Returned text is detached and
 * may be empty. No OCR, table inference or business interpretation is implied.
 *
 * @author Terry Curran
 * @since 4.5.1
 * @version 4.5.1
 */
@FunctionalInterface
public interface PdfTextExtractorService {

    /**
     * Reads the complete text of a PDF using the framework's default extraction
     * order. Line separators are produced by the extraction engine, not
     * preserved PDF source bytes.
     *
     * @param file source PDF
     * @return extracted text, never null
     * @throws IOException if the document cannot be read or opened without a
     * password
     */
    String extract(Path file) throws IOException;

    /**
     * Supplies a placeholder for contexts that do not use PDFs.
     *
     * @return service that rejects PDF extraction
     */
    static PdfTextExtractorService unavailable() {
        return file -> {
            throw new IOException("PDF text extraction service is not configured");
        };
    }
}
