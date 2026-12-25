# 7. OpenMeteo Weather Plugin

**Document ID:** USER-007  
**Version:** 4.6.0  
**Status:** Runtime implemented; acceptance required  
**Baseline date:** 15 August 2026  

---

OpenMeteo downloads daily minimum, maximum and mean temperature, sunrise,
sunset, daylight duration and WMO weather code from the archive API.

Register and test:

```text
opendata --plugin openmeteo --register
opendata --plugin openmeteo --enable
opendata --plugin openmeteo --dry-run
opendata --plugin openmeteo --execute
```

Normal execution requires `--execute` or `-x`; dry-run uses `--dry-run` or `-n` as its own execution authorisation.

For an installed provider, change supported location and date properties
in Settings after synchronising the definition. Apply related changes together.
The following are illustrative Java properties for a **new** definition; use a
non-personal location for test data and retain the remaining complete catalogue
metadata:

```properties
property.location-key.value=london-example
property.location-name.value=London example
property.latitude.value=51.5074
property.longitude.value=-0.1278
property.timezone.value=Europe/London
property.start-date.value=2025-01-01
property.end-date.value=2025-12-31
```

```text
opendata --plugin openmeteo --register --file C:\OpenData\openmeteo.properties
```

The `--register --file` example is for a new registration only. Use Settings
for eligible installed changes rather than re-registering. The `location-key`
is the stable database identity; changing coordinates while reusing a key can
mix observations for different locations. Plan a distinct location identity
before loading another site. Repeating an unchanged date range
should report no inserts or updates; changed values are updated and new dates are
inserted. Set explicit inclusive `start-date` and `end-date` for reproducible acceptance.
Do not rely on legacy relative-range properties to choose a test interval.
Daily temperatures, daylight and other values are validated and stored using
provider-specific precision; UK-formatted log output is for presentation only.
