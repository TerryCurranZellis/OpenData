/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import com.towermarsh.opendata.foundation.ApplicationIdentity;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

/**
 * Exports only release defaults into a new catalogue directory. This is not
 * an installation backup or a bootstrap file.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
public final class ConfigurationDefaultsExporter {

    /**
     * Exports selected packaged configuration without reading SQL Server.
     *
     * @param target new catalogue directory (must not exist)
     * @param application include operational application defaults
     * @param ids named packaged plugins
     * @param allPlugins select all packaged plugins
     * @return absolute catalogue directory
     * @throws IOException if the catalogue cannot be written
     */
    public Path export(Path target, boolean application, List<String> ids, boolean allPlugins) throws IOException {
        var catalogue = new ConfigurationCatalogue();
        var plugins = allPlugins ? catalogue.plugins().stream().map(plugin -> plugin.id()).toList()
                : List.copyOf(ids);
        if (!application && plugins.isEmpty()) {
            throw new ConfigurationException("No configuration selected for export.");
        }
        var registrations = plugins.stream().map(catalogue::plugin).toList();
        for (var registration : registrations) {
            validateId(registration.descriptor().id());
            validateReleaseValues(registration.properties());
        }
        var applicationDefaults = application ? catalogue.applicationDefaults() : Map.<String, String>of();
        validateReleaseValues(applicationDefaults);
        var destination = target.toAbsolutePath().normalize();
        var parent = destination.getParent();
        if (parent == null || Files.exists(destination, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Choose a new catalogue directory; existing directories are not overwritten.");
        }
        Files.createDirectories(parent);
        var staging = Files.createTempDirectory(parent, ".opendata-defaults-");
        try {
            if (application) {
                write(staging.resolve("application.properties"), applicationDefaults);
            }
            if (!registrations.isEmpty()) {
                var pluginDirectory = Files.createDirectory(staging.resolve("plugins"));
                for (var registration : registrations) {
                    write(pluginDirectory.resolve(registration.descriptor().id() + ".properties"),
                            registration.properties());
                }
            }
            write(staging.resolve("manifest.properties"), Map.of(
                    "catalogue.kind", "release-defaults",
                    "catalogue.format-version", "1",
                    "catalogue.application-version", ApplicationIdentity.current().version(),
                    "catalogue.created-at", Instant.now().toString(),
                    "catalogue.application-included", Boolean.toString(application),
                    "catalogue.plugins", String.join(",", plugins)));
            // No REPLACE_EXISTING: a concurrent export must not overwrite a catalogue.
            Files.move(staging, destination);
            return destination;
        } catch (IOException | RuntimeException exception) {
            try {
                deleteStaging(staging);
            } catch (IOException cleanup) {
                exception.addSuppressed(cleanup);
            }
            throw exception;
        }
    }

    /**
     * Writes one UTF-8 catalogue properties file without overwriting existing data.
     * @param file new file
     * @param values release properties
     * @throws IOException on write failure
     */
    private static void write(Path file, Map<String, String> values) throws IOException {
        var properties = new Properties();
        properties.putAll(values);
        try (var writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW)) {
            properties.store(writer, "OpenData release defaults — not an installation backup");
        }
    }

    /**
     * Removes an unpublished staging tree after an export failure.
     * @param directory staging directory
     * @throws IOException on cleanup failure
     */
    private static void deleteStaging(Path directory) throws IOException {
        List<Path> paths;
        try (var stream = Files.walk(directory)) {
            paths = stream.sorted(Comparator.reverseOrder()).toList();
        }
        for (var path : paths) {
            Files.deleteIfExists(path);
        }
    }

    /**
     * Rejects plugin identifiers that could escape the export directory.
     * @param id packaged plugin identifier
     */
    private static void validateId(String id) {
        if (!id.matches("[a-z0-9][a-z0-9_-]*")) {
            throw new ConfigurationException("Invalid catalogue plugin identifier.");
        }
    }

    /**
     * Refuses nonblank credential-like defaults rather than publishing or
     * silently substituting them. Only packaged release inputs reach here.
     * @param values release property map
     */
    private static void validateReleaseValues(Map<String, String> values) {
        values.forEach((key, value) -> {
            var name = key.toLowerCase(Locale.ROOT);
            var content = value.toLowerCase(Locale.ROOT);
            var sensitive = name.endsWith(".value") && Boolean.parseBoolean(
                    values.get(name.substring(0, name.length() - 6) + ".sensitive"));
            var metadata = name.endsWith(".description") || name.endsWith(".type") || name.endsWith(".sensitive");
            if (!value.isBlank() && !metadata && (sensitive || name.contains("password")
                    || name.contains("passwd") || name.contains("secret") || name.contains("token")
                    || name.contains("authorization") || name.contains("cookie")
                    || name.contains("api-key") || name.contains("apikey")
                    || content.startsWith("{enc") || content.contains("password=")
                    || content.contains("bearer ") || content.contains("://")
                    && (content.contains("@") || content.contains("?")))) {
                throw new ConfigurationException("Release catalogue contains a protected nonblank default: " + key);
            }
        });
    }
}
