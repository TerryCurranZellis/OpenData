/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/**
 * Electricity supply-mix CSV parsing and record transformation.
 *
 * <h2>Classes</h2>
 * <ul>
 * <li>{@link ElectricSupplyTransform} &mdash; Transforms NESO CSV records into generation data.</li>
 * </ul>
 *
 * <h2>Records</h2>
 * <ul>
 * <li>{@link GenerationMixRecord} &mdash; One half-hourly generation-mix observation with nullable exact decimal measures.</li>
 * </ul>
 *
 * @author Terry Curran
 * @since 3.1.0
 * @version 4.6.0
 */
package com.towermarsh.opendata.plugin.electricsupply.transform;
