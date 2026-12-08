# ADR-0068: Simplify provider implementation package structure

- **Status:** Accepted
- **Date:** 8 December 2026
- **Decision owners:** OpenData maintainers

## Context

Separate initialisation and finalisation packages add package boundaries without adding meaningful responsibility separation. The existing provider-local ownership and five-stage lifecycle remain useful.

## Decision

Use lowercase Java package names under `com.towermarsh.opendata.plugin.<id>`:

```text
plugin.<id>             # entry point, registrar, configuration, initialise, finalise
|-- extract             # source acquisition
|-- transform           # data manipulation
|   |-- model           # optional
|   `-- validate        # optional
`-- load                # persistence
```

Move existing initialisation and finalisation classes into the root, including typed configuration. Preserve all existing transform subpackages and their contents. Keep `plugin.electric` and `plugin.octopus.common` hierarchies unchanged. Tests mirror production packages; remove verified duplicate tests. Apply the same convention to the maintained template.

This supersedes the package-layout portion of ADR-0043. Do not change execution order, public entry points, plugin IDs, database schema, SQL, configuration keys or module dependencies as part of this structural refactor.

## Consequences

Fewer packages and simpler imports; downstream consumers of moved implementation types must update imports and rebuild. The existing five runtime stages and cleanup semantics remain unchanged. Full Maven verification, Javadoc and generated documentation validation are required before release.
