/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/**
 * Immutable Octopus statement consumption and billing models.
 *
 * <h2>Classes</h2>
 * <ul>
 * <li>{@link BillingRecordValidation} &mdash; Shared text and exact SQL decimal validation for both ledgers.</li>
 * </ul>
 * <h2>Records</h2>
 * <ul>
 * <li>{@link ElectricityRecord} &mdash; An exact decimal electricity billing row.</li>
 * <li>{@link GasRecord} &mdash; An exact decimal gas billing row.</li>
 * </ul>
 *
 * @author Terry Curran
 * @since 4.1.0
 * @version 4.6.0
 */
package com.towermarsh.opendata.plugin.octopus.common.transform.model;
