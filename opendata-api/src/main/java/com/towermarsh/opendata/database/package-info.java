/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/**
 * Shared database resource contracts exposed to plugins and reusable infrastructure.
 * Bind known national character columns using JDBC national string methods; retain
 * the original text and do not infer character type from Java String alone.
 *
 * <h2>Classes and utilities</h2>
 * <ul>
 * <li>{@link DatabaseAccessException} &mdash; Database access/persistence failures.</li>
 * <li>{@link DatabaseException} &mdash; Base unchecked database failure.</li>
 * <li>{@link UnavailableDatabaseResourceManager} &mdash; Shared fail-closed database resource for dry runs.</li>
 * <li>{@link JdbcBatchExecutor} &mdash; Shared typed batch execution with caller-owned transactions.</li>
 * <li>{@link AbstractJdbcUpsertAdapter} &mdash; Typed existence, insert and update adapter.</li>
 * <li>{@link JdbcCompletedFileKeys} &mdash; Completed source identity lookup.</li>
 * <li>{@link JdbcQueries} &mdash; Shared prepared-query, update and generated-key execution with caller-owned connections.</li>
 * <li>{@link JdbcTransactions} &mdash; Shared caller-owned transaction lifecycle.</li>
 * <li>{@link JdbcTransactionTemplate} &mdash; Borrowed connection transaction template.</li>
 * <li>{@link JdbcUpsertExecutor} &mdash; Generic record and prepared-statement upserts, including exact nullable decimal bindings.</li>
 * <li>{@link SqlBatchParser} &mdash; Splits SQL Server GO-delimited scripts.</li>
 * <li>{@link SqlScriptExecutor} &mdash; Strict UTF-8 loading and execution of SQL Server scripts.</li>
 * </ul>
 *
 * <h2>Records</h2>
 * <ul>
 * <li>{@link JdbcUpsertResult} &mdash; Inserted and updated record counts.</li>
 * <li>{@link PersistenceResult} &mdash; Provider persistence counts.</li>
 * <li>{@link DatabasePoolSnapshot} &mdash; Point-in-time pooled-connection utilisation values.</li>
 * </ul>
 *
 * <h2>Interfaces</h2>
 * <ul>
 * <li>{@link JdbcTransaction} &mdash; Typed transactional callback.</li>
 * <li>{@link JdbcConnectionCleanup} &mdash; Connection-scoped cleanup callback.</li>
 * <li>{@link JdbcUpsertAdapter} &mdash; Typed upsert operation contract.</li>
 * <li>{@link JdbcStatementBinder} &mdash; Typed prepared-statement parameter binding.</li>
 * <li>{@link SqlResourcePluginRegistrar} &mdash; Default resource-based plugin schema registration.</li>
 * <li>{@link DatabaseResourceManager} &mdash; Contract for borrowing, closing, and monitoring pooled JDBC resources.</li>
 * </ul>
 *
 * @author Terry Curran
 * @since 3.1.0
 * @version 4.6.0
 */
package com.towermarsh.opendata.database;
