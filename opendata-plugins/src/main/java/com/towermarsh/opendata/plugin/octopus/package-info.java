/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/**
 * Octopus Energy personal billing import plugin. Parses statement PDF files
 * and persists electricity and gas billing records. The root owns registration,
 * typed configuration, lifecycle orchestration and finalisation.
 * Shared statement processing remains in {@link com.towermarsh.opendata.plugin.octopus.common.transform}.
 *
 * <h2>Classes</h2>
 * <ul>
 * <li>{@link OctopusPlugin} &mdash; Plugin entry point.</li>
 * <li>{@link RegisterPlugin} &mdash; Plugin registration.</li>
 * <li>{@link OctopusInitialise} &mdash; Orchestrates the plugin pipeline.</li>
 * <li>{@link OctopusFinalise} &mdash; Performs finalisation and reporting.</li>
 * </ul>
 *
 * <h2>Records</h2>
 * <ul>
 * <li>{@link OctopusConfiguration} &mdash; Typed provider configuration.</li>
 * </ul>
 *
 * @author Terry Curran
 * @version 4.4.0
 */
package com.towermarsh.opendata.plugin.octopus;
