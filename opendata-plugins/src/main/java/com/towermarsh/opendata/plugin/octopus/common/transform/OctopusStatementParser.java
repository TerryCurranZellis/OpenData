/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.octopus.common.transform;

import static com.towermarsh.opendata.foundation.CurrencyConstants.GBP;
import static com.towermarsh.opendata.foundation.NumberFormatter.formatInteger;
import com.towermarsh.opendata.domain.energy.GbpAmount;
import com.towermarsh.opendata.foundation.CurrencyConstants;
import com.towermarsh.opendata.foundation.CurrencyResolution;
import com.towermarsh.opendata.foundation.FileOperations;
import java.io.IOException;
import java.math.BigDecimal;
import com.towermarsh.opendata.parsing.PdfTextExtractorService;
import com.towermarsh.opendata.plugin.octopus.common.transform.model.ElectricityRecord;
import com.towermarsh.opendata.plugin.octopus.common.transform.model.GasRecord;
import java.nio.file.Path;
import com.towermarsh.opendata.foundation.DateTimeParsers;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import com.towermarsh.opendata.foundation.DataValues;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * Extract energy data from Octopus energy statements.
 *
 * <p>
 * Parses Octopus Energy statement PDF files (after text extraction) and
 * produces {@link ElectricityRecord} and {@link GasRecord} lists that can be
 * written to CSV files or merged directly into the database layer for
 * subsequent analysis.
 *
 * <p>
 * The PDF bills use a two-column page layout. When text is extracted by PDFBox
 * the two columns are interleaved on the same lines. This parser handles that
 * by joining every line into one long string and collapsing consecutive white
 * space before applying regex patterns — exactly as the PowerShell script does.
 * <p>
 * <b>Example</b>
 * <pre>
 *   Path pdfDir = Path.of("samples");
 *   OctopusStatementParser parser =
 *           new OctopusStatementParser(pdfDir, context.pdfTextExtractor());
 *   OctopusParseResult result = parser.parseAll();
 * </pre>
 *
 * @author Terry Curran
 * @since 2.0.0
 * @version 4.6.0
 *
 */
public final class OctopusStatementParser {

    /** Strict English bill-date parsers accepting full and abbreviated month names. */
    private static final List<DateTimeFormatter> BILL_DATE_FORMATTERS = List.of(
            new DateTimeFormatterBuilder().parseCaseInsensitive()
                    .appendPattern("d MMMM uuuu").toFormatter(Locale.ENGLISH)
                    .withResolverStyle(ResolverStyle.STRICT),
            new DateTimeFormatterBuilder().parseCaseInsensitive()
                    .appendPattern("d MMM uuuu").toFormatter(Locale.ENGLISH)
                    .withResolverStyle(ResolverStyle.STRICT));

    // ── Date patterns ────────────────────────────────────────────────────────
    /**
     * Ordinal-suffix pattern fragment, e.g. "4th", "22nd".
     */
    private static final String ORDINAL = "\\d{1,2}(?:st|nd|rd|th)";
    /**
     * Word with optional trailing dot, e.g. "Dec.", "December".
     */
    private static final String MONTH_WORD = "\\w+\\.?";
    /**
     * Four-digit year.
     */
    private static final String YEAR = "\\d{4}";
    /**
     * Full ordinal date fragment, e.g. "4th Dec. 2021".
     */
    private static final String DATE_FRAG
            = "(" + ORDINAL + "\\s+" + MONTH_WORD + "\\s+" + YEAR + ")";

    // ── Section delimiters ───────────────────────────────────────────────────
    /** Pattern marking the start of an electricity charge section. */
    private static final Pattern ELEC_START = Pattern.compile("Electricity Supply number");
    /** Pattern marking the electricity section total. */
    private static final Pattern ELEC_END = Pattern.compile("Total Electricity Charges");
    /** Pattern marking the start of a gas charge section. */
    private static final Pattern GAS_START = Pattern.compile("Gas Meter Point Reference:");
    /** Pattern marking the gas section total. */
    private static final Pattern GAS_END = Pattern.compile("Total Gas Charges");

    // ── Field patterns ───────────────────────────────────────────────────────
    /** Pattern capturing the start and end dates of the billing period. */
    private static final Pattern BILL_PERIOD
            = Pattern.compile(DATE_FRAG + "\\s*-\\s*" + DATE_FRAG);

    /** Pattern capturing a parenthesized tariff period with two complete dates. */
    private static final Pattern TARIFF_PERIOD_EXACT
            = Pattern.compile("\\(" + DATE_FRAG + "\\s*-\\s*" + DATE_FRAG + "\\)");

    /** Fallback pattern for a tariff period with intervening text before the end year. */
    private static final Pattern TARIFF_PERIOD_RELAXED
            = Pattern.compile("\\(" + DATE_FRAG + "\\s*-\\s*(" + ORDINAL + "\\s+" + MONTH_WORD + ")\\s[^)]+?(\\d{4})\\)");

    /** Pattern identifying the Octopus tariff name at the end of a line. */
    private static final Pattern TARIFF_NAME
            = Pattern.compile("((?:Loyal\\s+|Flexible\\s+|Go\\s+)?Octopus(?:\\s+(?!Octopus|Flexible|Loyal|Go)\\w+){0,5}?)\\s*$");

    /** Pattern capturing the reading date, numeric value and reading type. */
    private static final Pattern METER_READING
            = Pattern.compile("(" + ORDINAL + "\\s+" + MONTH_WORD + "\\s+" + YEAR + ")\\s+([\\d.,]+)\\s+"
                    + "(Smart meter reading|Estimated reading|Data collector reading|"
                    + "Actual reading|Customer reading)",
                    Pattern.CASE_INSENSITIVE);

