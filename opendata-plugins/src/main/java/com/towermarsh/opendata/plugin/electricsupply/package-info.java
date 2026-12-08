/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/**
 * Historic electricity generation and supply-mix plugin using the NESO source.
 *
 * The root also owns initialisation, lifecycle orchestration and final reporting.
 * <h2>Classes</h2>
 * <ul>
 * <li>{@link ElectricSupplyPlugin} &mdash; Executes the electricity supply ETL pipeline.</li>
 * <li>{@link RegisterPlugin} &mdash; Registers supply-specific SQL schema and tables.</li>
 * <li>{@link ElectricSupplyInitialise} &mdash; Orchestrates the plugin pipeline.</li>
 * <li>{@link ElectricSupplyFinalise} &mdash; Performs finalisation and reporting.</li>
 * </ul>
 *
 * @author Terry Curran
 * @since 4.1.0
 * @version 4.4.0
 */
package com.towermarsh.opendata.plugin.electricsupply;
