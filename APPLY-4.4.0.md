# Applying the OpenData 4.4.0 source update

Documentation baseline: 4.0.0. Application artifact version: 4.4.0.

Base: uploaded `OpenData-main(9).zip`, commit
`5f385241cd68f283e47e4493764deb1bc8bb106f`.

## Before extracting

Create or check out your local development branch, confirm that the working tree
is clean, and back up local configuration, keys and any untracked files. The
archive does not contain a `.git` directory and will not delete files already
in the checkout. Remove the eight obsolete provider Maven project directories
from Git before extracting the archive. Run from the repository root:

```powershell
git status
git switch -c refactor/4.4.0-plugin-consolidation
# Omit the preceding command if you have already created your branch.
$obsolete = @(
    'opendata-plugin-electric-demand',
    'opendata-plugin-electric-supply',
    'opendata-plugin-electricity-common',
    'opendata-plugin-octopus',
    'opendata-plugin-octopus-adjustment',
    'opendata-plugin-octopus-common',
    'opendata-plugin-ofgem',
    'opendata-plugin-openmeteo'
)
foreach ($module in $obsolete) {
    git rm -r -- "opendata-plugins/$module"
    if ($LASTEXITCODE -ne 0) { throw "Unable to remove tracked module $module" }
}
Expand-Archive -LiteralPath 'C:\Downloads\OpenData-4.4.0-source.zip' -DestinationPath . -Force
```

Adjust the ZIP path to its actual download location. If old ignored `target`
folders remain under those obsolete module directories, remove those build-only
folders separately after checking their contents. The compatibility scanner can
still discover legacy source directories, so do not leave obsolete provider source
files in the checkout. Do not delete local database credentials or keys.

## Build and verify

Use the project's supported JDK (26 or later, compatible with its JavaFX 27
dependency) and Maven 3.9 or later. In NetBeans, reload the root Maven project
and close any obsolete provider project nodes.

```powershell
mvn -version
mvn -Dquality.failOnViolation=true clean install
mvn -DskipTests javadoc:aggregate
mvn -pl opendata-launcher exec:java
```

Expect the four production JARs in each module's `target` directory and Maven's
normal local repository. `opendata-launcher` and the root parent are POM artifacts,
not production JARs. The launcher remains necessary to assemble the runtime
classpath without making Core depend on provider implementations.

Validate all six plugin registrations, dry-runs, live SQL loads, GUI/CLI operation,
repeat-run handling and installer packaging. Test all new and existing JUnit
cases and review Javadoc/quality warnings before committing. Generate all manuals:

```powershell
.\scripts\Validate-Documentation.ps1 -FailOnWarning
.\scripts\Build-Documentation.ps1 -Document All -Format All -RenderDiagrams
```

The documentation configuration deliberately stays at 4.0.0. Historical release
records retain historical version numbers. See `VALIDATION-4.4.0.md` for the
validation performed and outstanding checks. After local acceptance:

```powershell
git add -A
git diff --cached --stat
git diff --cached --check
git commit -m "Consolidate OpenData plugins and shared processing for 4.4.0"
```
