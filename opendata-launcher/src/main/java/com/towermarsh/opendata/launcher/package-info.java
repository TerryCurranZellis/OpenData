/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/**
 * Provides the executable entry point for the OpenData application.
 *
 * <p>
 * This package assembles the complete OpenData runtime through Maven
 * dependencies, allowing the core application and provider plugins to remain
 * independent of one another.</p>
 *
 * <p>
 * The launcher supports both command-line and graphical execution without
 * introducing provider dependencies into OpenData Core.</p>
 *
 * <h2>Classes</h2>
 * <ul>
 * <li>{@link com.towermarsh.opendata.launcher.OpenDataLauncher} - Provides the
 * main application entry point and delegates execution to OpenData Core.</li>
 * </ul>
 *
 * @author Terry Curran
 * @since 4.4.0
 * @version 4.4.0
 */
package com.towermarsh.opendata.launcher;
