# 13. Octopus Energy Adjustment Bills

**Document ID:** USER-013-OCTOPUS-ADJUSTMENT  
**Version:** 4.6.0  
**Status:** Current 4.6.0 candidate guidance
**Baseline date:** 15 August 2026  

---

The `octopus-adjustment` plugin imports Octopus Energy adjustment bills that
have already been obtained by the operator.

It is separate from the ordinary `octopus` plugin.

## When to use this plugin

Use `octopus-adjustment` for a recalculated or corrective Octopus bill, for
example after:

- a meter fault or meter replacement;
- corrected meter readings;
- a billing-period recalculation;
- a tariff correction; or
- another historic billing adjustment.

Do not process these PDFs with the ordinary `octopus` plugin.

## Input filename

Example source file:

```text
C:\OpenDataTest\adjustments\A-EXAMPLE-123456789-1.pdf
```

For this synthetic example the configured account prefix is:

```text
A-EXAMPLE
```

The plugin accepts PDF files whose names begin with the configured account
number followed by a hyphen.

The date is not taken from the filename. Dates are parsed from the PDF.

## Example configuration for a new registration

```properties
plugin.id=octopus-adjustment
plugin.display-name=Octopus Energy Adjustments
plugin.description=Parses Octopus Energy adjustment PDF files and stores recalculated electricity and gas billing records separately.
plugin.implementation-class=com.towermarsh.opendata.plugin.octopusadjustment.OctopusAdjustmentPlugin
plugin.enabled=true
plugin.configuration-version=1

dataset.id=octopus-energy-adjustments

property.account.number.value=A-EXAMPLE
property.input.directory.value=C:/OpenDataTest/adjustments/incoming
property.working.directory.value=C:/OpenDataTest/adjustments/working
property.archive.directory.value=C:/OpenDataTest/adjustments/archive
```

## Registration

The first-run wizard registers supplied plugins disabled. For a new external
definition, retain all required metadata from the complete packaged properties
file and use GUI Register from File or:

```text
opendata --plugin octopus-adjustment --register --file C:\OpenDataTest\adjustment.properties
```

Existing matching definitions are retained. The ordinary Settings editor does
not permit account-number changes; arrange an approved protected configuration
change for a different installed account rather than unregistering or replacing
configuration casually. Verify the configured account and paths before enabling.
Check the registered configuration with:

```text
opendata --plugin octopus-adjustment --detail
```

## Dry run

Run a dry run before the first write execution and whenever Octopus changes the
adjustment-bill layout:

```text
opendata --plugin octopus-adjustment --enable
opendata --plugin octopus-adjustment --dry-run
```

Dry run should:

- find matching PDF files;
- calculate source hashes;
- extract PDF text;
- parse electricity and/or gas rows;
- validate the parsed data; and
- report counts and failures.

It does not read the completed-file ledger, load data, create provider run-audit
rows or archive PDFs; it examines matching candidates independently of previous
successful imports.

## Write run

After successful validation:

```text
opendata --plugin octopus-adjustment --execute
```

The write path:

1. discovers matching files;
2. calculates SHA-256;
3. skips previously completed name/hash pairs;
4. extracts PDF text;
5. parses electricity and gas records;
6. loads adjustment-specific database tables;
7. records successful completion in the adjustment-file ledger; and
8. archives committed source PDFs.

## Stored data

Adjustment rows are kept separately from ordinary Octopus data:

```text
octopus.adjustment_electric_data
octopus.adjustment_gas_data
```

This separation is intentional. The adjustment rows describe recalculated
billing and must remain distinguishable from the original statements.

## Reprocessing

If an identical adjustment file has already completed successfully, write mode
skips it.

If a file with the same name has changed content, its SHA-256 changes and it can
be processed as a new source version.

## Failed files

A PDF that cannot be parsed must not be marked completed or archived as a
successful source.

Correct the source/configuration or update the parser if the layout is genuinely
new, then rerun dry-run before write execution.

## Data protection

Adjustment bills can contain account, meter and financial information. Restrict
access to:

- source PDFs;
- archive directories;
- OpenData logs;
- database tables; and
- backups.
