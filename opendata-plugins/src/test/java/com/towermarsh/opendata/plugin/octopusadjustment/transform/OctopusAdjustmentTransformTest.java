/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.octopusadjustment.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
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
}
