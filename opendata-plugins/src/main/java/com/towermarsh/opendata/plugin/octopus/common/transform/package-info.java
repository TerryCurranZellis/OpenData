/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/**
 * Shared Octopus statement parsing, explicit GBP charge validation and transformed-record aggregation.
 *
 * <h2>Classes</h2>
 * <ul>
 * <li>{@link OctopusStatementParser} &mdash; Parses statement text into energy charge records.</li>
 * </ul>
 *
 * <h2>Records</h2>
 * <ul>
 * <li>{@link OctopusParseResult} &mdash; Combines electricity, gas and statement provenance.</li>
 * </ul>
 *
 * @author Terry Curran
 * @since 4.1.0
 * @version 4.6.0
 */
package com.towermarsh.opendata.plugin.octopus.common.transform;
