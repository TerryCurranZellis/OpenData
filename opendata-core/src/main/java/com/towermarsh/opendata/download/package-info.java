/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/**
 * Download abstractions and HTTP downloader implementations.
 *
 * <h2>Classes</h2>
 * <ul>
 * <li>{@link HttpDataDownloader} &mdash; Facade for {@link DataDownloader} delegating to shared transport.</li>
 * <li>{@link JdkHttpTransport} &mdash; Shared HTTP GET and staged file transfer engine.</li>
 * </ul>
 *
 * <h2>Records</h2>
 * <ul>
 * <li>{@link DownloadResult} &mdash; Immutable download outcome.</li>
 * <li>{@link HttpDownloadOptions} &mdash; Immutable HTTP download settings.</li>
 * </ul>
 *
 * <h2>Interfaces</h2>
 * <ul>
 * <li>{@link DataDownloader} &mdash; Defines the contract for downloading OpenData files.</li>
 * </ul>
 *
 * @author Terry Curran
 * @version 4.5.1
 */
package com.towermarsh.opendata.download;
