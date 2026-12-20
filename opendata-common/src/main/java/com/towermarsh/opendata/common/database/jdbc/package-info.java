/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/**
 * Shared JDBC transaction and typed upsert infrastructure.
 *
 * <p>Plugin repositories retain their own SQL and schema knowledge while this
 * package supplies the common execution mechanics. Batch execution and typed binding
 * are owned by {@link com.towermarsh.opendata.database.JdbcBatchExecutor} in API.</p>
 *
 * <h2>Classes</h2>
 * <ul>
 * <li>{@link AbstractJdbcUpsertAdapter} &mdash; Generic prepared-statement upsert control flow.</li>
 * <li>{@link JdbcCompletedFileKeys} &mdash; Reads completed file identities from provider tables.</li>
 * <li>{@link JdbcTransactions} &mdash; Internal shared transaction lifecycle.</li>
 * <li>{@link JdbcTransactionTemplate} &mdash; Provides consistent JDBC transaction, rollback, and pooled-session cleanup.</li>
 * <li>{@link JdbcUpsertExecutor} &mdash; Runs typed upserts with adapters or prepared update/insert binders; supports nullable decimals.</li>
 * </ul>
 *
 * <h2>Records</h2>
 * <ul>
 * <li>{@link JdbcUpsertResult} &mdash; Summary of one generic JDBC upsert operation.</li>
 * <li>{@link PersistenceResult} &mdash; shared provider persistence counts and conversion to execution metrics.</li>
 * </ul>
 *
 * <h2>Interfaces</h2>
 * <ul>
 * <li>{@link JdbcConnectionCleanup} &mdash; Removes connection-scoped state before a pooled JDBC connection is returned.</li>
 * <li>{@link JdbcTransaction} &mdash; Database work executed inside one JDBC transaction.</li>
 * <li>{@link JdbcUpsertAdapter} &mdash; Defines record-specific existence, insert, and update operations.</li>
 * </ul>
 *
 * @author Terry Curran
 * @since 3.0.0
 * @version 4.5.1
 */
package com.towermarsh.opendata.common.database.jdbc;