    /** Pattern extracting the 13-digit supply number from the electricity supply section. */
    private static final Pattern MPAN
            = Pattern.compile("Electricity Supply number\\s+\\S+(?:\\s+\\S+)*?\\s+(\\d{13})\\b");
    /** Fallback pattern identifying a standalone 13-digit supply number. */
    private static final Pattern MPAN_FALLBACK
            = Pattern.compile("\\b(\\d{13})\\b");
    /** Pattern capturing the gas meter point reference number. */
    private static final Pattern MPRN
            = Pattern.compile("Gas Meter Point Reference:\\s+(\\d+)");
    /** Pattern capturing the meter identifier from the energy charges heading. */
    private static final Pattern METER_ID
            = Pattern.compile("Energy Charges for Meter\\s+(\\S+)");

    /** Primary rate label; fallback is permitted only if this label is absent. */
    private static final Pattern UNIT_RATE_LABEL = Pattern.compile("\\bUnit\\s+Rate\\b\\s*", Pattern.CASE_INSENSITIVE);

    /** Explicit GBP minor-unit rate, without any currency or unit conversion. */
    private static final Pattern UNIT_RATE = Pattern.compile("([\\d.,]+)p/kWh(?=\\s|$)");
    /** Pattern capturing signed electricity consumption in kWh and its pence-per-kWh rate. */
    private static final Pattern ENERGY_USED
            = Pattern.compile("Energy Used\\s+(-?[\\d.,]+)\\s+kWh\\s+@\\s+([\\d.,]+)p/kWh(?=\\s|$)");
    /** Pattern capturing signed gas energy usage and rate, allowing the gas usage footnote marker. */
    private static final Pattern ENERGY_USED_GAS
            = Pattern.compile("Energy Used\\*?\\s+(-?[\\d.,]+)\\s+kWh\\s+@\\s+([\\d.,]+)p/kWh(?=\\s|$)");
    /** Pattern capturing signed gas consumption in cubic metres. */
    private static final Pattern CONSUMPTION_M3
            = Pattern.compile("Consumption\\s+(-?[\\d.,]+)\\s+Units\\s+\\(m3\\)");

    /** Pattern capturing the standing charge daily rate and explicitly marked monetary total. */
    private static final Pattern SC_FULL = Pattern.compile(
            "Standing Charge\\s+\\d+\\s+days\\s+@\\s+([\\d.,]+)p/day\\s+("
                    + GbpAmount.EXPLICIT_TOKEN + ")(?=\\s|$)");
    /** Fallback pattern capturing only the standing charge rate in pence per day. */
    private static final Pattern SC_RATE_ONLY
            = Pattern.compile("Standing Charge\\s+([\\d.,]+)p/day");

    /** Full signed monetary token following a charge label. */
    private static final String CHARGE_AMOUNT = "\\s+(" + GbpAmount.EXPLICIT_TOKEN + ")(?=\\s|$)";

    /**
     * Standalone trailing currency markers that must not be lost when a
     * prefix-labelled monetary token is extracted from the joined text.
     */
    private static final Pattern TRAILING_CURRENCY = Pattern.compile("\\s+([A-Z]{3}|[A-Za-z]{0,3}\\p{Sc})(?=\\s|$)");

    /** Captures the entire total rather than a fixed-length text tail. */
    private static final Pattern TOTAL_AMOUNT_TAIL = Pattern.compile(CHARGE_AMOUNT);

    /** Pattern capturing the explicitly marked total electricity charge. */
    private static final Pattern TOTAL_ELEC
            = Pattern.compile("Total Electricity Charges" + CHARGE_AMOUNT);
    /** Pattern capturing the explicitly marked total gas charge. */
    private static final Pattern TOTAL_GAS
            = Pattern.compile("Total Gas Charges" + CHARGE_AMOUNT);

    /**
     * Filename date pattern for PDF files:
     * octopus-energy-statement-YYYY-MM-DD.pdf
     */
    private static final Pattern PDF_DATE_PATTERN
            = Pattern.compile("octopus-energy-statement-(\\d{4}-\\d{2}-\\d{2})\\.pdf",
                    Pattern.CASE_INSENSITIVE);

    // ── Instance state ───────────────────────────────────────────────────────
    /** Logger for statement parsing diagnostics. */
    private static final Logger LOGGER = Logger.getLogger(OctopusStatementParser.class.getName());
    /** Directory searched for Octopus statement PDFs. */
    private final Path inputDirectory;
    /** Injected service for extracting statement text from PDF documents. */
    private final PdfTextExtractorService pdfTextExtractor;

    /**
     * Construct a parser that will search {@code inputDirectory} for Octopus
     * Energy PDF files.
     *
     * @param inputDirectory directory containing
     * {@code octopus-energy-statement-YYYY-MM-DD.pdf} files; must exist
     * @param pdfTextExtractor injected PDF text service
     * @throws NullPointerException if the extraction service is null
     */
    public OctopusStatementParser(Path inputDirectory, PdfTextExtractorService pdfTextExtractor) {
        this.inputDirectory = inputDirectory;
        this.pdfTextExtractor = Objects.requireNonNull(pdfTextExtractor, "pdfTextExtractor");
    }

