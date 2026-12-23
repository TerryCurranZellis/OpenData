/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.parser;

import com.towermarsh.opendata.parsing.PdfTextExtractorService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Verifies real PDF extraction independently of any provider statement format.
 *
 * @author Terry Curran
 * @since 4.5.1
 * @version 4.6.0
 */
class PdfBoxTextExtractorTest {

    /** PDF text extraction implementation exercised by the tests. */
    private final PdfTextExtractorService extractor = new PdfBoxTextExtractor();

    /**
     * Verifies multiple pages, extraction order and document closure.
     */
    @Test
    void readsIndependentPages(@TempDir Path directory) throws IOException {
        var file = directory.resolve("generic.pdf");
        try (var document = new PDDocument()) {
            addPage(document, "Generic publication");
            addPage(document, "Second page");
            document.save(file.toFile());
        }
        var text = extractor.extract(file);
        assertEquals("Generic publication\nSecond page", text.strip().replace("\r\n", "\n"));
        Files.delete(file);
    }

    /**
     * Verifies a PDF with no text is not interpreted as a business record.
     */
    @Test
    void returnsBlankTextForBlankPage(@TempDir Path directory) throws IOException {
        var file = directory.resolve("blank.pdf");
        try (var document = new PDDocument()) {
            document.addPage(new PDPage());
            document.save(file.toFile());
        }
        assertTrue(extractor.extract(file).isBlank());
        Files.delete(file);
    }

    /**
     * Verifies corrupt and missing inputs fail with checked I/O errors.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsInvalidAndMissingFiles(@TempDir Path directory) throws IOException {
        var file = Files.writeString(directory.resolve("invalid.pdf"), "Not a PDF");
        assertThrows(IOException.class, () -> extractor.extract(file));
        Files.delete(file);
        assertThrows(IOException.class, () -> extractor.extract(file));
    }

    /**
     * Verifies documents requiring a password are not silently accepted.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsPasswordProtectedFile(@TempDir Path directory) throws IOException {
        var file = directory.resolve("protected.pdf");
        try (var document = new PDDocument()) {
            addPage(document, "Protected fixture");
            var policy = new StandardProtectionPolicy("owner-password", "reader-password", new AccessPermission());
            policy.setEncryptionKeyLength(128);
            document.protect(policy);
            document.save(file.toFile());
        }
        assertThrows(IOException.class, () -> extractor.extract(file));
        Files.delete(file);
    }

    /**
     * Adds a synthetic text page without using provider or customer data.
     *
     * @param document owning PDF document
     * @param text page text
     * @throws IOException if content cannot be written
     */
    private static void addPage(PDDocument document, String text) throws IOException {
        var page = new PDPage();
        document.addPage(page);
        try (var stream = new PDPageContentStream(document, page)) {
            stream.beginText();
            stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
            stream.newLineAtOffset(72, 700);
            stream.showText(text);
            stream.endText();
        }
    }

    /**
     * Tests PDF font-mapped text, rather than treating the PDF as a UTF-8 file.
     * The standard Helvetica font covers this Western European fixture.
     *
     * @param directory temporary fixture location
     * @throws IOException if the PDF cannot be created or extracted
     */
    @Test
    void preservesFontMappedCurrencyAndAccents(@TempDir Path directory) throws IOException {
        var file = directory.resolve("currency.pdf");
        var sample = "Café £123.45 €67.89 – résumé";
        try (var document = new PDDocument()) {
            addPage(document, sample);
            document.save(file.toFile());
        }
        assertEquals(sample, extractor.extract(file).strip());
    }
}
