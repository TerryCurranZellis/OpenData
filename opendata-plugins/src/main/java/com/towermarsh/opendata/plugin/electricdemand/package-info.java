/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/**
 * Historic electricity demand ingestion plugin using the NESO source.
 *
 * The root also owns initialisation, lifecycle orchestration and final reporting.
 * <h2>Classes</h2>
 * <ul>
 * <li>{@link ElectricDemandPlugin} &mdash; Executes the demand ETL pipeline.</li>
 * <li>{@link RegisterPlugin} &mdash; Registers demand-specific SQL schema and tables.</li>
 * <li>{@link ElectricDemandInitialise} &mdash; Orchestrates the plugin pipeline.</li>
 * <li>{@link ElectricDemandFinalise} &mdash; Performs finalisation and reporting.</li>
 * </ul>
 *
 * @author Terry Curran
 * @since 4.1.0
 * @version 4.4.0
 */
package com.towermarsh.opendata.plugin.electricdemand;
