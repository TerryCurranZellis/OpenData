# PlantUML Source Directory

This is the canonical source location for OpenData documentation diagrams.
Store one diagram per flat `.puml` file with a unique stable basename.
Supported diagram types include UML and WBS. The matching SVG is generated in
`../generated`. Reusable presentation settings belong in the local
[_opendata-style.iuml](_opendata-style.iuml) include, not a separately rendered
`.puml` file.

Every PlantUML source must:

- contain one matching start/end document pair, such as `@startuml` / `@enduml` or `@startwbs` / `@endwbs`;
- use the local presentation include and no remote includes;
- accurately describe current behaviour or clearly label historical/proposed behaviour;
- use quoted labels with escaped line breaks rather than physical newlines;
- have a matching generated SVG and an entry in the [diagram index](../README.md).

Use WBS for directory/package trees and preserve code snippets as searchable text.
Review each render at normal document scale and regenerate after modifying source
or shared styles. Do not manually edit generated SVGs.

GUI screenshots are separate authentic captures under [docs/screenshots](../../screenshots/README.md).
