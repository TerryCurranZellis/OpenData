/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/**
 * Workbook extraction for Ofgem price-cap source files under the fixed GBP dataset contract.
 *
 * <h2>Classes</h2>
 * <ul>
 * <li>{@link OfgemPriceCapWorkbookExtractor} &mdash; Validates displayed Annex 9 amounts, with numeric comparison diagnostics.</li>
 * <li>{@link OfgemWorkbookDownloader} &mdash; Ofgem-specific discovery, download, and optional source-file archiving.</li>
 * </ul>
 *
 * <h2>Enums</h2>
 * <ul>
 * <li>{@link OfgemOutputColumn} &mdash; fixed Annex 9 output-column mappings.</li>
 * </ul>
 *
 * <p>Published display amounts are retained; numeric differences are classified for diagnostics only.</p>
 *
 * @author Terry Curran
 * @version 4.6.0
 */
package com.towermarsh.opendata.plugin.ofgem.extract;
