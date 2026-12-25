/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.gui;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks main-window FXML and icon resources without starting the JavaFX
 * toolkit. Keyboard dispatch and disabled-state behaviour require desktop
 * acceptance.
 *
 * @author Terry Curran
 * @since 4.5.1
 * @version 4.6.0
 */
class OpenDataMainViewTest {

    /**
     * Verifies that moving each complete button preserves the intended action
     * and icon.
     */
    @Test
    void retainsActionBindingsInReorderedToolbar() throws IOException {
        var fxml = readView();
        var buttons = Pattern.compile("(?s)<Button fx:id=\"([^\"]+)\"[^>]*onAction=\"([^\"]+)\"[^>]*>(.*?)</Button>");
        var matches = buttons.matcher(fxml).results().toList();
        assertEquals(List.of(
                "exitButton:#onExit", "preferencesButton:#onSettings",
                "unregisterButton:#onUnregister", "registerButton:#onRegister",
                "disableButton:#onDisable", "enableButton:#onEnable",
                "dryRunButton:#onDryRun", "executeButton:#onExecute",
                "logButton:#onLogs", "aboutButton:#onAbout", "helpButton:#onHelp"),
                matches.stream().map(match -> match.group(1) + ":" + match.group(2)).toList());
        var icons = Map.of("exitButton", "exit", "preferencesButton", "preferences",
                "unregisterButton", "unregister", "registerButton", "register",
                "disableButton", "disable", "enableButton", "enable",
                "dryRunButton", "dryrun", "executeButton", "execute", "helpButton", "help");
        var keys = Map.of("exitButton", "Alt+X", "preferencesButton", "Alt+S",
                "unregisterButton", "Alt+U", "registerButton", "Alt+R",
                "disableButton", "Alt+D", "enableButton", "Alt+E",
                "dryRunButton", "Alt+Y", "executeButton", "Alt+P", "helpButton", "F1");
        for (var match : matches) {
            var id = match.group(1);
            if (icons.containsKey(id)) {
                assertTrue(match.group(3).contains("@icons/" + icons.get(id) + ".png"), id);
                assertTrue(match.group(3).contains("(" + keys.get(id) + ")"), id);
            }
        }
    }

    /**
     * Verifies that the additional shortcuts have their expected FXML menu
     * actions.
     *
     * @throws IOException if the main-view resource cannot be read
     */
    @Test
    void retainsExitSettingsAndSelectAllMenuBindings() throws IOException {
        var fxml = readView();
        assertTrue(fxml.contains("fx:id=\"exitMenuItem\" mnemonicParsing=\"false\" onAction=\"#onExit\""));
        assertTrue(fxml.contains("fx:id=\"settingsMenuItem\" mnemonicParsing=\"false\" onAction=\"#onSettings\""));
        assertTrue(fxml.contains("fx:id=\"selectAllMenuItem\" mnemonicParsing=\"false\" onAction=\"#onSelectAll\""));
    }

    /**
     * Verifies that the replacement Help PNG is transparent with a blue disc
     * and white question mark.
     */
    @Test
    void loadsNewHelpIcon() throws IOException {
        try (var stream = OpenDataMainViewTest.class.getResourceAsStream("icons/help.png")) {
            assertNotNull(stream);
            var image = ImageIO.read(stream);
            assertNotNull(image);
            assertEquals(48, image.getWidth());
            assertEquals(48, image.getHeight());
            assertEquals(0, image.getRGB(0, 0) >>> 24);
            assertEquals(0xff1976d2, image.getRGB(4, 24));
            assertEquals(0xffffffff, image.getRGB(24, 36));
        }
    }

    /**
     * Reads the packaged main view.
     *
     * @return FXML source
     * @throws IOException if the source cannot be read
     */
    private static String readView() throws IOException {
        try (var stream = OpenDataMainViewTest.class.getResourceAsStream("OpenDataMainView.fxml")) {
            assertNotNull(stream);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /**
     * Verifies the Details menu toggle and the independent status-bar label.
     *
     * @throws IOException if the main view cannot be read
     */
    @Test
    void exposesVerboseLoggingToggleAndStatus() throws IOException {
        var fxml = readView();
        var detailsMenu = fxml.substring(fxml.indexOf("text=\"Details\""), fxml.indexOf("text=\"Help\""));
        assertTrue(detailsMenu.contains("<CheckMenuItem fx:id=\"verboseLoggingMenuItem\""));
        assertTrue(detailsMenu.contains("onAction=\"#onVerboseLogging\" selected=\"false\""));
        assertTrue(detailsMenu.contains("text=\"Verbose Logging (FINE)\""));
        var statusBar = fxml.substring(fxml.indexOf("fx:id=\"statusBar\""));
        assertTrue(statusBar.contains("fx:id=\"verboseStatusLabel\" text=\"Verbose logging: OFF (INFO)\""));
    }
}