    // ── Public API ───────────────────────────────────────────────────────────
    /**
     * Parse electricity records from a single PDF file that does not follow the
     * {@code octopus-energy-statement-YYYY-MM-DD.pdf} naming convention.
     *
     * <p>
     * This method is intended for "catch-up" or summary billing PDFs whose
     * filenames carry account or bill-reference identifiers rather than a
     * statement date. The bill date is derived from the bill-period end date
     * found in the PDF text.
     *
     * @param pdfPath path to the PDF file to parse
     * @param pdfTextExtractor injected PDF text service
     * @return list of extracted electricity records; never {@code null}
     * @throws IOException if the PDF cannot be read
     */
    public static List<ElectricityRecord> parseElectricityFromFile(Path pdfPath, PdfTextExtractorService pdfTextExtractor)
            throws IOException {
        var rawText = pdfTextExtractor.extract(pdfPath);
        if (rawText.isBlank()) {
            LOGGER.log(Level.INFO, "  Skipping empty file: {0}", pdfPath.getFileName());
            return List.of();
        }
        var fullText = toJoinedText(rawText);

        // Derive bill date from the bill-period end (or start when end is absent)
        var period = getBillPeriod(fullText);
        var billDate = !period[1].isEmpty() ? period[1] : period[0];

        LOGGER.log(Level.INFO, "  Parsing {0}  bill period {1} to {2}",
                new Object[]{pdfPath.getFileName(), period[0], period[1]});

        List<ElectricityRecord> records = new ArrayList<>();
        for (var section : getElectricitySections(fullText)) {
            records.add(newElectricityRecord(section, billDate, period[0], period[1]));
        }
        LOGGER.log(Level.INFO, "  Found {0} electricity section(s) in {1}",
                new Object[]{formatInteger(records.size()), pdfPath.getFileName()});
        return records;
    }

    /**
     * Parse gas records from a single PDF file that does not follow the
     * {@code octopus-energy-statement-YYYY-MM-DD.pdf} naming convention.
     *
     * <p>
     * This is the gas counterpart to
     * {@link #parseElectricityFromFile(Path, PdfTextExtractorService)}. It is
     * intended for catch-up or adjustment billing PDFs whose filenames carry
     * account or bill-reference identifiers rather than a statement date. The
     * bill date is derived from the bill-period end date found in the PDF text.
     *
     * @param pdfPath path to the PDF file to parse
     * @param pdfTextExtractor injected PDF text service
     * @return list of extracted gas records; never {@code null}; will be empty
     * for files that contain no gas section (e.g. electricity-only adjustment
     * bills)
     * @throws IOException if the PDF cannot be read
     */
    public static List<GasRecord> parseGasFromFile(Path pdfPath, PdfTextExtractorService pdfTextExtractor)
            throws IOException {
        var rawText = pdfTextExtractor.extract(pdfPath);
        if (rawText.isBlank()) {
            LOGGER.log(Level.INFO, "  Skipping empty file: {0}", pdfPath.getFileName());
            return List.of();
        }
        var fullText = toJoinedText(rawText);

        var period = getBillPeriod(fullText);
        var billDate = !period[1].isEmpty() ? period[1] : period[0];

        LOGGER.log(Level.INFO, "  Parsing gas from {0}  bill period {1} to {2}",
                new Object[]{pdfPath.getFileName(), period[0], period[1]});

        List<GasRecord> records = new ArrayList<>();
        for (var section : getGasSections(fullText)) {
            records.add(newGasRecord(section, billDate, period[0], period[1]));
        }
        LOGGER.log(Level.INFO, "  Found {0} gas section(s) in {1}",
                new Object[]{formatInteger(records.size()), pdfPath.getFileName()});
        return records;
    }

    /**
     * Parses one already-extracted statement. The statement date is supplied by
     * the filename-aware extract step, so the PDF is not read a second time.
     *
     * @param rawText extracted PDF text
     * @param sourceName source filename for logging
     * @param statementDate statement date parsed from the filename
     * @return electricity and gas records from the statement
     */
    public static OctopusParseResult parseExtracted(
            String rawText,
            String sourceName,
            LocalDate statementDate) {
        Objects.requireNonNull(rawText, "rawText");
        Objects.requireNonNull(sourceName, "sourceName");
        Objects.requireNonNull(statementDate, "statementDate");
        if (rawText.isBlank()) {
            LOGGER.log(Level.INFO, "  Skipping empty file: {0}", sourceName);
            return new OctopusParseResult(List.of(), List.of(), List.of());
        }
        String fullText = toJoinedText(rawText);
        String[] period = getBillPeriod(fullText);
        String billDate = DateTimeParsers.formatDate(statementDate);
        List<ElectricityRecord> electricity = new ArrayList<>();
        for (String section : getElectricitySections(fullText)) {
            electricity.add(newElectricityRecord(section, billDate, period[0], period[1]));
        }
        List<GasRecord> gas = new ArrayList<>();
        for (String section : getGasSections(fullText)) {
            gas.add(newGasRecord(section, billDate, period[0], period[1]));
        }
        LOGGER.log(Level.INFO, "  {0} [electricity: {1}, gas: {2}]",
                new Object[]{sourceName, formatInteger(electricity.size()), formatInteger(gas.size())});
        return new OctopusParseResult(electricity, gas, List.of());
    }

    /**
     * Parse both electricity and gas records from one PDF file and return a
     * typed result.
     *
     * @param pdfPath path to the PDF file to parse
     * @param pdfTextExtractor injected PDF text service
     * @return combined typed parse result
     * @throws IOException if the PDF cannot be read
     */
    public static OctopusParseResult parseAllFromFile(Path pdfPath, PdfTextExtractorService pdfTextExtractor) throws IOException {
        Objects.requireNonNull(pdfPath, "pdfPath");
        var rawText = pdfTextExtractor.extract(pdfPath);
        if (rawText.isBlank()) {
            LOGGER.log(Level.INFO, "  Skipping empty file: {0}", pdfPath.getFileName());
            return new OctopusParseResult(List.of(), List.of(), List.of());
        }
        var fullText = toJoinedText(rawText);
        var period = getBillPeriod(fullText);
        var billDate = !period[1].isEmpty() ? period[1] : period[0];

        LOGGER.log(Level.INFO, "  Parsing {0}  bill period {1} to {2}",
                new Object[]{pdfPath.getFileName(), period[0], period[1]});

        List<ElectricityRecord> elecRecords = new ArrayList<>();
        for (var section : getElectricitySections(fullText)) {
            elecRecords.add(newElectricityRecord(section, billDate, period[0], period[1]));
        }

        List<GasRecord> gasRecords = new ArrayList<>();
        for (var section : getGasSections(fullText)) {
            gasRecords.add(newGasRecord(section, billDate, period[0], period[1]));
        }

        LOGGER.log(Level.INFO, "  {0}  [elec: {1}, gas: {2}]",
                new Object[]{pdfPath.getFileName(), formatInteger(elecRecords.size()), formatInteger(gasRecords.size())});
        return new OctopusParseResult(elecRecords, gasRecords, List.of());
    }

