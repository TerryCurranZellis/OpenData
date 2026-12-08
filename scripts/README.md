# Documentation Scripts

## Manifest-driven builder

`Invoke-Documentation.ps1` defines the maintained documentation function. Load it into the current PowerShell session and invoke it from the repository root:

```powershell
. .\scripts\Invoke-Documentation.ps1

# Build every manifest in every format
Invoke-Documentation -Action All

# Build every manifest as DOCX
Invoke-Documentation -ProjectRoot $PWD -Action Build -Document All -Format Docx

# Build selected manifests
Invoke-Documentation -ProjectRoot $PWD -Action Build `
  -Document TechnicalUserGuide,AdministratorGuide `
  -Format Docx

# Validate Markdown, manifests, templates and diagrams
Invoke-Documentation -ProjectRoot $PWD -Action Test -FailOnWarning

# Remove generated manuals and non-SVG diagram intermediates
Invoke-Documentation -ProjectRoot $PWD -Action Clean
```

`-Action All` is an alias for `-Action Build -Document All`. All document manifests matching the configured pattern are discovered at runtime. No document id is hard-coded in the script.

### Parameters

| Parameter | Default | Description |
|---|---|---|
| `-Action` | `Build` | `Build`, `Test`, `Clean`, or `All` |
| `-ProjectRoot` | auto-detected | Optional repository root containing `config/documentation.json` |
| `-Document` | `All` | One or more manifest ids, manifest base names, output base names, or `All` |
| `-Format` | `All` | `Html`, `Docx`, `Pdf`, `Chm`, `All` (all four), or `None` |
| `-ReferenceDoc` | manifest/default | Optional DOCX reference document override |
| `-RenderDiagrams` | false | Render PlantUML SVG files before building |
| `-FailOnWarning` | false | Treat validation warnings as errors |

`Build-Documentation.ps1` and `Validate-Documentation.ps1` are maintained wrappers around the manifest-driven `Invoke-Documentation` function. Running `Invoke-Documentation.ps1` directly now builds all manifests in all four formats, rather than DOCX only. A format failure is reported, and remaining formats/manuals are still attempted; a build with any failure ends with a non-success result.

```powershell
.\scripts\Validate-Documentation.ps1 -FailOnWarning
.\scripts\Build-Documentation.ps1 -Document All -Format All -RenderDiagrams
# Preview without optional PDF/CHM dependencies:
.\scripts\Build-Documentation.ps1 -Document All -Format Docx
.\scripts\Test-DocumentationContent.ps1 -CsvPath 'docs/build/documentation-content-audit.csv'
```

The output directory is `docs/build`. Four manifests should yield four HTML, four DOCX, four PDF and four CHM files when all toolchains are present. The real GUI screenshots must replace the [temporary placeholders](../docs/screenshots/README.md) before release.

## Document discovery and composition

Global settings and inherited defaults are stored in `config/documentation.json`. One JSON manifest per output document is stored in `docs/manifests`.

The assembly order is fixed by the generic engine:

1. Cover page.
2. Copyright page.
3. Revision history.
4. Format-aware table of contents.
5. Ordered Markdown sections.

`docs/_filters/document-toc.lua` inserts the TOC at the generated marker. DOCX receives a native Word TOC field with field refresh enabled, PDF receives a LaTeX TOC, and HTML receives linked contents. Automatic HTML/PDF title blocks are suppressed so the cover remains first. The Pandoc `--toc` option is intentionally not used because it would place the TOC before body-based front matter.

## PlantUML

`Convert-PlantUml.ps1` defines the maintained rendering function and contains no local-machine invocation:

```powershell
. .\scripts\Convert-PlantUml.ps1
Convert-PlantUml -ProjectRoot $PWD -Format svg -Clean
```

Canonical `.puml` files belong in `docs/diagrams/source`; rendered SVG files belong in `docs/diagrams/generated`.

## Page orientation and image size

