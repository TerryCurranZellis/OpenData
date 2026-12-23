/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.octopus.extract;

import static com.towermarsh.opendata.foundation.NumberFormatter.formatInteger;
import com.towermarsh.opendata.foundation.DateTimeParsers;
import com.towermarsh.opendata.database.JdbcCompletedFileKeys;
import com.towermarsh.opendata.plugin.PluginExecutionContext;
import com.towermarsh.opendata.plugin.octopus.common.extract.ExtractedOctopusStatement;
import com.towermarsh.opendata.plugin.octopus.OctopusConfiguration;
import com.towermarsh.opendata.foundation.FileOperations;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * Discovers, filters and reads local Octopus Energy statement PDFs.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public class OctopusExtract {

    /** Creates the statement discovery and extraction stage. */
    public OctopusExtract() {
    }

    /** Logger for statement file discovery and extraction diagnostics. */
    protected static final Logger LOGGER = Logger.getLogger(OctopusExtract.class.getName());

    /**
     * look for statements matching pattern
     */
    private static final Pattern FILE_PATTERN = Pattern.compile(
            "^octopus-energy-statement-(\\d{4}-\\d{2}-\\d{2})(?:[ _-]*\\(?\\d+\\)?)?\\.pdf$",
            Pattern.CASE_INSENSITIVE);

    /**
     * Reads all new statement files as one extraction batch. A file is
     * considered already processed only when both its name and SHA-256 hash
     * match a completed row in {@code octopus.statement_file}.
     *
     * @param configuration plugin configuration
     * @param context current settings
     * @return list os statement records
     * @throws java.io.IOException if the operation fails
     */
    public List<ExtractedOctopusStatement> extract(
            OctopusConfiguration configuration,
            PluginExecutionContext context) throws IOException {
        Objects.requireNonNull(configuration, "configuration");
        Objects.requireNonNull(context, "context");
        var inputDirectory = configuration.inputDirectory();
        if (!Files.isDirectory(inputDirectory)) {
            throw new IOException("Octopus input directory does not exist or is not a directory: " + inputDirectory);
        }

        var processed = context.dryRun()
                ? Set.of()
                : new OctopusProcessedFileRepository(context.database()).findProcessedFileKeys();
        var candidates = FileOperations.listFiles(inputDirectory,
                path -> FILE_PATTERN.matcher(FileOperations.fileName(path)).matches(),
                Comparator.comparing(OctopusExtract::statementDate).thenComparing(FileOperations::fileName));

        var extracted = new ArrayList<ExtractedOctopusStatement>();
        var skipped = 0;
        for (var path : candidates) {
            var candidateFileName = FileOperations.fileName(path);
            var hash = FileOperations.sha256(path);
            if (processed.contains(JdbcCompletedFileKeys.key(candidateFileName, hash))) {
                skipped++;
                continue;
            }
            extracted.add(new ExtractedOctopusStatement(
                    path,
                    candidateFileName,
                    statementDate(path),
                    hash,
                    Files.size(path),
                    context.pdfTextExtractor().extract(path)));
        }
        if (candidates.isEmpty()) {
            LOGGER.log(Level.WARNING, () -> "Octopus extract: no file in %s matches %s; %s other file(s) were ignored"
                    .formatted(inputDirectory, FILE_PATTERN.pattern(), formatInteger(FileOperations.countFiles(inputDirectory))));
        }
        var skippedCount = skipped;
        LOGGER.log(Level.INFO, ()
                -> {
            return "Octopus extract: discovered %s matching PDF(s), selected %s new/changed file(s), skipped %s completed file(s)"
                    .formatted(formatInteger(candidates.size()), formatInteger(extracted.size()), formatInteger(skippedCount));
        });
        return List.copyOf(extracted);
    }

    /**
     * Find the statement date
     *
     * @param path path to file
     * @return the statement date
     */
    static LocalDate statementDate(Path path) {
        var fileName = FileOperations.fileName(path);
        var matcher = FILE_PATTERN.matcher(fileName);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Invalid Octopus statement filename: " + fileName);
        }
        try {
            return DateTimeParsers.parseIsoDate(matcher.group(1));
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Invalid statement date in filename: " + fileName, exception);
        }
    }
}
