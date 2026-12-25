/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/**
 * JDK-only validation, conversion, temporal formatting, HTTP and filesystem helpers shared across API,
 * Core and provider implementations. Preserve the caller's chosen blank, null, trim and error policies.
 *
 * <h2>Records</h2>
 * <ul>
 * <li>{@link CurrencyResolution} &mdash; resolved currency and source/default provenance.</li>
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
 * <li>{@link CurrencyConstants} &mdash; reusable currency identities and explicit currency resolution.</li>
 * <li>{@link CurrencyFormatter} &mdash; UK monetary presentation with explicit currency and rounding.</li>
 * <li>{@link DurationConstants} &mdash; immutable, reusable fixed elapsed intervals.</li>
 * <li>{@link com.towermarsh.opendata.foundation.DurationFormatter}
 * &mdash; formats elapsed execution durations using legacy and predefined presentations.</li>
 * <li>{@link DurationFormat} &mdash; predefined duration presentation formats.</li>
 * <li>{@link MonetaryPrecision} &mdash; explicit monetary rounding and exact major/minor unit conversion.</li>
 * <li>{@link NumberFormatter} &mdash; UK integer and exact decimal presentation.</li>
 * <li>{@link ByteOrderMark} &mdash; recognised leading Unicode byte signatures.</li>
 * <li>{@link UnicodeText} &mdash; explicit Unicode validity, storage capacity and comparison operations.</li>
 * <li>{@link TextEncoding} &mdash; strict explicit charset conversion, document readers and BOM resolution.</li>
 * <li>{@link com.towermarsh.opendata.foundation.ExceptionMessages}
 * &mdash; obtains stable exception cause messages.</li>
 * <li>{@link HttpRequests} &mdash; Shared HTTP GET retries, strict network JSON decoding, charset declarations and safe diagnostics.</li>
 * <li>{@link DateTimeParsers} &mdash; Shared temporal parsing and formatting.</li>
 * <li>{@link FileOperations} &mdash; Shared file listing, hashing, publication and cleanup.</li>
 * <li>{@link DataValues} &mdash; parses, normalises and validates values, including exact SQL decimals and numeric ranges.</li>
 * <li>{@link com.towermarsh.opendata.foundation.SqlNames}
 * &mdash; validates and quotes SQL Server identifiers.</li>
 * </ul>
 *
 * @author Terry Curran
 * @since 4.1.0
 * @version 4.6.0
 */
package com.towermarsh.opendata.foundation;