The `landscape.lua` filter creates A4 landscape sections for explicitly marked figures and tables, converts Markdown page breaks to DOCX page breaks, and redirects SVG references to PDF intermediates for LaTeX output. DOCX image bounds are applied after Pandoc using the configured portrait and landscape dimensions.

Maintained scripts target Windows PowerShell 5.1. Pandoc must be on `PATH`; diagram rendering requires Java and the configured PlantUML JAR. PDF output additionally requires the configured LaTeX engine and either `rsvg-convert` or Inkscape.

## Configuration encryption key

`New-ConfigurationEncryptionKey.ps1` creates the random AES-256 key in a
**private location outside the project repository**:

```powershell
.\scripts\New-ConfigurationEncryptionKey.ps1 `
    -Path 'C:\ProgramData\OpenData\security\database.key'
```

Set `security.aes-key-file=C:/ProgramData/OpenData/security/database.key` in
`config/application.properties`, read by the normal configuration loader.
Do not require an environment variable or JVM property for this setting.

Protect the key file using NTFS ACLs; never commit it. For migration and
startup instructions see `docs/guides/database-configuration-and-security.md`.

## PDF output and front-matter pagination

PDF generation writes to a unique `.partial.pdf` file in `docs/build`. A successful non-empty result replaces the destination PDF; a failed conversion removes the temporary output and preserves any previously successful destination. Cleanup failures produce a warning. The existing per-format error handler continues other formats and manuals. Previously generated output may therefore be older than a failed build; check the final build status before publishing. Abrupt process termination may leave a temporary file; use the existing Clean action when no build is running.

The `defaultDocument` options `tocStartNewPage` and `contentStartNewPage` independently control native DOCX/PDF page breaks and HTML print breaks. Both default to `true` and may be overridden at the top level of each JSON manifest. The main-content boundary works even if the TOC is disabled. CHM is not paginated. The existing front-matter page breaks and chapter boundaries are unchanged.

The native-command runner enforces the configured timeouts (seconds): `processTimeoutSeconds` (300) for HTML, DOCX and HTML Help topic preparation, `pdfTimeoutSeconds` (600) for Pandoc PDF generation, and `svgConversionTimeoutSeconds` (120) per SVG conversion. Each invocation has its own deadline; this is not a total build timeout. Native output is drained concurrently and displayed with verbose logging after completion. On timeout the runner attempts to terminate the process tree (including the PDF engine) and throws a contextual error; temporary PDF outputs and SVG conversion intermediates are cleaned up by their callers. The separate HTML Help compiler and PlantUML renderer are not covered by this runner. The implementation targets Windows PowerShell 5.1 and modern PowerShell; verify process termination on the deployment machine.

## Application Help and Windows packaging

Generate the end-user Help with `.\scripts\Build-Documentation.ps1 -Document UserGuide -Format Chm`. OpenData looks for `OpenData-User-Guide.chm` in the installed `app/help` folder or the source checkout's `docs/build` directory (including `help/UserGuide`). Launching from a nested Maven module is supported. If Help is missing or cannot be launched, the built-in JavaFX Help viewer remains available.

`Build-Windows-Package.ps1` builds the User Guide CHM before packaging by default, requiring Pandoc and Microsoft HTML Help Workshop. Use `-SkipHelpBuild` to reuse an existing published CHM or deliberately package without compiled Help when it is unavailable. A failed automatic Help build stops packaging rather than silently distributing stale Help. Other manuals are not packaged.

## Hierarchical CHM navigation

The CHM build uses `docs/_filters/chm-contents.lua` to create a nested `.hhc` sitemap directly from the same Pandoc document that generates `index.htm`. The Contents panel links to actual heading anchors, excludes `.unlisted` headings and supports `defaultDocument.chmContentsDepth` (default 3, range 1–6) with per-manifest overrides. The CHM omits the duplicate in-page TOC; its Contents pane and full-text search remain available. DOCX, PDF and normal HTML retain their manifest-controlled TOC. Rebuild a CHM to refresh its navigation; no Java rebuild is needed for an already updated Help launcher.
