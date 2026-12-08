/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/**
 * Octopus Energy adjustment statement import plugin. The root owns
 * registration, typed configuration, lifecycle orchestration and finalisation.
 * Extraction, transformation and loading remain in their respective subpackages.
 *
 * <h2>Classes</h2>
 * <ul>
 * <li>{@link OctopusAdjustmentPlugin} &mdash; Plugin entry point.</li>
 * <li>{@link RegisterPlugin} &mdash; Plugin registration.</li>
 * <li>{@link OctopusAdjustmentInitialise} &mdash; Orchestrates the plugin pipeline.</li>
 * <li>{@link OctopusAdjustmentFinalise} &mdash; Performs finalisation and reporting.</li>
 * </ul>
 *
 * <h2>Records</h2>
 * <ul>
 * <li>{@link OctopusAdjustmentConfiguration} &mdash; Typed provider configuration.</li>
 * </ul>
 *
 * @author Terry Curran
 * @version 4.4.0
 */
package com.towermarsh.opendata.plugin.octopusadjustment;
