/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.gui;

import com.towermarsh.opendata.core.logging.LoggingManager;
import com.towermarsh.opendata.config.LoggingConfiguration;
import com.towermarsh.opendata.foundation.ApplicationIdentity;
import java.util.regex.Pattern;
import com.towermarsh.opendata.foundation.FileOperations;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Optional;

/**
 * Reads the current OpenData rotating log for the JavaFX log viewer.
 *
 * @author Terry Curran
 * @since 3.0.0
 * @version 4.6.0
 */
public final class LogViewerService {


    /**
     * Locate log file.
     *
     * @param directory target directory
     * @param prefix active filename stem
     * @return latest matching rotating log file
     * @throws IOException if locate log file fails
     */
    private static Optional<Path> locateLogFile(Path directory, String prefix) throws IOException {
        if (!Files.isDirectory(directory)) {
            return Optional.empty();
        }
        return FileOperations.listFiles(directory, path -> isApplicationLogFile(path, prefix)).stream()
                .max(Comparator.comparingLong(LogViewerService::lastModified));
    }

    /**
     * Checks whether a file belongs to the application's rotation sets.
     *
     * @param path target path
     * @param prefix active filename stem
     * @return true for matching timestamped or legacy log files
     */
    private static boolean isApplicationLogFile(Path path, String prefix) {
        var fileName = path.getFileName();
        return fileName != null
                && fileName.toString().matches(Pattern.quote(prefix) + "-(?:\\d{14}-)?\\d+\\.log(?:\\.\\d+)?");
    }

    /**
     * Last modified.
     *
     * @param file target file
     * @return result of last modified
     */
    private static long lastModified(Path file) {
        try {
            return Files.getLastModifiedTime(file).toMillis();
        } catch (IOException exception) {
            return Long.MIN_VALUE;
        }
    }

    /**
     * Creates the service that reads the active OpenData log.
     */
    public LogViewerService() {
    }

    /**
     * Flushes JUL handlers and reads the current log file.
     *
     * @return current log snapshot
     * @throws IOException if a discovered log cannot be read
     */
    public LogSnapshot load() throws IOException {
        LoggingManager.flush();
        var directory = LoggingManager.activeLogDirectory()
                .orElseGet(() -> Path.of("logs").toAbsolutePath().normalize());
        var prefix = LoggingManager.activeLogFilePrefix()
                .orElseGet(() -> LoggingConfiguration.defaultFilePrefix(ApplicationIdentity.current()));
        var file = locateLogFile(directory, prefix).orElse(directory.resolve(prefix + "-0.log"));
        if (!Files.isRegularFile(file)) {
            return new LogSnapshot(
                    file,
                    "No OpenData log file has been created in " + directory + ".");
        }
        return new LogSnapshot(file, Files.readString(file, StandardCharsets.UTF_8));
    }
}