    /**
     * Parse all PDF files in the input directory and return electricity
     * records.
     *
     * <p>
     * Files are processed in chronological order (oldest bill first) so the
     * resulting list is also chronologically ordered. Files that do not match
     * the expected {@code octopus-energy-statement-YYYY-MM-DD.pdf} naming
     * convention are silently ignored.
     *
     * @return list of extracted electricity records; never {@code null}
     * @throws IOException if any PDF file cannot be read or its text cannot be
     * extracted
     */
    public List<ElectricityRecord> parseElectricity() throws IOException {
        List<ElectricityRecord> records = new ArrayList<>();
        for (var entry : findPdfFiles()) {
            var billDate = entry.billDate();
            var fullText = toJoinedText(pdfTextExtractor.extract(entry.path()));
            if (fullText.isBlank()) {
                LOGGER.log(Level.INFO, "  Skipping empty file: {0}", entry.path().getFileName());
                continue;
            }
            var period = getBillPeriod(fullText);
            for (var section : getElectricitySections(fullText)) {
                records.add(newElectricityRecord(section, billDate, period[0], period[1]));
            }
        }
        return records;
    }

    /**
     * Parse all PDF files in the input directory and return gas records.
     *
     * <p>
     * Files are processed in chronological order (oldest bill first).
     *
     * @return list of extracted gas records; never {@code null}
     * @throws IOException if any PDF file cannot be read or its text cannot be
     * extracted
     */
    public List<GasRecord> parseGas() throws IOException {
        List<GasRecord> records = new ArrayList<>();
        for (var entry : findPdfFiles()) {
            var billDate = entry.billDate();
            var fullText = toJoinedText(pdfTextExtractor.extract(entry.path()));
            if (fullText.isBlank()) {
                continue;
            }
            var period = getBillPeriod(fullText);
            for (var section : getGasSections(fullText)) {
                records.add(newGasRecord(section, billDate, period[0], period[1]));
            }
        }
        return records;
    }

    /**
     * Parse all matching PDF files and return a typed combined result.
     *
     * @return combined typed parse result
     * @throws IOException if any PDF file cannot be read or parsed
     */
    public OctopusParseResult parseAll() throws IOException {
        List<ElectricityRecord> elecRecords = new ArrayList<>();
        List<GasRecord> gasRecords = new ArrayList<>();

        for (var entry : findPdfFiles()) {
            var billDate = entry.billDate();
            var fullText = toJoinedText(pdfTextExtractor.extract(entry.path()));
            if (fullText.isBlank()) {
                LOGGER.log(Level.INFO, "  Skipping empty file: {0}", entry.path().getFileName());
                continue;
            }
            var period = getBillPeriod(fullText);
            var elecSections = getElectricitySections(fullText);
            var gasSections = getGasSections(fullText);

            elecSections.forEach(section -> {
                elecRecords.add(newElectricityRecord(section, billDate, period[0], period[1]));
            });
            gasSections.forEach(section -> {
                gasRecords.add(newGasRecord(section, billDate, period[0], period[1]));
            });

            LOGGER.log(Level.INFO, "  {0}  bill period {1} to {2}  [elec: {3}, gas: {4}]",
                    new Object[]{
                        entry.path().getFileName(),
                        period[0].isEmpty() ? "?" : period[0],
                        period[1].isEmpty() ? "?" : period[1],
                        formatInteger(elecSections.size()), formatInteger(gasSections.size())});
        }
        return new OctopusParseResult(elecRecords, gasRecords, List.of());
    }

    /**
     * Parses exactly the PDF files supplied by the Extract phase.
     *
     * @param pdfFiles list of pdf files
     * @param pdfTextExtractor injected PDF text service
     * @return decoded file
     * @throws java.io.IOException error in file
     */
    public static OctopusParseResult parseAll(List<Path> pdfFiles, PdfTextExtractorService pdfTextExtractor)
            throws IOException {
        Objects.requireNonNull(pdfFiles, "pdfFiles");
        List<ElectricityRecord> electricity = new ArrayList<>();
        List<GasRecord> gas = new ArrayList<>();
        for (Path pdfFile : pdfFiles) {
            OctopusParseResult result = parseAllFromFile(pdfFile, pdfTextExtractor);
            electricity.addAll(result.electricityRecords());
            gas.addAll(result.gasRecords());
        }
        return new OctopusParseResult(electricity, gas, List.of());
    }

    // ── File discovery ───────────────────────────────────────────────────────
    /**
     * Return an ordered list of PDF entries whose filenames match the pattern
     * {@code octopus-energy-statement-YYYY-MM-DD.pdf}, sorted chronologically
     * (oldest first).
     *
     * @return sorted list of {@link PdfEntry} objects; never {@code null}
     * @throws IOException if the input directory cannot be listed
     */
    private List<PdfEntry> findPdfFiles() throws IOException {
        List<PdfEntry> entries = new ArrayList<>();
        for (var path : FileOperations.listEntries(inputDirectory, candidate -> {
            var fileName = candidate.getFileName();
            return fileName != null && PDF_DATE_PATTERN.matcher(FileOperations.fileName(candidate)).matches();
        })) {
            var matcher = PDF_DATE_PATTERN.matcher(FileOperations.fileName(path));
            if (matcher.matches() && matcher.group(1) != null) {
                entries.add(new PdfEntry(path, matcher.group(1)));
            }
        }
        entries.sort(Comparator.comparing(PdfEntry::billDate));
        return entries;
    }

