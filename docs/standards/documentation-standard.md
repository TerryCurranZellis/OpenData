# Documentation Standard

**Document ID:** STD-DOC-001  
**Version:** 4.6.0  
**Status:** Current 4.6.0 documentation standard
**Baseline date:** 15 August 2026  

---

## Authority and structure

Maintained documentation is Markdown under `docs` or a root project policy file.
Generated DOCX, PDF and HTML outputs are products of the documentation engine,
not the authoritative source.

Section indexes must link each maintained page. Architecture pages use numbered
filenames; ADRs use `ADR-NNNN-title.md`; generated manuals use JSON manifests
under `docs/manifests`.

## Document header

A maintained document SHOULD include a level-one title, document ID, version,
status and baseline date. Java-specific documents state the minimum Java
version. Historical release records retain their original dates and version.

## Accuracy rules

- Current behaviour MUST be verified against source, resources, SQL, POM,
  workflows and tests.
- Implemented, planned, deferred, shelved and historical behaviour MUST be
  distinguished.
- Commands MUST reflect the actual main class and packaging model.
- A test claim MUST identify whether it is unit, component, integration or
  acceptance evidence.
- Security examples MUST use placeholders.
- Known defects and release blockers MUST remain visible until corrected and
  verified.
- Documentation examples that are not compiled by Maven MUST be temporarily
  compiled when changed.

## Links and diagrams

Canonical PlantUML source belongs in `docs/diagrams/source`; rendered SVG belongs
in `docs/diagrams/generated`. Reader-facing Markdown embeds target SVG, not
`.puml`. A diagram source and rendered output use the same basename.

Relative links must work from the source file and from its generated manual
context. Avoid machine-specific absolute paths.

## Manifests

Manifest sections are ordered deliberately. Use explicit paths for front matter
and high-level chapters, then narrow glob patterns. Avoid broad patterns that
silently include implementation notes, duplicate indexes or historical material
in a public manual.

## Java source documentation

Document every named type, explicit field, constant, constructor and method,
including private, protected, package-private and test declarations, and every
production `package-info.java`. Record components are documented on the record.
Declare and document otherwise implicit default constructors where appropriate;
preserve existing visibility and construction behaviour. Utilities that are
not instantiable retain their private constructors. Generated record accessors
need not be redeclared merely for documentation.
Describe purpose, parameters (including generic type parameters), returns,
exceptions, resource ownership and failure behaviour as applicable. Use
`{@inheritDoc}` only for an actual inherited contract and add implementation
specifics. Preserve `@since` and update `@version` on changed source.
Retain meaningful JavaFX field and accessor comments without duplicate property
comments or warning suppression.
Run `java scripts/JavaDocumentationAudit.java` and one strict root aggregate
Javadoc with private visibility and DocLint all, as specified in the
[build guide](../development/local-build-test-run.md). Both must report zero
findings, warnings and errors. Do not suppress diagnostics to pass the gate.

## Validation before merge

Check:

1. JSON and Markdown syntax;
2. relative links and image targets;
3. diagram source/output pairs;
4. duplicate ADR numbers and statuses;
5. stale version, package and feature claims;
6. secret-like values and local paths;
7. DOCX/PDF output ordering and cover page; and
8. example code compatibility with the current framework API.

## Presentation across output formats

Use Markdown pipe tables for ordinary tables, with a header and explicit column
alignment where useful. The documentation engine applies a full grid, repeated
headers, navy header shading and alternating light-grey rows to ordinary
tables. DOCX direct grid formatting prevents template styles from suppressing
borders; complex PDF tables (spans, captions or non-text cells) retain Pandoc's
native layout to preserve content and must be reviewed individually.

Use fenced code blocks with an explicit language (for example `java`,
`powershell`, `sql`, `xml`, `json`, or `text`). Use inline backticks for
identifiers and commands. Code must remain searchable and copyable. Do not
convert ordinary code samples into images. Directory and package trees are
canonical PlantUML WBS diagrams with generated SVG references.

The Word reference document at `docs/_templates/template.docx` controls page
settings, headings, body text, headers and footers. The generated DOCX applies
explicit grid borders and `Source Code` / `Verbatim Char` formatting. The
`docxTableStyleId` setting is optional: `null` preserves the style selected by
Pandoc; a non-empty value selects a table style by its internal Word style ID
when that ID exists in the generated document. Change Word defaults in
`config/documentation.json` under `presentation`; the template itself is
not rewritten by the build. The custom syntax highlighting theme is shared by
all formats. Use the existing reference template for other Word styles.

PDF uses XeLaTeX and the local formatting/landscape headers. Images are bounded
by the current page dimensions after explicit sizing; captions must remain
readable. Install the LaTeX packages used in the headers (including
`longtable`, `colortbl`, `fvextra`, `framed` and `pdflscape`). Consolas is
preferred; DejaVu Sans Mono is the fallback when available. HTML and CHM use
the same embedded CSS and syntax theme; avoid relying on modern CSS features
for HTML Help. Presentation colour/size changes should be kept consistent in
the configuration, CSS, LaTeX headers and theme.

After changes, render diagrams, validate links, build each output format, open
the Word documents and PDF, and inspect multi-page tables, code blocks,
portrait/landscape figures, and HTML Help navigation. A successful build does
not replace visual acceptance.
