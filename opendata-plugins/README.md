# OpenData Plugins

**Documentation version:** 4.0.0

One Maven JAR packages six independently executable providers. The existing Java
reflection entry points and plugin IDs remain stable. Provider implementation packages use the simplified layout: the root owns registration, configuration, initialisation and finalisation; `extract`, `transform` and `load` own their respective stages. Provider-local models and validators belong directly in `transform`; the two shared family package hierarchies remain.

| Family | Java package suffix | Plugin IDs |
|---|---|---|
| Octopus | `octopus`, `octopusadjustment`, `octopus.common` | `octopus`, `octopus-adjustment` |
| Electricity | `electricdemand`, `electricsupply`, `neso` | `electric-demand`, `electric-supply` |
| Ofgem | `ofgem` | `ofgem` |
| OpenMeteo | `openmeteo` | `openmeteo` |

Java production code is under `src/main/java`, tests under `src/test/java`,
plugin definitions and the common six-entry catalogue under
`src/main/resources/config/plugins`, and provider registration scripts under
`src/main/resources/sql/plugins`. The launcher assembles Core, API, Common and
Plugins without introducing Core-to-provider dependencies.

```powershell
mvn -pl opendata-plugins -am verify
```

For a complete application and integration test build, run `mvn clean install`
from the repository root. Use `mvn -pl opendata-launcher exec:java` to launch.
