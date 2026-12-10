/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/**
 * Adjustment-specific SQL Server persistence.
 *
 * <h2>Classes</h2>
 * <ul>
 * <li>{@link com.towermarsh.opendata.plugin.octopusadjustment.load.OctopusAdjustmentLoad}
 * &mdash; Dry-run and write-mode load boundary.</li>
 * <li>{@link com.towermarsh.opendata.plugin.octopusadjustment.load.OctopusAdjustmentPersistenceRepository}
 * &mdash; Transactional business-data and completion-ledger persistence.</li>
 * </ul>
 *
 * <h2>Records</h2>
 * <ul>
 * <li>{@link com.towermarsh.opendata.plugin.octopusadjustment.load.com.towermarsh.opendata.common.database.jdbc.PersistenceResult}
 * &mdash; Insert, update and skip counts.</li>
 * </ul>
 *
 * @author Terry Curran
 * @version 4.5.0
 * @since 3.1.0
 */
package com.towermarsh.opendata.plugin.octopusadjustment.load;
