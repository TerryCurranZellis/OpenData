/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.gui;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import javafx.stage.Window;

/**
 * Opens the compiled Windows HTML Help file when it is available and falls back
 * to the built-in JavaFX help viewer otherwise.
 *
 * <p>
 * The resolver supports both a source-tree execution and a jpackage image. The
 * packaged form expects the CHM below an {@code app/help} directory beside the
 * application JAR.</p>
 *
 * @author Terry Curran
 * @since 3.0.0
 * @version 4.6.0
 */
final class OpenDataHelpLauncher {

    /**
     * Class logger for Help launch diagnostics.
     */
    private static final Logger LOGGER = Logger.getLogger(OpenDataHelpLauncher.class.getName());

    /**
     * Filename of the compiled Windows user guide.
     */
    static final String HELP_FILE_NAME = "OpenData-User-Guide.chm";

    /**
     * Shows OpenData help using compiled Windows Help when possible.
     *
     * @param owner owner of the JavaFX fallback dialog
     */
    static void show(Window owner) {
        if (isWindows(System.getProperty("os.name", ""))) {
            var helpFile = locateHelpFile(defaultRoots());
            if (helpFile.isPresent()) {
                try {
                    new ProcessBuilder("hh.exe", helpFile.orElseThrow().toString()).start();
                    return;
                } catch (IOException exception) {
                    LOGGER.log(Level.WARNING,
                            "Unable to open compiled Windows Help; using the JavaFX help viewer instead: {0}",
                            exception.getMessage());
                    LOGGER.log(Level.FINE, "Compiled Help launch failure details.", exception);
                }
            }
        }
        OpenDataInformationDialogs.showHelp(owner);
    }

    /**
     * Finds the first compiled Help file below the supplied roots.
     *
     * @param roots candidate roots in priority order
     * @return resolved Help file, or empty when none exists
     */
    static Optional<Path> locateHelpFile(List<Path> roots) {
        Objects.requireNonNull(roots, "roots");
        // Prefer explicitly installed Help beside the application JAR.
        for (var root : roots) {
            if (root == null) {
                continue;
            }
            var direct = root.toAbsolutePath().normalize()
                    .resolve("help").resolve(HELP_FILE_NAME);
            if (Files.isRegularFile(direct)) {
                return Optional.of(direct);
            }
        }

        // A Maven/NetBeans launch may start inside a module or target/classes.
        // Only search generated documentation under an OpenData checkout.
        for (var root : roots) {
            if (root == null) {
                continue;
            }
            for (var directory = root.toAbsolutePath().normalize();
                    directory != null; directory = directory.getParent()) {
                var build = directory.resolve("docs").resolve("build");
                if (!directory.equals(root.toAbsolutePath().normalize())
                        && !Files.isRegularFile(directory.resolve("docs")
                                .resolve("manifests").resolve("UserGuide.json"))) {
                    continue;
                }
                var generated = build.resolve(HELP_FILE_NAME);
                if (Files.isRegularFile(generated)) {
                    return Optional.of(generated);
                }
                var compiled = build.resolve("help").resolve("UserGuide")
                        .resolve(HELP_FILE_NAME);
                if (Files.isRegularFile(compiled)) {
                    return Optional.of(compiled);
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Returns whether the supplied operating-system name represents Windows.
     *
     * @param osName operating-system name
     * @return true for Windows
     */
    static boolean isWindows(String osName) {
        return Objects.requireNonNullElse(osName, "")
                .toLowerCase(Locale.ROOT)
                .startsWith("windows");
    }

    /**
     * Default roots.
     *
     * @return result of default roots
     */
    private static List<Path> defaultRoots() {
        var roots = new LinkedHashSet<Path>();
        applicationCodeLocation().ifPresent(location -> {
            roots.add(location);
            var parent = location.getParent();
            if (parent != null) {
                roots.add(parent);
            }
        });
        roots.add(Path.of(System.getProperty("user.dir", ".")));
        return new ArrayList<>(roots);
    }

    /**
     * Application code location.
     *
     * @return result of application code location
     */
    private static Optional<Path> applicationCodeLocation() {
        try {
            var codeSource = OpenDataHelpLauncher.class
                    .getProtectionDomain()
                    .getCodeSource();
            if (codeSource == null || codeSource.getLocation() == null) {
                return Optional.empty();
            }
            var location = Path.of(codeSource.getLocation().toURI())
                    .toAbsolutePath()
                    .normalize();
            return Optional.of(Files.isDirectory(location)
                    ? location
                    : location.getParent());
        } catch (URISyntaxException | RuntimeException exception) {
            LOGGER.log(Level.FINE, "Unable to resolve application code location.", exception);
            return Optional.empty();
        }
    }

    /**
     * Creates a open data help launcher instance.
     */
    private OpenDataHelpLauncher() {
        // Utility class.
    }
}
