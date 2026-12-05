# OpenData 4.4.0 — implementation and validation record

Documentation baseline: 4.0.0.

## Changes

- Consolidated eight provider projects into one `opendata-plugins` JAR, retaining
  six independently executable plugins and original Java package names.
- Kept Core API-only, Common API-dependent, and Plugins API/Common-dependent.
  Kept `opendata-launcher` as a POM-only assembly with explicit integration test
  compiler and Surefire lifecycle bindings. Four production JARs are intended.
- Merged the six classpath catalogue indexes into one index; preserved the six
  original configuration definitions and six SQL resources byte for byte.
- Added generic `CsvRecordReader`, `NesoResourceReader` and
  `NesoResourceDownloader`; added prepared upsert/nullable decimal support in
  `JdbcUpsertExecutor`, file selection/counting in `PathDigestSupport`, and
  typed validation in `ValidationRules`. Refactored both electricity plugins,
  both Octopus plugins, OpenMeteo and Ofgem to use the corresponding shared code.
  Provider SQL, date mapping, PDF parsing and business rules remain local.
- Retained superseded methods as delegating wrappers annotated
  `@Deprecated(since = "4.3.0", forRemoval = true)`; existing historical
  deprecation metadata was preserved. New APIs have `@since 4.4.0`.
- Added final to 1,120 explicit method/constructor parameters; removed 146
  explicitly typed local final modifiers plus 172 final-var modifiers. Relaxed
  unnecessary provider implementation/stage class finality. Existing API/Core
  and Common finality was conservatively retained where changing extension
  contracts could affect invariants. Compact record constructor components and
  implicit lambda parameters follow Java language constraints.
- Updated class-level Javadoc versions, new package inventories, and added
  349 missing method/constructor comments; completed 44 sets of empty tag
  descriptions. The mechanically added descriptions are a baseline for manual
  semantic review, not a substitute for full Javadoc verification.
- Updated documentation configuration, maintained Markdown, four manual
  manifests, three architectural diagrams and their PlantUML source, ADR-0064,
  version script, Windows packaging and release workflow. Rendered the three
  changed SVGs with Graphviz because PlantUML was not installed here.

## Checks performed

| Check | Result |
|---|---|
| All Java source files parsed using JDK 21 compiler tree parser | Passed (syntax only) |
| Explicit method/constructor final parameter and local final audit | Passed for parsed explicit declarations; implicit record/lambda parameters exempt |
| Compile complete API module with JDK 21 | Passed |
| Compile dependency-free Common JDBC and filesystem/date utilities | Passed |
| Compile Core classpath catalogue, GUI definition scanner and application metadata classes | Passed |
| Compile electricity record models and both JDBC load classes | Passed |
| Smoke test with actual compiled classes | Passed: all six catalogue IDs, all six GUI definitions, version 4.4.0, typed validation, sorted file selection and no database access on JDBC dry-run |
| All original Java files retained or relocated | Passed |
| Six plugin configuration and SQL resources unchanged | Passed byte-for-byte |
| Maven POM XML, four JAR packaging types, JSON manifest sections, SVG XML | Passed static checks |

## Outstanding checks and limitations

The environment provides JDK 21 only, has no Maven executable, and cannot resolve
Maven Central. The project requires JDK 26+ for its full reactor build and a JDK
compatible with JavaFX 27. The complete Maven build, actual generated JARs,
third-party-dependent compilation (including CSV/POI/PDFBox/Jackson/JavaFX),
JUnit/Mockito tests, strict Checkstyle, SpotBugs and dependency analysis,
aggregate Javadoc, PlantUML rendering, PowerShell/Windows installer and all
manual generation were therefore not executed. Live SQL Server and external
provider acceptance were not performed. The JUnit regression tests have been
added but are unexecuted in this environment.

The source update is a candidate for local review and validation, not a verified
production release. In particular verify the POM-only launcher's integration
lifecycle and Windows distribution, all remaining final class declarations, and
mechanically added Javadoc descriptions. The shared refactoring is targeted, not
an exhaustive proof that no further provider duplication remains. Existing
historical documentation and historical version references were kept; rendered
manual formats should be regenerated on the workstation. No changes were pushed
to GitHub.
