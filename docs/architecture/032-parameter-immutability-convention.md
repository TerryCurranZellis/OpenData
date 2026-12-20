# ADR-032: Java Method Parameter Immutability Convention

**Document ID:** ADR-032  
**Version:** 1.0  
**Status:** Accepted  
**Last Updated:** 2026-12-06  
**Decision Date:** 2026-12-06

---

## Status

Accepted

## Context

The OpenData codebase had accumulated inconsistent use of the `final` keyword on method parameters across different modules and components. Some files had been updated to remove `final` from parameters, while others retained the modifier. This inconsistency created:

1. **Cognitive friction** - Developers encountered mixed patterns when reading and writing code
2. **Maintenance burden** - Code reviews required discussions about parameter mutability conventions
3. **Style compliance gaps** - No clear, enforced standard existed across the entire codebase
4. **Tool compatibility** - Some code analysis and linting tools flag excessive `final` declarations as verbose

The question was whether method parameters should be declared as `final` to prevent accidental reassignment, or whether Java's standard parameter-passing semantics combined with modern IDE warnings and linting are sufficient.

## Decision

**All method parameters will be declared WITHOUT the `final` keyword throughout the OpenData codebase.**

This decision applies to:
- Public, protected, and private method parameters
- Constructor parameters  
- Lambda expression parameters
- Test method parameters
- All current modules: Core, Plugins, API and Launcher; also examples and templates

This decision explicitly does NOT affect:
- Class field declarations (`private final String field;` remains valid)
- Local variable declarations within methods (`final String local = ...;`)
- Class-level declarations (`public final class MyClass`)

## Consequences

### Positive

- **Consistency** - A single, clear convention applied uniformly across all 153 affected Java files
- **Reduced verbosity** - Method signatures are more concise and readable without the `final` modifier
- **Modern Java style** - Aligns with contemporary Java conventions where parameter immutability is assumed unless explicitly documented
- **IDE support** - Modern IDEs (IntelliJ IDEA, Eclipse, VS Code) provide warnings for accidental parameter reassignment regardless of the `final` keyword
- **Easier adoption** - New contributors face a simpler, single-pattern convention
- **Maintenance simplicity** - Removes need for decision-making about parameter immutability during code reviews

### Negative

- **Loss of compile-time safety** - Accidental parameter reassignment will not be caught at compile time
- **Requires discipline** - Developers must rely on code review and IDE warnings rather than compiler enforcement
- **Existing legacy code** - Any external code or examples integrating with OpenData may expect or encourage `final` parameters
- **Breaking pattern** - For developers coming from codebases that mandate `final` on parameters, this may feel less safe

## Rationale

Modern Java development practices have shifted away from mandatory `final` modifiers on method parameters. The rationale for this decision includes:

1. **Compiler safety is secondary** - Parameter reassignment is exceedingly rare in well-written code and is easily caught by IDE warnings
2. **Readability over safety theatre** - The `final` keyword adds visual noise without commensurate safety benefit
3. **IDE maturity** - Contemporary development environments reliably flag attempts to modify parameters
4. **Code style authority** - Google's Java Style Guide, Effective Java (3rd Ed.), and the Java community generally favor omitting `final` on parameters

## Alternatives Considered

### Keep `final` on all parameters
- **Rejected because**: Adds verbosity without preventing real bugs; conflicts with modern Java style conventions; creates friction with IDE tooling that ignores the modifier

### Leave as inconsistent
- **Rejected because**: The inconsistency requires coordination during code reviews and confuses contributors about the project's expectations

### Use a checker tool (e.g., Checkstyle rule)
- **Rejected because**: Would still require the verbose syntax; better to standardize on the absence of `final`

## Implementation

The removal of `final` from method parameters was implemented systematically:

1. All 153 Java files containing method parameters with `final` were identified
2. A regex-based find-and-replace operation removed `final` from parameter declarations in method signatures
3. Verification confirmed:
   - All `final` modifiers on method parameters were removed
   - No `final` modifiers on class fields, local variables, or class declarations were affected
   - No syntactic or semantic errors were introduced
4. Changes were committed as a single atomic commit with comprehensive message

**Affected modules:**
- `opendata-core` (51 files modified)
- `opendata-plugins` (71 files modified)  
- `opendata-common` (4 files modified)
- `docs/examples` and `docs/templates` (13 files modified)
- `opendata-api` (1 file modified)

**Total change:** 153 files, 474 insertions/deletions (purely the removal of `final` keyword)

## Verification

The decision was verified by:

1. Grep pattern matching confirmed zero remaining `final` modifiers in method parameter declarations
2. Manual spot-checking confirmed the semantic correctness of changes
3. Project builds without errors or warnings
4. No functional changes to method signatures—only syntactic removal of the `final` keyword

## Related Documentation

- [ADR-018: Testing and Quality](./018-testing-and-quality.md) - Describes Checkstyle and other quality tools
- [ADR-031: Module Boundaries 4.1 Review](./031-module-boundaries-4.1-review.md) - Describes module structure and dependency rules

## Future Considerations

If this decision requires revision:

1. A Checkstyle rule could be added to forbid `final` on parameters and enforce the convention
2. Javadoc conventions could be updated to document parameter mutability expectations where applicable
3. Code review checklists should explicitly mention this convention for new contributors
