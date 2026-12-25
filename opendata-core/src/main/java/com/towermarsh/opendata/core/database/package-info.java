/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/**
 * SQL Server resource management and repository implementations owned by the core application module.
 * Typed repositories bind known national character columns explicitly. The generic map-based
 * repository retains its legacy destination-independent binding until a typed contract is available.
 *
 * <h2>Classes</h2>
 * <ul>
 * <li>{@link DatabaseConnectionManager} &mdash; Compatibility facade used by repositories to borrow pooled connections.</li>
 * <li>{@link DatabaseHealthCheck} &mdash; Performs a lightweight SQL Server identity and database check.</li>
 * <li>{@link SqlServerRepository} &mdash; SQL Server implementation of the application database repository.</li>
 * <li>{@link SQLServerResource} &mdash; Singleton SQL Server resource backed by Apache Commons DBCP.</li>
 * </ul>
 *
 * <h2>Interfaces</h2>
 * <ul>
 * <li>{@link DatabaseRepository} &mdash; Defines core database persistence operations.</li>
 * </ul>
 *
 * @author Terry Curran
 * @since 3.1.0
 * @version 4.6.0
 */
package com.towermarsh.opendata.core.database;
