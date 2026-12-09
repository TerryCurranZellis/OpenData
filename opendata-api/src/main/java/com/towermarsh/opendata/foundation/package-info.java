/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/**
 * Stable, dependency-free validation and formatting helpers shared across the
 * OpenData application and provider implementations.
 *
 * <h2>Records</h2>
 * <ul>
 * <li>{@link HttpRetryPolicy} &mdash; Bounded HTTP retry configuration.</li>
 * <li>{@link ApplicationIdentity} &mdash; shared application name, version and HTTP identity.</li>
 * </ul>
 *
 * <h2>Utility classes</h2>
 * <ul>
 * <li>{@link com.towermarsh.opendata.foundation.CollectionCopies}
 * &mdash; creates immutable copies of nullable collection values.</li>
 * <li>{@link com.towermarsh.opendata.foundation.DiscoveryTextNormalizer}
 * &mdash; normalises web discovery text, terms and extensions.</li>
 * <li>{@link com.towermarsh.opendata.foundation.DurationFormatter}
 * &mdash; formats elapsed execution durations.</li>
 * <li>{@link com.towermarsh.opendata.foundation.ExceptionMessages}
 * &mdash; obtains stable exception cause messages.</li>
 * <li>{@link HttpRequests} &mdash; Shared HTTP GET retries and safe network diagnostics.</li>
 * <li>{@link com.towermarsh.opendata.foundation.PropertyParsers}
 * &mdash; converts shared property text and boolean aliases.</li>
 * <li>{@link com.towermarsh.opendata.foundation.SqlNames}
 * &mdash; validates and quotes SQL Server identifiers.</li>
 * <li>{@link com.towermarsh.opendata.foundation.ValidationRules}
 * &mdash; validates text, numeric ranges, dates, typed values and unique keys.</li>
 * </ul>
 *
 * @author Terry Curran
 * @since 4.1.0
 * @version 4.5.0
 */
package com.towermarsh.opendata.foundation;
