/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/**
 * HTML link discovery and coordination through the shared HTTP transport.
 *
 * <h2>Classes</h2>
 * <ul>
 * <li>{@link HtmlLinkDiscoveryStrategy} &mdash; Downloads an HTML landing page, discovers a matching file link and streams the resolved resource to disk.</li>
 * <li>{@link com.towermarsh.opendata.foundation.HttpRequests} &mdash; Applies the standard User-Agent and preserves other endpoint headers.</li>
 * <li>{@link HtmlLinkResolver} &mdash; Resolves a downloadable link from an already-downloaded HTML document.</li>
 * </ul>
 *
 * <h2>Records</h2>
 * <ul>
 * <li>{@link com.towermarsh.opendata.transport.ResolvedDownload} &mdash; Result of resolving and downloading one remote resource.</li>
 * </ul>
 *
 * @author Terry Curran
 * @version 4.5.1
 */
package com.towermarsh.opendata.download.strategy;
