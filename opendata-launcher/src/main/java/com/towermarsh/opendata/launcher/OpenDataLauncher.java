/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.launcher;

import com.towermarsh.opendata.OpenData;

/**
 * Application entry point for the complete OpenData runtime.
 *
 * @author Terry Curran
 * @since 4.4.0
 * @version 4.4.0
 */
public class OpenDataLauncher {

    private OpenDataLauncher() {
    }

    /**
     * Launch OpenData application
     * @param args no parameters on command line
     * @throws Exception failed to launch application
     */
    public static void main(String[] args) throws Exception {
        OpenData.main(args);
    }
}
