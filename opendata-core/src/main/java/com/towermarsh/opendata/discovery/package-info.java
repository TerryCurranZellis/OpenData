/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/**
 * Shared HTML parsing, strict response decoding, charset declaration checks,
 * link discovery models and selection strategies.
 *
 * <h2>Classes</h2>
 * <ul>
 * <li>{@link HighestScoringLinkSelector} &mdash; Selects the candidate that best matches configured preferred terms.</li>
 * <li>{@link JsoupHtmlLinkDiscoverer} &mdash; Single Jsoup implementation of framework and provider HTML discovery.</li>
 * </ul>
 *
 * <h2>Records</h2>
 * <ul>
 * <li>{@link DiscoveredLink} &mdash; A resolved hyperlink discovered on a source web page.</li>
 * <li>{@link LinkDiscoveryRequest} &mdash; Immutable criteria used to discover candidate dataset links.</li>
 * </ul>
 *
 * <h2>Interfaces</h2>
 * <ul>
 * <li>{@link DiscoveredLinkSelector} &mdash; Selects one download link from a set of discovered candidates.</li>
 * <li>{@link HtmlLinkDiscoverer} &mdash; Finds dataset links on HTML pages.</li>
 * <li>{@link com.towermarsh.opendata.transport.HtmlDiscoveryService} &mdash; Configured provider discovery contract.</li>
 * </ul>
 *
 * @author Terry Curran
 * @version 4.6.0
 */
package com.towermarsh.opendata.discovery;
