/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import com.towermarsh.opendata.foundation.FileOperations;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Locates plugin definition property files in OpenData configuration folders.
 *
 * <p>
 * The deployment-style folder {@code config/plugins} is checked first. The
 * development source-tree fallbacks include the local
 * {@code src/main/resources/config/plugins} directory and the consolidated
 * {@code opendata-plugins/src/main/resources/config/plugins} directory beneath
 * the working directory and its parent. Legacy provider directories remain
 * supported during migration. This lets GUI registration discover definitions
 * from a development checkout. The classpath index file is deliberately
 * ignored: GUI registration discovers complete {@code *.properties} definitions
 * directly.</p>
 *
 * @author Terry Curran
 * @since 3.0.0
 * @version 4.6.0
 */
public final class PluginConfigurationDirectoryScanner {

    /**
     * Classpath catalogue filename excluded from external definition discovery.
     */
    private static final String INDEX_FILE = "index.properties";

    /**
     * Checks whether plugin properties file.
     *
     * @param path target path
     * @return result of is plugin properties file
     */
    private static boolean isPluginPropertiesFile(Path path) {
        var fileName = path.getFileName();
        if (fileName == null) {
            return false;
        }
        var filename = fileName.toString().toLowerCase(Locale.ROOT);
        return filename.endsWith(".properties")
                && !INDEX_FILE.equals(filename);
    }

    /**
     * Default directories.
     *
     * @return result of default directories
     */
    private static List<Path> defaultDirectories() {
        var workingDirectory = Path.of(System.getProperty("user.dir"))
                .toAbsolutePath().normalize();
        var result = new ArrayList<Path>();
        result.add(workingDirectory.resolve("config").resolve("plugins"));
        result.add(sourceDirectory(workingDirectory));
        addPluginSourceDirectories(result, workingDirectory.resolve("opendata-plugins"));
        var parent = workingDirectory.getParent();
        if (parent != null) {
            addPluginSourceDirectories(result, parent.resolve("opendata-plugins"));
            var parentFileName = parent.getFileName();
            if (parentFileName != null
                    && "opendata-plugins".equals(parentFileName.toString())) {
                addPluginSourceDirectories(result, parent);
            }
        }
        return List.copyOf(result);
    }

    /**
     * Add plugin source directories.
     *
     * @param directories input directories
     * @param pluginsRoot input plugins root
     */
    private static void addPluginSourceDirectories(
            List<Path> directories,
            Path pluginsRoot) {
        if (!Files.isDirectory(pluginsRoot)) {
            return;
        }
        directories.add(sourceDirectory(pluginsRoot));
        try {
            FileOperations.listEntries(pluginsRoot, Files::isDirectory, Comparator.naturalOrder()).stream()
                    .map(PluginConfigurationDirectoryScanner::sourceDirectory)
                    .forEach(directories::add);
        } catch (IOException exception) {
            throw new ConfigurationException(
                    "Unable to scan plugin projects directory: " + pluginsRoot,
                    exception);
        }
    }

    /**
     * Source directory.
     *
     * @param moduleRoot input module root
     * @return result of source directory
     */
    private static Path sourceDirectory(Path moduleRoot) {
        return moduleRoot.resolve("src").resolve("main").resolve("resources")
                .resolve("config").resolve("plugins");
    }

    /**
     * Normalized, distinct configuration directories in search order.
     */
    private final List<Path> directories;

    /**
     * Creates a scanner using the standard runtime and development locations.
     */
    public PluginConfigurationDirectoryScanner() {
        this(defaultDirectories());
    }

    /**
     * Creates a scanner using explicit directories, primarily for tests.
     *
     * @param directories configuration directories in search order
     */
    public PluginConfigurationDirectoryScanner(List<Path> directories) {
        Objects.requireNonNull(directories, "directories");
        this.directories = directories.stream()
                .map(path -> Objects.requireNonNull(path, "directory")
                        .toAbsolutePath().normalize())
                .distinct()
                .toList();
    }

    /**
     * Returns the directories searched for plugin definitions.
     *
     * @return immutable directory list
     */
    public List<Path> directories() {
        return List.copyOf(new ArrayList<>(directories));
    }

    /**
     * Finds property files in the configured directories.
     *
     * <p>
     * Files are returned deterministically by directory search order and
     * filename. A physical path encountered more than once is returned only
     * once.</p>
     *
     * @return immutable list of plugin property files
     */
    public List<Path> scan() {
        var result = new LinkedHashSet<Path>();
        for (var directory : directories) {
            if (!Files.isDirectory(directory)) {
                continue;
            }
            try {
                FileOperations.listFiles(directory, PluginConfigurationDirectoryScanner::isPluginPropertiesFile,
                        Comparator.naturalOrder()).stream()
                        .map(path -> path.toAbsolutePath().normalize())
                        .forEach(result::add);
            } catch (IOException exception) {
                throw new ConfigurationException(
                        "Unable to scan plugin configuration directory: " + directory,
                        exception);
            }
        }
        return List.copyOf(result);
    }

}
