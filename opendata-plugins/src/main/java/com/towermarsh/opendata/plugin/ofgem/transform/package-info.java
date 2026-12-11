/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/**
 * Transformation support for Ofgem price-cap datasets.
 *
 *
 * <h2>Classes</h2>
 * <ul>
 * <li>{@link OfgemWorkbookDataValidator} &mdash; Validates invariants that span multiple extracted Ofgem price-cap rows.</li>
 * </ul>
 *
 * <h2>Enums</h2>
 * <ul>
 * <li>{@link OfgemPaymentMethod} &mdash; Workbook payment headings mapped to shared energy payment categories.</li>
 * <li>{@link OfgemRegion} &mdash; Charge-restriction regions.</li>
 * <li>{@link OfgemConsumptionBasis} &mdash; Consumption bases.</li>
 * </ul>
 *
 * <h2>Records</h2>
 * <ul>
 * <li>{@link OfgemPriceCapLevel} &mdash; One annual cap level from the Ofgem "1a Levelised DTC" worksheet.</li>
 * <li>{@link OfgemPriceCapPeriod} &mdash; Effective period represented by an Ofgem price-cap workbook.</li>
 * <li>{@link OfgemPriceCapWorkbookData} &mdash; Typed result extracted from one Ofgem price-cap workbook.</li>
 * </ul>
 *
 * @author Terry Curran
 * @version 4.5.0
 */
package com.towermarsh.opendata.plugin.ofgem.transform;