    /**
     * Return the number of PDF files found in the input directory that match
     * the expected Octopus Energy statement filename pattern.
     *
     * @return count of matching PDF files
     * @throws IOException if the input directory cannot be listed
     */
    public int countPdfFiles() throws IOException {
        return findPdfFiles().size();
    }

    // ── Text normalisation ───────────────────────────────────────────────────
    /**
     * Join every line of the extracted PDF text into a single string and
     * collapse runs of three or more whitespace characters to two spaces.
     *
     * <p>
     * This replicates the PowerShell line:
     * {@code ($rawLines -join ' ') -replace '\s{3,}', ' '} and is necessary
     * because the two-column PDF layout causes text from both columns to appear
     * on the same extracted line.
     *
     * @param rawText text as returned by
     * {@link PdfTextExtractorService#extract(Path)}
     * @return normalised single-line string
     */
    private static String toJoinedText(String rawText) {
        var joined = rawText.replaceAll("\\r?\\n", " ");
        return joined.replaceAll("\\s{3,}", "  ");
    }

    // ── Date conversion ──────────────────────────────────────────────────────
    /**
     * Convert an Octopus Energy date string (e.g. {@code "4th Dec. 2021"}) to
     * ISO format {@code yyyy-MM-dd}.
     *
     * <p>
     * Handles the following variations found in the bills:
     * <ul>
     * <li>Ordinal suffixes: 1st, 2nd, 3rd, 4th, …, 22nd, …</li>
     * <li>Abbreviated month names with optional trailing dot: Jan., Feb.,
     * …</li>
     * <li>"Sept." normalised to "Sep." before parsing</li>
     * <li>Full month names: January, February, …</li>
     * </ul>
     *
     * @param dateStr raw date string from the bill text
     * @return the date in {@code yyyy-MM-dd} format, or an empty string if
     * {@code dateStr} is blank or cannot be parsed
     */
    static String convertOctopusDate(String dateStr) {
        if (dateStr == null || dateStr.isBlank()) {
            return "";
        }
        try {
            // Remove ordinal suffixes: 1st -> 1, 2nd -> 2, 3rd -> 3, 4th -> 4 ...
            var clean = dateStr.trim()
                    .replaceAll("\\b(\\d{1,2})(st|nd|rd|th)\\b", "$1");
            // Normalise "Sept." -> "Sep." and "Sept" -> "Sep" for uniform handling
            // (Java Locale.ENGLISH uses "Sep" as the 3-letter abbreviation)
            clean = clean.replaceAll("\\bSept\\.", "Sep.");
            clean = clean.replaceAll("\\bSept\\b", "Sep");
            // Remove trailing dots from abbreviated month names
            clean = clean.replaceAll(
                    "\\b(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)\\.", "$1");

            return DateTimeParsers.formatDate(
                    DateTimeParsers.parseDate(clean, BILL_DATE_FORMATTERS));
        } catch (DateTimeParseException exception) {
            LOGGER.log(Level.WARNING, "  Could not parse date string: ''{0}''", dateStr);
            return "";
        }
    }

    // ── Bill period ──────────────────────────────────────────────────────────
    /**
     * Extract the overall bill period (start and end dates) from the full bill
     * text.
     *
     * <p>
     * The bill period appears near the top of every statement as a date range,
     * e.g. {@code "7th Dec. 2021 - 5th Jan. 2022"}.
     *
     * @param fullText the normalised, joined bill text
     * @return two-element array {@code {startDate, endDate}} in
     * {@code yyyy-MM-dd} format; both elements are empty strings if the pattern
     * is not found
     */
    static String[] getBillPeriod(String fullText) {
        var m = BILL_PERIOD.matcher(fullText);
        if (m.find()) {
            return new String[]{
                convertOctopusDate(m.group(1)),
                convertOctopusDate(m.group(2))
            };
        }
        return new String[]{"", ""};
    }

    // ── Tariff period ────────────────────────────────────────────────────────
    /**
     * Extract the tariff name and charging period from a section of bill text.
     *
     * <p>
     * The bill PDF uses a two-column layout; after text extraction and
     * line-joining, values from the right column are interspersed in the text.
     * This method uses two patterns to locate the tariff period:
     * <ol>
     * <li>An exact {@code "(start_date - end_date)"} match.</li>
     * <li>A relaxed pattern that tolerates intervening words between the end
     * month and the end year (caused by two-column interleaving).</li>
     * </ol>
     * The tariff name is extracted from the text immediately before the opening
     * {@code "("} of the date range.
     *
     * @param sectionText text of one tariff-period section
     * @return three-element array {@code {name, startDate, endDate}} where each
     * element is a string (or empty if not found)
     */
    static String[] getTariffPeriod(String sectionText) {
        var startDate = "";
        var endDate = "";
        var parenPos = -1;

        // Pattern 1: exact "(start - end)" date range
        var exact = TARIFF_PERIOD_EXACT.matcher(sectionText);
        if (exact.find()) {
            startDate = convertOctopusDate(exact.group(1));
            endDate = convertOctopusDate(exact.group(2));
            parenPos = exact.start();
        } else {
            // Pattern 2: relaxed – year of end date separated by intervening words
            var relaxed = TARIFF_PERIOD_RELAXED.matcher(sectionText);
            if (relaxed.find()) {
                startDate = convertOctopusDate(relaxed.group(1));
                endDate = convertOctopusDate(relaxed.group(2) + " " + relaxed.group(3));
                parenPos = relaxed.start();
            }
        }

        if (parenPos < 0) {
            return new String[]{"", "", ""};
        }

        // Extract tariff name from text immediately before the "("
        var prefixLen = Math.min(120, parenPos);
        var prefix = sectionText.substring(parenPos - prefixLen, parenPos).stripTrailing();
        var nameMatcher = TARIFF_NAME.matcher(prefix);
        var tariffName = nameMatcher.find() ? nameMatcher.group(1).trim() : "";
        if (tariffName.isBlank()) {
            var octopusIndex = prefix.lastIndexOf("Octopus");
            var separator = prefix.lastIndexOf("  ");
            var fallbackStart = octopusIndex >= 0 ? octopusIndex : (separator >= 0 ? separator + 2 : 0);
            var fallbackName = prefix.substring(fallbackStart).trim();
            tariffName = fallbackName;
        }

        return new String[]{tariffName, startDate, endDate};
    }

