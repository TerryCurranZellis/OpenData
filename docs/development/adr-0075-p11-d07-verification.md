# ADR-0075 P11-D07 verification procedure

**Candidate:** 4.6.0  
**Status:** Source preparation delivered; owner execution pending.

Run from the repository root on the Windows development JDK 27 or later.
Retain the logs with the tested Git commit. Do not run writes against a live
database for these package smoke tests.

## B–E: build, dependencies, documentation examples and Javadoc

```powershell
git pull --ff-only
git rev-parse HEAD
git status --short
mvn --version
mvn "-Dquality.failOnViolation=true" clean install
if ($LASTEXITCODE -ne 0) { throw 'Strict Maven build failed' }

.\scripts\Export-DependencyAudit.ps1 -SkipInstall
.\scripts\Test-DocumentationExamples.ps1

java .\scripts\JavaDocumentationAudit.java
if ($LASTEXITCODE -ne 0) { throw 'Source audit failed' }
mvn -DskipTests "-Dopendata.javadoc.doclint=all" "-Dopendata.javadoc.failOnWarnings=true" javadoc:aggregate
if ($LASTEXITCODE -ne 0) { throw 'Aggregate Javadoc failed' }
```

Retain Surefire, Checkstyle, SpotBugs, JaCoCo and dependency-analysis results.
Review target/dependency-audit (effective POM, dependency graph, runtime
dependencies and build-plugin resolution for the parent and four modules).
The preview Microsoft JDBC driver remains a release decision; no driver
upgrade has been made here. Review the known commons-math3 automatic-module
warning separately from Javadoc. The prior source audit counted 527 files
and 3,760 declarations; the documentation examples are outside that audit
and compiled separately. The expected result is zero source findings and
zero aggregate Javadoc warnings/errors, not zero warnings from every JVM.

## F: Windows app image

Only after the above checks pass:

```powershell
.\scripts\Build-Windows-Package.ps1 -Type app-image -SkipBuild -SkipHelpBuild
Get-ChildItem .\target\jpackage-input -Filter 'opendata-*.jar'
Get-ChildItem .\target\jpackage\OpenData
```

SkipBuild requires the just-installed reactor. SkipHelpBuild reuses the
D06 compiled CHM; check its presence and freshness before packaging.
The expected sibling JARs are opendata-api, opendata-core, opendata-plugins
and opendata-launcher, all version 4.6.0; there must be no Common JAR.
Both Windows launchers must exist; the runtime must be bundled. An app-image
build automatically removes the previous `target/jpackage/OpenData` image
immediately before invoking jpackage, even with `-SkipBuild`. Close running
instances first and retain any configuration, logs or prior image needed for
evidence outside that generated directory. Other installer files in
`target/jpackage` are preserved. Packaging does not prove runtime success.

## G: package smoke tests

Use a dedicated writable working directory outside the source tree, and
avoid production configuration and customer data. In that directory:

- Run the fully qualified OpenData-CLI.exe with --help, inspect output and
  confirm no setup or provider writes.
- Run the GUI launcher and verify startup/About version 4.6.0, then close.
  On a clean directory the setup wizard may take precedence; cancel without
  provisioning if exercising only startup.
- Verify Help opens the packaged User Guide CHM when available; exercise
  fallback without CHM in a separate test copy.
- With approved disposable configuration, verify registry list, all six
  providers, plugin detail, dry run and live logging.
- Review actual runtime versions, JavaFX native libraries, JAR inventory,
  licences and absence of private material. Test the Java 25 provisional
  runtime separately using the built classpath, not the bundled JDK 27.
- Record app-image results before attempting EXE/MSI installers.

Do not infer plugin success from process exit alone; the current entry point
does not map every failure status to a nonzero OS exit code. Full fresh
SQL Server acceptance, transaction/replay/cancellation and approved merge
remain D08. Visual manual and screenshot review remain release gates.
