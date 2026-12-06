/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/**
 * Shared validation contracts, typed plugin-property parsing, and reusable
 * validation rules from the API module.
 *
 * <h2>Classes</h2>
 * <ul>
 * <li>{@link PluginPropertyValues} &mdash; Provides typed required, defaulted and optional plugin property conversion using API property parsers.</li>
 * <li>{@link SqlIdentifiers} &mdash; Compatibility facade for API SQL identifier validation; existing plugin consumers remain until migration.</li>
 * </ul>
 *
 * <h2>Interfaces</h2>
 * <ul>
 * <li>{@link ValueParser} &mdash; Converts a textual configuration value into a typed value.</li>
 * </ul>
 *
 * @author Terry Curran
 * @version 4.5.0
 */
package com.towermarsh.opendata.validation;