    // ── Meter readings ───────────────────────────────────────────────────────
    /**
     * Return all meter readings found in the given section text, sorted
     * chronologically (oldest first).
     *
     * <p>
     * Each meter reading line contains a date with an ordinal suffix, a decimal
     * value, and a recognised reading-type keyword.
     *
     * @param sectionText text of one tariff-period section
     * @return list of {@link MeterReading} objects sorted by date; may be empty
     */
    static List<MeterReading> getMeterReadings(String sectionText) {
        List<MeterReading> readings = new ArrayList<>();
        var m = METER_READING.matcher(sectionText);
        while (m.find()) {
            var date = convertOctopusDate(m.group(1));
            if (!date.isEmpty()) {
                readings.add(new MeterReading(date, m.group(2), m.group(3)));
            }
        }
        readings.sort(Comparator.comparing(MeterReading::date));
        return readings;
    }

    /**
     * Converts one required ISO date string into a {@link LocalDate}.
     *
     * @param value ISO date text
     * @param fieldName field name for error reporting
     * @return parsed local date
     */
    private static LocalDate requiredDate(String value, String fieldName) {
        return DateTimeParsers.parseIsoDate(requiredText(value, fieldName));
    }

    /**
     * Converts one required decimal string into a {@link BigDecimal}.
     *
     * @param value decimal text
     * @param fieldName field name for error reporting
     * @return parsed exact decimal value with validated grouping
     * @throws IllegalArgumentException if the source token is invalid
     */
    private static BigDecimal requiredDecimal(String value, String fieldName) {
        var text = requiredText(value, fieldName);
        return DataValues.parse(text, DataValues::parseGroupedDecimal,
                exception -> new IllegalArgumentException(
                        "Octopus field '%s' must be a decimal: %s".formatted(fieldName, exception.getMessage()),
                        exception));
    }

    /**
     * Reads a GBP major-unit charge with explicit currency provenance.
     * Octopus statement totals must carry a recognised GBP prefix.
     *
     * @param value captured monetary token
     * @param fieldName field name for diagnostics
     * @return exact signed amount in pounds
     */
    private static BigDecimal requiredGbpAmount(String value, String fieldName) {
        return DataValues.parse(requiredText(value, fieldName), text -> GbpAmount.parse(text, false).amount(),
                exception -> new IllegalArgumentException(
                        "Octopus field '" + fieldName + "': " + exception.getMessage(), exception));
    }

    /**
     * Rejects recognisable conflicting currency suffixes immediately after a
     * captured charge. Unknown three-letter words are not assumed to be codes
     * because PDF columns are interleaved and may contain headings such as VAT.
     * A repeated GBP marker is compatible. Other suffix layouts are unsupported.
     *
     * @param text statement text
     * @param end index immediately after the captured amount
     * @param fieldName diagnostic field name
     * @throws IllegalArgumentException if an explicit suffix conflicts with GBP
     */
    private static void rejectConflictingCurrencySuffix(String text, int end, String fieldName) {
        var suffix = TRAILING_CURRENCY.matcher(text).region(end, text.length());
        if (!suffix.lookingAt()) {
            return;
        }
        var marker = suffix.group(1);
        if (marker.equals("£")) {
            return;
        }
        if (marker.matches("[A-Z]{3}")) {
            Currency recognised;
            try {
                recognised = Currency.getInstance(marker);
            }
            catch (IllegalArgumentException exception) {
                // Not a recognised ISO code: may be an adjacent statement heading.
                return;
            }
            try {
                CurrencyConstants.requireCurrency(new CurrencyResolution(recognised, false), GBP);
                return;
            }
            catch (IllegalArgumentException exception) {
                throw new IllegalArgumentException("Octopus field '" + fieldName + "': " + exception.getMessage(), exception);
            }
        }
        throw new IllegalArgumentException("Octopus field '" + fieldName + "': conflicting or ambiguous currency suffix");
    }

    /**
     * Reads the first primary pence/kWh tariff rate or, when its label is absent,
     * the rate in the energy-used line. A present invalid primary rate must not
     * be concealed by a valid fallback.
     *
     * @param sectionText statement section
     * @param energyPattern fuel-specific energy-used pattern
     * @return captured decimal rate, or empty if no rate is found
     */
    private static String readUnitRate(String sectionText, Pattern energyPattern) {
        var label = UNIT_RATE_LABEL.matcher(sectionText);
        if (label.find()) {
            var rate = UNIT_RATE.matcher(sectionText).region(label.end(), sectionText.length());
            if (!rate.lookingAt()) {
                throw new IllegalArgumentException("Octopus field 'unitRatePKwh' must be expressed in p/kWh");
            }
            return rate.group(1);
        }
        var energy = energyPattern.matcher(sectionText);
        return energy.find() ? energy.group(2) : "";
    }

    /**
     * Returns one required text field.
     *
     * @param value source value
     * @param fieldName field name for error reporting
     * @return trimmed non-blank text
     */
    private static String requiredText(String value, String fieldName) {
        var result = value == null ? "" : value.trim();
        return DataValues.require(result, text -> !text.isBlank(),
                "Octopus field '%s' is required.".formatted(fieldName));
    }

    // ── Section extraction ───────────────────────────────────────────────────
    /**
     * Extract all electricity tariff-period section texts from the full bill
     * text.
     *
     * <p>
     * Each electricity section starts at {@code "Electricity Supply number"}
     * and ends just past {@code "Total Electricity Charges"}. A bill may
     * contain more than one section when the tariff rate changed during the
     * billing period.
     *
     * @param fullText the normalised, joined bill text
     * @return list of section text strings; may be empty if no electricity
     * sections are found
     */
    static List<String> getElectricitySections(String fullText) {
        return extractSections(fullText, ELEC_START, ELEC_END);
    }

