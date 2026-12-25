/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.octopusadjustment.extract;

import static com.towermarsh.opendata.foundation.NumberFormatter.formatInteger;
import com.towermarsh.opendata.database.JdbcCompletedFileKeys;
import com.towermarsh.opendata.plugin.PluginExecutionContext;
import com.towermarsh.opendata.plugin.octopusadjustment.OctopusAdjustmentConfiguration;
import com.towermarsh.opendata.foundation.FileOperations;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * Discovers and fingerprints local Octopus Energy adjustment PDFs.
 *
 * <p>
 * Filenames must start with the configured account number followed by a hyphen
 * and must end with {@code .pdf}, case-insensitively. The suffix is treated as
 * opaque source identity and no date is parsed from it.</p>
 *
 * @author Terry Curran
 * @version 4.6.0
 * @since 3.1.0
 */
public class OctopusAdjustmentExtract {

    /** Creates the adjustment source discovery stage. */
    public OctopusAdjustmentExtract() {
    }

    /** Logger for adjustment source discovery diagnostics. */
    protected static final Logger LOGGER = Logger.getLogger(OctopusAdjustmentExtract.class.getName());

    /**
     * Discovers adjustment PDFs that have not already completed with the same
     * filename and SHA-256 content hash.
     *
     * @param configuration typed adjustment configuration
     * @param context execution context
     * @return immutable source list
     * @throws IOException if the input directory or source files cannot be read
     * @since 3.1.0
     */
    public List<ExtractedOctopusAdjustment> extract(
            OctopusAdjustmentConfiguration configuration,
            PluginExecutionContext context) throws IOException {
        Objects.requireNonNull(configuration, "configuration");
        Objects.requireNonNull(context, "context");

        var inputDirectory = configuration.inputDirectory();
        if (!Files.isDirectory(inputDirectory)) {
            throw new IOException(
                    "Octopus adjustment input directory does not exist or is not a directory: "
                    + inputDirectory);
        }

        var candidatePattern = candidatePattern(configuration.accountNumber());
        var processed = context.dryRun()
                ? Set.<String>of()
                : new OctopusAdjustmentProcessedFileRepository(context.database())
                        .findProcessedFileKeys();

        var candidates = FileOperations.listFiles(inputDirectory,
                path -> candidatePattern.matcher(FileOperations.fileName(path)).matches(),
                Comparator.comparing(FileOperations::fileName, String.CASE_INSENSITIVE_ORDER));

        var extracted = new ArrayList<ExtractedOctopusAdjustment>();
        var skipped = 0;
        for (var path : candidates) {
            var name = FileOperations.fileName(path);
            var hash = FileOperations.sha256(path);
            if (processed.contains(JdbcCompletedFileKeys.key(name, hash))) {
                skipped++;
                continue;
            }
            extracted.add(new ExtractedOctopusAdjustment(
                    path,
                    name,
                    hash,
                    Files.size(path)));
        }

        var skippedCount = skipped;
        LOGGER.log(Level.INFO,
                "Octopus adjustment extract: discovered {0} matching PDF(s), selected {1} "
                + "new/changed file(s), skipped {2} completed file(s)",
                new Object[]{formatInteger(candidates.size()), formatInteger(extracted.size()), formatInteger(skippedCount)});
        if (candidates.isEmpty()) {
            LOGGER.log(Level.WARNING,
                    "Octopus adjustment extract: no PDF in {0} matches {1}-*.pdf; {2} other file(s) were ignored",
                    new Object[]{inputDirectory, configuration.accountNumber(),
                        formatInteger(FileOperations.countFiles(inputDirectory))});
        }
        return List.copyOf(extracted);
    }

    /**
     * Matches candidate.
     *
     * @param fileName target file name
     * @param accountNumber input account number
     * @return result of matches candidate
     */
    static boolean matchesCandidate(String fileName, String accountNumber) {
        Objects.requireNonNull(fileName, "fileName");
        Objects.requireNonNull(accountNumber, "accountNumber");
        return candidatePattern(accountNumber).matcher(fileName).matches();
    }

    /**
     * Candidate pattern.
     *
     * @param accountNumber input account number
     * @return result of candidate pattern
     */
    private static Pattern candidatePattern(String accountNumber) {
        return Pattern.compile(
                "^" + Pattern.quote(accountNumber) + "-.+\\.pdf$",
                Pattern.CASE_INSENSITIVE);
    }
}
