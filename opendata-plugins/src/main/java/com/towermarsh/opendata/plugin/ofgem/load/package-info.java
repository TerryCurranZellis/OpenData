/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/**
 * SQL Server persistence for Ofgem price-cap data.
 *
 * <h2>Classes</h2>
 * <ul>
 * <li>{@link OfgemLoad} &mdash; Loads transformed Ofgem records into the configured database tables.</li>
 * <li>{@link OfgemPersistenceRepository} &mdash; Transactional persistence with typed identifiers, counts and decimal amounts.</li>
 * </ul>
 *
 * <h2>Records</h2>
 * <ul>
 * <li>{@link com.towermarsh.opendata.database.PersistenceResult} &mdash; Persistence counts returned to the generic plugin coordinator.</li>
 * </ul>
 *
 * @author Terry Curran
 * @version 4.6.0
 */
package com.towermarsh.opendata.plugin.ofgem.load;
