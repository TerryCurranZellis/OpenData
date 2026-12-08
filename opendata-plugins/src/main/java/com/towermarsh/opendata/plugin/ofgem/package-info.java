/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/**
 * Ofgem price cap plugin entry points, registration, typed configuration and
 * lifecycle orchestration. Extraction, transformation and loading remain
 * in their respective subpackages.
 *
 * <h2>Classes</h2>
 * <ul>
 * <li>{@link OfgemPlugin} &mdash; Plugin entry point.</li>
 * <li>{@link RegisterPlugin} &mdash; Plugin registration.</li>
 * <li>{@link OfgemInitialise} &mdash; Orchestrates the plugin pipeline.</li>
 * <li>{@link OfgemFinalise} &mdash; Performs finalisation and reporting.</li>
 * </ul>
 *
 * <h2>Records</h2>
 * <ul>
 * <li>{@link OfgemConfiguration} &mdash; Typed provider configuration.</li>
 * </ul>
 *
 * @author Terry Curran
 * @version 4.4.0
 */
package com.towermarsh.opendata.plugin.ofgem;
