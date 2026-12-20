/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.octopusadjustment.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.nio.file.Path;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicInteger;
import com.towermarsh.opendata.plugin.octopusadjustment.extract.ExtractedOctopusAdjustment;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertSame;
import com.towermarsh.opendata.parsing.PdfTextExtractorService;
import org.junit.jupiter.api.Test;

/** Tests adjustment transform batch behaviour that does not require a PDF fixture.
 * @author Terry Curran
 * @version 4.5.1
 */
class OctopusAdjustmentTransformTest {

    /**
     * Verifies that the implementation empty source batch produces empty result.
     *
     * @throws Exception if empty source batch produces empty result fails
     */
    @Test
    void emptySourceBatchProducesEmptyResult() throws Exception {
        var result = new OctopusAdjustmentTransform().transform(List.of(), PdfTextExtractorService.unavailable());

        assertEquals(0, result.totalRecords());
        assertEquals(0, result.sources().size());
        assertEquals(0, result.electricityRecords().size());
        assertEquals(0, result.gasRecords().size());
    }
    /** Verifies the adjustment path extracts once and retains its source provenance. */
    @Test
    void delegatesOncePerAdjustment() throws IOException {
        var source = new ExtractedOctopusAdjustment(Path.of("account-bill.pdf"), "account-bill.pdf", "a".repeat(64), 10);
        var calls = new AtomicInteger();
        var result = new OctopusAdjustmentTransform().transform(List.of(source), file -> {
            assertEquals(source.path(), file);
            calls.incrementAndGet();
            return "";
        });
        assertEquals(1, calls.get());
        assertEquals(List.of(source), result.sources());
        assertEquals(0, result.totalRecords());
    }

    /** Verifies extraction failures are propagated to the pipeline. */
    @Test
    void propagatesPdfFailure() {
        var source = new ExtractedOctopusAdjustment(Path.of("account-bill.pdf"), "account-bill.pdf", "a".repeat(64), 10);
        var cause = new IOException("invalid PDF");
        var failure = assertThrows(IOException.class,
                () -> new OctopusAdjustmentTransform().transform(List.of(source), file -> { throw cause; }));
        assertSame(cause, failure);
    }
}
