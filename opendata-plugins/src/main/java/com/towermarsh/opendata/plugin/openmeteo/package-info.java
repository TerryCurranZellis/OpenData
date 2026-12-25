/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/**
 * Open-Meteo plugin entry points, registration, typed configuration and lifecycle orchestration.
 * Extraction, transformation and loading remain in their respective subpackages.
 *
 * <h2>Classes</h2>
 * <ul>
 * <li>{@link OpenMeteoPlugin} &mdash; Plugin entry point.</li>
 * <li>{@link RegisterPlugin} &mdash; Plugin registration.</li>
 * <li>{@link OpenMeteoInitialise} &mdash; Controls the plugin flow.</li>
 * <li>{@link OpenMeteoFinalise} &mdash; Cleanup and final reporting.</li>
 * <li>{@link OpenMeteoNumbers} &mdash; Exact decimal and bounded weather numeric contracts.</li>
 * </ul>
 *
 * <h2>Records</h2>
 * <ul>
 * <li>{@link OpenMeteoConfiguration} &mdash; Typed API and persistence configuration.</li>
 * </ul>
 *
 * @author Terry Curran
 * @version 4.6.0
 */
package com.towermarsh.opendata.plugin.openmeteo;
