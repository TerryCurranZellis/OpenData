# 1. Introduction

**Document ID:** USER-001  
**Version:** 4.6.0  
**Status:** Current 4.6.0 candidate guidance
**Baseline date:** 15 August 2026  

---

OpenData is a command-line and JavaFX desktop application, compiled for Java 24.
JavaFX 27.0.1.1 sets the provisional runtime minimum at Java 25, pending
release acceptance; builds require JDK 27 or later. It extracts data from external
or local sources, transforms it into validated records and loads it into
Microsoft SQL Server.

| Plugin ID | Data source | Input form |
|---|---|---|
| `ofgem` | Ofgem Energy Price Cap | Public HTML page and XLSX workbook |
| `openmeteo` | Open-Meteo archive API | JSON over HTTPS |
| `octopus` | Octopus Energy customer statements | User-supplied local PDF files |
| `octopus-adjustment` | Corrective Octopus bills | User-supplied local PDF files |
| `electric-demand` | NESO historical Great Britain demand | CKAN catalogue and CSV |
| `electric-supply` | NESO historical Great Britain generation mix | CKAN catalogue and CSV |

OpenData uses a persistent SQL Server plugin registry. Packaged plugin files
are registration sources; only plugins present and enabled in
`core.plugin_registry` can run.

A normal installation sequence is:

1. build and test the application or obtain an accepted runtime package;
2. start the first-run wizard with `init=true` using a disposable database for acceptance;
3. supply temporary administrator credentials, a separate application login and a private AES key location;
4. verify successful setup, the encrypted initial backup and all six supplied registrations disabled;
5. review Settings and enable only the providers intended for testing;
6. run each enabled plugin in dry-run mode, then the combined dry run;
7. perform controlled write-mode acceptance and verify rows, logs and audit; and
8. enable routine execution only after acceptance.

A custom definition can be registered with
`--plugin <id> --register --file <complete-plugin.properties>`. The `--file`
option is not a per-run override.

Use the `opendata-launcher` runtime composition in NetBeans or Maven, with
main class `com.towermarsh.opendata.OpenData` and an intentional working
directory. The Windows packaging script provides GUI and console launchers;
packaged runtime acceptance is still required before distribution. The
`opendata` commands in this guide assume an installed launcher or equivalent
local command wrapper.

The Java entry point logs an `ExecutionStatus` but does not call `System.exit`,
so numeric status codes are not returned to the operating system.
