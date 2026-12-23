/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.octopus.transform;

import static com.towermarsh.opendata.foundation.NumberFormatter.formatInteger;
import com.towermarsh.opendata.plugin.octopus.common.extract.ExtractedOctopusStatement;
import com.towermarsh.opendata.plugin.octopus.common.transform.OctopusParseResult;
import com.towermarsh.opendata.plugin.octopus.common.transform.OctopusStatementParser;
import com.towermarsh.opendata.plugin.octopus.common.transform.model.ElectricityRecord;
import com.towermarsh.opendata.plugin.octopus.common.transform.model.GasRecord;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Transforms a complete extraction batch without rereading its PDF files.
 * @author Terry Curran
 * @version 4.6.0
 */
public class OctopusTransform {

    /** Creates the statement transformation stage. */
    public OctopusTransform() {
    }
    /** Logger for transformed statement and billing record counts. */
    protected static final Logger LOGGER = Logger.getLogger(OctopusTransform.class.getName());

    /**
     * Parses all extracted statements without reopening their PDF files.
     *
     * @param statements extracted statements with their provenance
     * @return combined electricity, gas and source statement records
     */
    public OctopusParseResult transform( List<ExtractedOctopusStatement> statements) {
        Objects.requireNonNull(statements, "statements");
        var electricity = new ArrayList<ElectricityRecord>();
        var gas = new ArrayList<GasRecord>();
        for (var statement : statements) {
            var result = OctopusStatementParser.parseExtracted(
                    statement.text(), statement.fileName(), statement.statementDate());
            electricity.addAll(result.electricityRecords());
            gas.addAll(result.gasRecords());
        }
        LOGGER.log(Level.INFO, () -> "Octopus transform: %s file(s), %s electricity record(s), %s gas record(s)"
                .formatted(formatInteger(statements.size()), formatInteger(electricity.size()), formatInteger(gas.size())));
        return new OctopusParseResult(electricity, gas, statements);
    }
}