    /**
     * Extract all gas tariff-period section texts from the full bill text.
     *
     * <p>
     * Each gas section starts at {@code "Gas Meter Point Reference:"} and ends
     * just past {@code "Total Gas Charges"}.
     *
     * @param fullText the normalised, joined bill text
     * @return list of section text strings; may be empty if no gas sections are
     * found
     */
    static List<String> getGasSections(String fullText) {
        return extractSections(fullText, GAS_START, GAS_END);
    }

    /**
     * Generic helper that extracts text sections delimited by a start and end
     * pattern from a joined bill string.
     *
     * @param fullText the full bill text
     * @param start pattern that marks the beginning of each section
     * @param end pattern that marks the end of each section
     * @return list of sections including the full total charge token, if present
     */
    private static List<String> extractSections(
            String fullText, Pattern start, Pattern end) {
        List<String> sections = new ArrayList<>();
        var startM = start.matcher(fullText);
        while (startM.find()) {
            var startPos = startM.start();
            var remainder = fullText.substring(startPos);
            var endM = end.matcher(remainder);
            if (endM.find()) {
                var sectionEnd = startPos + endM.start() + endM.group().length();
                var total = TOTAL_AMOUNT_TAIL.matcher(fullText).region(sectionEnd, fullText.length());
                if (total.lookingAt()) {
                    rejectConflictingCurrencySuffix(fullText, total.end(), "totalCostGbp");
                    sectionEnd = total.end();
                }
                sections.add(fullText.substring(startPos, sectionEnd));
            }
        }
        return sections;
    }

    // ── Record builders ──────────────────────────────────────────────────────
    /**
     * Parse one electricity tariff-period section and return a
     * {@link ElectricityRecord}.
     *
     * @param sectionText raw text of one electricity section (from
     * {@code "Electricity Supply number"} to just past
     * {@code "Total Electricity Charges £…"})
     * @param billDate date extracted from the bill filename
     * ({@code yyyy-MM-dd})
     * @param billPeriodStart overall bill period start ({@code yyyy-MM-dd});
     * may be empty
     * @param billPeriodEnd overall bill period end ({@code yyyy-MM-dd}); may be
     * empty
     * @return a validated {@link ElectricityRecord}
     * @throws IllegalArgumentException if required fields are invalid or cannot fit the SQL decimal contract
     */
    static ElectricityRecord newElectricityRecord(
            String sectionText, String billDate,
            String billPeriodStart, String billPeriodEnd) {

        // MPAN (13-digit supply point identifier)
        var mpan = "";
        var mpanM = MPAN.matcher(sectionText);
        if (mpanM.find()) {
            mpan = mpanM.group(1);
        } else {
            var fb = MPAN_FALLBACK.matcher(sectionText);
            if (fb.find()) {
                mpan = fb.group(1);
            }
        }

        // Physical meter serial number
        var meterId = "";
        var meterM = METER_ID.matcher(sectionText);
        if (meterM.find()) {
            meterId = meterM.group(1);
        }

        // Tariff name and charging period
        var tariff = getTariffPeriod(sectionText);

        // Unit rate (p/kWh)
        // Primary: explicit "Unit Rate Xp/kWh" line (from "About Your Tariff" column).
        // Fallback: rate embedded in "Energy Used N kWh @ Xp/kWh" when the primary
        // is not available (PDFBox may place the "About Your Tariff" column outside
        // the section boundaries).
        var unitRate = readUnitRate(sectionText, ENERGY_USED);

        // Meter readings – take first (start) and last (end) chronologically
        var readings = getMeterReadings(sectionText);
        var startReadDate = readings.size() >= 1 ? readings.get(0).date() : "";
        var startReadValue = readings.size() >= 1 ? readings.get(0).value() : "";
        var startReadType = readings.size() >= 1 ? readings.get(0).type() : "";
        var endReadDate = readings.size() >= 2 ? readings.get(readings.size() - 1).date() : "";
        var endReadValue = readings.size() >= 2 ? readings.get(readings.size() - 1).value() : "";
        var endReadType = readings.size() >= 2 ? readings.get(readings.size() - 1).type() : "";

        // Energy consumed (kWh)
        var energyKwh = "";
        var energyM = ENERGY_USED.matcher(sectionText);
        if (energyM.find()) {
            energyKwh = energyM.group(1);
        }

        // Standing charge rate and total
        var scRate = "";
        var scTotal = "";
        var scFull = SC_FULL.matcher(sectionText);
        if (scFull.find()) {
            scRate = scFull.group(1);
            rejectConflictingCurrencySuffix(sectionText, scFull.end(), "standingChargeTotalGbp");
            scTotal = scFull.group(2);
        } else {
            var scRateOnly = SC_RATE_ONLY.matcher(sectionText);
            if (scRateOnly.find()) {
                scRate = scRateOnly.group(1);
            }
        }

        // Total electricity charge (inc. VAT)
        var totalCost = "";
        var totalM = TOTAL_ELEC.matcher(sectionText);
        if (totalM.find()) {
            rejectConflictingCurrencySuffix(sectionText, totalM.end(), "totalCostGbp");
            totalCost = totalM.group(1);
        }

        return new ElectricityRecord(
                requiredDate(billDate, "billDate"),
                requiredDate(billPeriodStart, "billPeriodStart"),
                requiredDate(billPeriodEnd, "billPeriodEnd"),
                requiredText(tariff[0], "tariffName"),
                requiredDate(tariff[1], "tariffPeriodStart"),
                requiredDate(tariff[2], "tariffPeriodEnd"),
                mpan,
                meterId,
                requiredDate(startReadDate, "startReadingDate"),
                requiredDecimal(startReadValue, "startReadingValue"),
                requiredText(startReadType, "startReadingType"),
                requiredDate(endReadDate, "endReadingDate"),
                requiredDecimal(endReadValue, "endReadingValue"),
                requiredText(endReadType, "endReadingType"),
                requiredDecimal(energyKwh, "energyUsedKwh"),
                requiredDecimal(unitRate, "unitRatePKwh"),
                requiredDecimal(scRate, "standingChargeRatePDay"),
                requiredGbpAmount(scTotal, "standingChargeTotalGbp"),
                requiredGbpAmount(totalCost, "totalCostGbp"));
    }

