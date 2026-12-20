/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/**
 * Transform step for the Octopus plugin.
 *
 * <p>Interprets previously extracted Octopus Energy statement text into validated
 * {@link com.towermarsh.opendata.plugin.octopus.common.transform.OctopusParseResult}
 * records ready for loading. Ordinary statement transformation does not reopen PDFs.
 *
 * <h2>Classes</h2>
 * <ul>
 * <li>{@link com.towermarsh.opendata.plugin.octopus.common.transform.OctopusStatementParser} &mdash; Extract energy data from Octopus energy statements.</li>
 * <li>{@link OctopusTransform} &mdash; Transforms a complete extraction batch without rereading its PDF files.</li>
 * </ul>
 *
 * <h2>Records</h2>
 * <ul>
 * <li>{@link com.towermarsh.opendata.plugin.octopus.common.transform.OctopusParseResult} &mdash; Combined records and source-file provenance produced by one transform batch.</li>
 * </ul>
 *
 * @author Terry Curran
 * @version 4.5.1
 */
package com.towermarsh.opendata.plugin.octopus.transform;
