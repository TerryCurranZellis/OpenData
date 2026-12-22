/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/**
 * Transformation support for Open-Meteo datasets.
 *
 * <h2>Classes</h2>
 * <ul>
 * <li>{@link OpenMeteoResponseValidator} &mdash; Validates the parallel daily arrays returned by Open-Meteo.</li>

 * <li>{@link OpenMeteoTransform} &mdash; Converts downloaded Open-Meteo JSON into validated database records.</li>
 * <li>{@link OpenMeteoTransformer} &mdash; Converts a validated Open-Meteo API response into domain records.</li>
 * </ul>
 *
 * <h2>Records</h2>
 * <ul>
 * <li>{@link DailyWeatherRecord} &mdash; One daily observation with exact decimal temperatures and coordinates.</li>
 * <li>{@link OpenMeteoResponse} &mdash; Jackson response model preserving exact numeric tokens.</li>
 * </ul>
 *
 * @author Terry Curran
 * @version 4.6.0
 */
package com.towermarsh.opendata.plugin.openmeteo.transform;
