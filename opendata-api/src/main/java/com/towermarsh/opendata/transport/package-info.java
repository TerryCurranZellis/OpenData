/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/**
 * JDK-only HTTP transport and HTML discovery contracts, policy and downloaded-file metadata.
 * <ul>
 * <li>{@link HttpTransport} &mdash; Text, bytes and staged file downloads.</li>
 * <li>{@link HttpTransportOptions} &mdash; Retry, redirect and status policies.</li>
 * <li>{@link HtmlDiscoveryService} &mdash; Configured static HTML link selection and download.</li>
 * <li>{@link ResolvedDownload} &mdash; Final source URI and local file provenance.</li>
 * </ul>
 * Core owns the shared implementations; providers supply endpoint and selection policy.
 *
 * @author Terry Curran
 * @version 4.5.1
 */
package com.towermarsh.opendata.transport;
