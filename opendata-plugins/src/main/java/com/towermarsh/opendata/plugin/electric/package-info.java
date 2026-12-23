/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/**
 * Reusable NESO CKAN access, CSV parsing and typed configuration shared by the electricity plugins.
 *
 * <h2>Classes</h2>
 * <ul>
 * <li>{@link NesoCkanClient} &mdash; Discovers CKAN CSV resources using strict UTF-8 JSON metadata and downloads original resource bytes.</li>
 * <li>{@link NesoResourceReader} &mdash; Generic CSV observation filtering by date.</li>
 * <li>{@link NesoResourceDownloader} &mdash; Shared catalogue discovery and download.</li>
 * <li>{@link NesoCsv} &mdash; Common CSV parsing and exact decimal conversion.</li>
 * <li>{@link NesoMeasures} &mdash; Shared SQL decimal precision and scale validation.</li>
 * </ul>
 *
 * <h2>Records</h2>
 * <ul>
 * <li>{@link NesoExtraction} &mdash; Downloaded resources and their working directory.</li>
 * <li>{@link NesoResource} &mdash; Resource metadata and local download path.</li>
 * <li>{@link NesoSettings} &mdash; Shared typed NESO plugin settings.</li>
 * </ul>
 *
 * @author Terry Curran
 * @since 3.1.0
 * @version 4.6.0
 */
package com.towermarsh.opendata.plugin.electric;
