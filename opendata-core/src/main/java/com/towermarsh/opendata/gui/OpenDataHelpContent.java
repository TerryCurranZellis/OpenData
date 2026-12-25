/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.gui;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Loads the built-in JavaFX help overview when compiled Windows Help is
 * unavailable.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
final class OpenDataHelpContent {

    /**
     * Classpath resource containing the built-in Help overview.
     */
    private static final String RESOURCE = "OpenDataHelp.txt";

    /**
     * Reads the bundled UTF-8 Help overview or returns a readable fallback
     * diagnostic.
     *
     * @return Help content or a resource-unavailable message
     */
    static String load() {
        try (InputStream input = OpenDataHelpContent.class.getResourceAsStream(RESOURCE)) {
            if (input == null) {
                return "OpenData help content is not available.";
            }
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            return "OpenData help content could not be loaded: " + exception.getMessage();
        }
    }

    /**
     * Prevents construction of the help-resource utility.
     */
    private OpenDataHelpContent() {
    }
}