    /**
     * Parse one gas tariff-period section and return a {@link GasRecord}.
     *
     * @param sectionText raw text of one gas section (from
     * {@code "Gas Meter Point Reference:"} to just past
     * {@code "Total Gas Charges £…"})
     * @param billDate date extracted from the bill filename
     * ({@code yyyy-MM-dd})
     * @param billPeriodStart overall bill period start ({@code yyyy-MM-dd});
     * may be empty
     * @param billPeriodEnd overall bill period end ({@code yyyy-MM-dd}); may be
     * empty
     * @return a validated {@link GasRecord}
     * @throws IllegalArgumentException if required fields are invalid or cannot fit the SQL decimal contract
     */
    static GasRecord newGasRecord(
            String sectionText, String billDate,
            String billPeriodStart, String billPeriodEnd) {

        // MPRN (gas supply point identifier)
        var mprn = "";
        var mprnM = MPRN.matcher(sectionText);
        if (mprnM.find()) {
            mprn = mprnM.group(1);
        }

        // Physical meter serial number
        var meterId = "";
        var meterM = METER_ID.matcher(sectionText);
        if (meterM.find()) {
            meterId = meterM.group(1);
        }

        // Tariff name and charging period
        var tariff = getTariffPeriod(sectionText);

        // Unit rate (p/kWh) – same two-pattern approach as electricity
        var unitRate = readUnitRate(sectionText, ENERGY_USED_GAS);

        // Meter readings – take first (start) and last (end) chronologically
        var readings = getMeterReadings(sectionText);
        var startReadDate = readings.size() >= 1 ? readings.get(0).date() : "";
        var startReadValue = readings.size() >= 1 ? readings.get(0).value() : "";
        var startReadType = readings.size() >= 1 ? readings.get(0).type() : "";
        var endReadDate = readings.size() >= 2 ? readings.get(readings.size() - 1).date() : "";
        var endReadValue = readings.size() >= 2 ? readings.get(readings.size() - 1).value() : "";
        var endReadType = readings.size() >= 2 ? readings.get(readings.size() - 1).type() : "";

        // Gas consumption in cubic metres
        var consumptionM3 = "";
        var consM = CONSUMPTION_M3.matcher(sectionText);
        if (consM.find()) {
            consumptionM3 = consM.group(1);
        }

        // Energy consumed in kWh (calorific-value-corrected)
        var energyKwh = "";
        var energyM = ENERGY_USED_GAS.matcher(sectionText);
        if (energyM.find()) {
            energyKwh = energyM.group(1);
        }

        // Standing charge rate and total
        var scRate = "";
        var scTotal = "";
        var scFull = SC_FULL.matcher(sectionText);
        if (scFull.find()) {
            scRate = scFull.group(1);
            rejectConflictingCurrencySuffix(sectionText, scFull.end(), "standingChargeTotalGbp");
            scTotal = scFull.group(2);
        } else {
            var scRateOnly = SC_RATE_ONLY.matcher(sectionText);
            if (scRateOnly.find()) {
                scRate = scRateOnly.group(1);
            }
        }

        // Total gas charge (inc. VAT)
        var totalCost = "";
        var totalM = TOTAL_GAS.matcher(sectionText);
        if (totalM.find()) {
            rejectConflictingCurrencySuffix(sectionText, totalM.end(), "totalCostGbp");
            totalCost = totalM.group(1);
        }

        return new GasRecord(
                requiredDate(billDate, "billDate"),
                requiredDate(billPeriodStart, "billPeriodStart"),
                requiredDate(billPeriodEnd, "billPeriodEnd"),
                requiredText(tariff[0], "tariffName"),
                requiredDate(tariff[1], "tariffPeriodStart"),
                requiredDate(tariff[2], "tariffPeriodEnd"),
                mprn,
                meterId,
                requiredDate(startReadDate, "startReadingDate"),
                requiredDecimal(startReadValue, "startReadingValue"),
                requiredText(startReadType, "startReadingType"),
                requiredDate(endReadDate, "endReadingDate"),
                requiredDecimal(endReadValue, "endReadingValue"),
                requiredText(endReadType, "endReadingType"),
                requiredDecimal(consumptionM3, "consumptionM3"),
                requiredDecimal(energyKwh, "energyUsedKwh"),
                requiredDecimal(unitRate, "unitRatePKwh"),
                requiredDecimal(scRate, "standingChargeRatePDay"),
                requiredGbpAmount(scTotal, "standingChargeTotalGbp"),
                requiredGbpAmount(totalCost, "totalCostGbp"));
    }

    // ── Inner helper types ───────────────────────────────────────────────────
    /**
     * Lightweight holder pairing a PDF {@link Path} with the bill date string
     * extracted from its filename.
     *
     * @param path path to the PDF file
     * @param billDate bill date in {@code yyyy-MM-dd} format
     */
    record PdfEntry(Path path, String billDate) {

    }

    /**
     * One meter reading extracted from a tariff-period section.
     *
     * @param date reading date in {@code yyyy-MM-dd} format
     * @param value reading value as a decimal string (kWh or m³)
     * @param type reading type, e.g. {@code "Smart meter reading"}
     */
    record MeterReading(String date, String value, String type) {

    }
}
