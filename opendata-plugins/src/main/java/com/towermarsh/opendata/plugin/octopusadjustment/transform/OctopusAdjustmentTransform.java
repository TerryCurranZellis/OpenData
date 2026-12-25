/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.octopusadjustment.transform;

import static com.towermarsh.opendata.foundation.NumberFormatter.formatInteger;
import com.towermarsh.opendata.plugin.octopus.common.transform.OctopusStatementParser;
import com.towermarsh.opendata.parsing.PdfTextExtractorService;
import com.towermarsh.opendata.plugin.octopus.common.transform.model.ElectricityRecord;
import com.towermarsh.opendata.plugin.octopus.common.transform.model.GasRecord;
import com.towermarsh.opendata.plugin.octopusadjustment.extract.ExtractedOctopusAdjustment;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Parses adjustment PDFs using the existing public Octopus statement parser.
 *
 * <p>
 * {@link OctopusStatementParser#parseAllFromFile(java.nio.file.Path, PdfTextExtractorService)}
 * reads each PDF once, derives bill dates and bill periods from document
 * content, and returns the same validated electricity and gas records used by
 * the ordinary Octopus plugin.</p>
 *
 * @author Terry Curran
 * @version 4.6.0
 * @since 3.1.0
 */
public class OctopusAdjustmentTransform {

    /** Creates the adjustment PDF transformation stage. */
    public OctopusAdjustmentTransform() {
    }

    /** Logger for transformed adjustment file and record counts. */
    protected static final Logger LOGGER = Logger.getLogger(OctopusAdjustmentTransform.class.getName());

    /**
     * Transforms all extracted adjustment PDFs.
     *
     * @param sources source adjustment PDFs
     * @param pdfTextExtractor injected PDF text service
     * @return parsed adjustment batch
     * @throws IOException if a PDF cannot be read
     * @since 3.1.0
     */
    public OctopusAdjustmentParseResult transform(
            List<ExtractedOctopusAdjustment> sources, PdfTextExtractorService pdfTextExtractor) throws IOException {
        Objects.requireNonNull(sources, "sources");
        Objects.requireNonNull(pdfTextExtractor, "pdfTextExtractor");

        List<ElectricityRecord> electricity = new ArrayList<>();
        List<GasRecord> gas = new ArrayList<>();
        for (var source : sources) {
            Objects.requireNonNull(source, "source");
            var parsed = OctopusStatementParser.parseAllFromFile(source.path(), pdfTextExtractor);
            electricity.addAll(parsed.electricityRecords());
            gas.addAll(parsed.gasRecords());
        }

        LOGGER.log(Level.INFO, () -> "Octopus adjustment transform: files=%s, electricity=%s, gas=%s"
                .formatted(formatInteger(sources.size()), formatInteger(electricity.size()), formatInteger(gas.size())));
        return new OctopusAdjustmentParseResult(electricity, gas, sources);
    }
}
