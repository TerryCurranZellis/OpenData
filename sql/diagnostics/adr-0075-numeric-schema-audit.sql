/*
 * ADR-0075 section 2.4 — read-only numeric schema comparison.
 * Select the intended OpenData database in SSMS before executing.
 * Requires visibility of application metadata; does not read user data.
 * No DDL/DML, temporary tables, dynamic SQL, or migrations.
 */
SELECT DB_NAME() AS DatabaseName,
       CONVERT(nvarchar(128), DATABASEPROPERTYEX(DB_NAME(), 'Collation')) AS DatabaseCollation;

;WITH Expected AS (
    SELECT SchemaName, TableName, ColumnName, ExpectedType,
           CONVERT(bit, NullableFlag) AS ExpectedNullable
    FROM (VALUES
        (N'core', N'dataset', N'dataset_id', N'int', 0),
        (N'core', N'dataset', N'is_active', N'bit', 0),
        (N'core', N'ingestion_run', N'ingestion_run_id', N'bigint', 0),
        (N'core', N'ingestion_run', N'dataset_id', N'int', 0),
        (N'core', N'ingestion_run', N'rows_extracted', N'bigint', 0),
        (N'core', N'ingestion_run', N'rows_loaded', N'bigint', 0),
        (N'core', N'ingestion_run', N'rows_rejected', N'bigint', 0),
        -- Computed by DATEDIFF_BIG; NULL while the run is unfinished.
        (N'core', N'ingestion_run', N'duration_ms', N'bigint', 1),
        (N'core', N'source_file', N'source_file_id', N'bigint', 0),
        (N'core', N'source_file', N'ingestion_run_id', N'bigint', 0),
        (N'core', N'source_file', N'size_bytes', N'bigint', 0),
        (N'core', N'ingestion_error', N'ingestion_error_id', N'bigint', 0),
        (N'core', N'ingestion_error', N'ingestion_run_id', N'bigint', 0),
        (N'core', N'ingestion_error', N'source_file_id', N'bigint', 1),
        (N'core', N'ingestion_error', N'source_row_number', N'bigint', 1),
        (N'core', N'application_property', N'is_encrypted', N'bit', 0),
        (N'core', N'plugin_registry', N'is_enabled', N'bit', 0),
        (N'core', N'plugin_registry', N'configuration_version', N'int', 0),
        (N'core', N'PluginRun', N'RowsRead', N'bigint', 0),
        (N'core', N'PluginRun', N'RowsInserted', N'bigint', 0),
        (N'core', N'PluginRun', N'RowsUpdated', N'bigint', 0),
        (N'core', N'PluginRun', N'RowsSkipped', N'bigint', 0),
        (N'electricdemand', N'Demand', N'SettlementPeriod', N'tinyint', 0),
        (N'electricdemand', N'Demand', N'NationalDemandMW', N'decimal(18,3)', 1),
        (N'electricdemand', N'Demand', N'TransmissionSystemDemandMW', N'decimal(18,3)', 1),
        (N'electricdemand', N'Demand', N'EnglandWalesDemandMW', N'decimal(18,3)', 1),
        (N'electricdemand', N'Demand', N'EmbeddedWindMW', N'decimal(18,3)', 1),
        (N'electricdemand', N'Demand', N'EmbeddedSolarMW', N'decimal(18,3)', 1),
        (N'electricdemand', N'Demand', N'PumpingMW', N'decimal(18,3)', 1),
        (N'electricsupply', N'GenerationMix', N'GasMW', N'decimal(18,3)', 1),
        (N'electricsupply', N'GenerationMix', N'CoalMW', N'decimal(18,3)', 1),
        (N'electricsupply', N'GenerationMix', N'NuclearMW', N'decimal(18,3)', 1),
        (N'electricsupply', N'GenerationMix', N'WindMW', N'decimal(18,3)', 1),
        (N'electricsupply', N'GenerationMix', N'EmbeddedWindMW', N'decimal(18,3)', 1),
        (N'electricsupply', N'GenerationMix', N'HydroMW', N'decimal(18,3)', 1),
        (N'electricsupply', N'GenerationMix', N'ImportsMW', N'decimal(18,3)', 1),
        (N'electricsupply', N'GenerationMix', N'BiomassMW', N'decimal(18,3)', 1),
        (N'electricsupply', N'GenerationMix', N'OtherMW', N'decimal(18,3)', 1),
        (N'electricsupply', N'GenerationMix', N'SolarMW', N'decimal(18,3)', 1),
        (N'electricsupply', N'GenerationMix', N'StorageMW', N'decimal(18,3)', 1),
        (N'electricsupply', N'GenerationMix', N'GenerationMW', N'decimal(18,3)', 1),
        (N'electricsupply', N'GenerationMix', N'CarbonIntensity', N'decimal(18,3)', 1),
        (N'octopus', N'statement_file', N'statement_file_id', N'bigint', 0),
        (N'octopus', N'statement_file', N'size_bytes', N'bigint', 0),
        (N'octopus', N'adjustment_file', N'adjustment_file_id', N'bigint', 0),
        (N'octopus', N'adjustment_file', N'size_bytes', N'bigint', 0),
        (N'octopus', N'electric_data', N'start_reading_value', N'decimal(18,6)', 0),
        (N'octopus', N'electric_data', N'end_reading_value', N'decimal(18,6)', 0),
        (N'octopus', N'electric_data', N'energy_used_kwh', N'decimal(18,6)', 0),
        (N'octopus', N'electric_data', N'unit_rate_p_kwh', N'decimal(12,6)', 0),
        (N'octopus', N'electric_data', N'standing_charge_rate_p_day', N'decimal(12,6)', 0),
        (N'octopus', N'electric_data', N'standing_charge_total_gbp', N'decimal(19,6)', 0),
        (N'octopus', N'electric_data', N'total_cost_gbp', N'decimal(19,6)', 0),
        (N'octopus', N'gas_data', N'start_reading_value', N'decimal(18,6)', 0),
        (N'octopus', N'gas_data', N'end_reading_value', N'decimal(18,6)', 0),
        (N'octopus', N'gas_data', N'consumption_m3', N'decimal(18,6)', 0),
        (N'octopus', N'gas_data', N'energy_used_kwh', N'decimal(18,6)', 0),
        (N'octopus', N'gas_data', N'unit_rate_p_kwh', N'decimal(12,6)', 0),
        (N'octopus', N'gas_data', N'standing_charge_rate_p_day', N'decimal(12,6)', 0),
        (N'octopus', N'gas_data', N'standing_charge_total_gbp', N'decimal(19,6)', 0),
        (N'octopus', N'gas_data', N'total_cost_gbp', N'decimal(19,6)', 0),
        (N'octopus', N'adjustment_electric_data', N'start_reading_value', N'decimal(18,6)', 0),
        (N'octopus', N'adjustment_electric_data', N'end_reading_value', N'decimal(18,6)', 0),
        (N'octopus', N'adjustment_electric_data', N'energy_used_kwh', N'decimal(18,6)', 0),
        (N'octopus', N'adjustment_electric_data', N'unit_rate_p_kwh', N'decimal(12,6)', 0),
        (N'octopus', N'adjustment_electric_data', N'standing_charge_rate_p_day', N'decimal(12,6)', 0),
        (N'octopus', N'adjustment_electric_data', N'standing_charge_total_gbp', N'decimal(19,6)', 0),
        (N'octopus', N'adjustment_electric_data', N'total_cost_gbp', N'decimal(19,6)', 0),
        (N'octopus', N'adjustment_gas_data', N'start_reading_value', N'decimal(18,6)', 0),
        (N'octopus', N'adjustment_gas_data', N'end_reading_value', N'decimal(18,6)', 0),
        (N'octopus', N'adjustment_gas_data', N'consumption_m3', N'decimal(18,6)', 0),
        (N'octopus', N'adjustment_gas_data', N'energy_used_kwh', N'decimal(18,6)', 0),
        (N'octopus', N'adjustment_gas_data', N'unit_rate_p_kwh', N'decimal(12,6)', 0),
        (N'octopus', N'adjustment_gas_data', N'standing_charge_rate_p_day', N'decimal(12,6)', 0),
        (N'octopus', N'adjustment_gas_data', N'standing_charge_total_gbp', N'decimal(19,6)', 0),
        (N'octopus', N'adjustment_gas_data', N'total_cost_gbp', N'decimal(19,6)', 0),
        (N'ofgem', N'charge_restriction_region', N'display_order', N'smallint', 0),
        (N'ofgem', N'payment_method', N'display_order', N'smallint', 0),
        (N'ofgem', N'tariff_type', N'display_order', N'smallint', 0),
        (N'ofgem', N'consumption_basis', N'display_order', N'smallint', 0),
        (N'ofgem', N'price_cap_component', N'display_order', N'smallint', 0),
        (N'ofgem', N'charge_restriction_region', N'is_gb_average', N'bit', 0),
        (N'ofgem', N'tariff_type', N'is_derived', N'bit', 0),
        (N'ofgem', N'price_cap_period', N'price_cap_period_id', N'bigint', 0),
        (N'ofgem', N'price_cap_period', N'source_column_reference', N'int', 1),
        (N'ofgem', N'price_cap_period', N'source_file_id', N'bigint', 0),
        (N'ofgem', N'price_cap_period', N'is_current', N'bit', 0),
        (N'ofgem', N'price_cap_level', N'price_cap_period_id', N'bigint', 0),
        (N'ofgem', N'price_cap_level', N'ingestion_run_id', N'bigint', 0),
        (N'ofgem', N'price_cap_level', N'amount_gbp', N'decimal(19,6)', 0),
        (N'ofgem', N'price_cap_level', N'vat_included', N'bit', 0),
        (N'ofgem', N'price_cap_component_value', N'price_cap_period_id', N'bigint', 0),
        (N'ofgem', N'price_cap_component_value', N'ingestion_run_id', N'bigint', 0),
        (N'ofgem', N'price_cap_component_value', N'amount_gbp', N'decimal(19,6)', 1),
        (N'ofgem', N'price_cap_component_value', N'is_levelised', N'bit', 0),
        (N'openmeteo', N'Location', N'LocationId', N'bigint', 0),
        (N'openmeteo', N'Location', N'Latitude', N'decimal(9,6)', 0),
        (N'openmeteo', N'Location', N'Longitude', N'decimal(9,6)', 0),
        (N'openmeteo', N'DailyWeather', N'LocationId', N'bigint', 0),
        (N'openmeteo', N'DailyWeather', N'MinimumTemperatureC', N'decimal(6,2)', 0),
        (N'openmeteo', N'DailyWeather', N'MaximumTemperatureC', N'decimal(6,2)', 0),
        (N'openmeteo', N'DailyWeather', N'MeanTemperatureC', N'decimal(6,2)', 0),
        (N'openmeteo', N'DailyWeather', N'DaylightMinutes', N'smallint', 0),
        (N'openmeteo', N'DailyWeather', N'WeatherCode', N'smallint', 0)
    ) AS v(SchemaName, TableName, ColumnName, ExpectedType, NullableFlag)
), Actual AS (
    SELECT s.name AS SchemaName, t.name AS TableName, c.name AS ColumnName,
           CASE WHEN ty.name IN (N'decimal', N'numeric')
                THEN CONCAT(ty.name, N'(', c.precision, N',', c.scale, N')')
                WHEN ty.name = N'float'
                THEN CONCAT(ty.name, N'(', c.precision, N')')
                ELSE ty.name END AS ActualType,
           c.is_nullable AS ActualNullable, c.is_identity AS IsIdentity
    FROM sys.tables AS t
    JOIN sys.schemas AS s ON t.schema_id = s.schema_id
    JOIN sys.columns AS c ON t.object_id = c.object_id
    JOIN sys.types AS ty ON c.user_type_id = ty.user_type_id
    WHERE s.name IN (N'core', N'electricdemand', N'electricsupply',
                     N'octopus', N'ofgem', N'openmeteo')
      AND (c.system_type_id IN (48, 52, 56, 59, 60, 62, 104, 106, 108, 122, 127)
           OR EXISTS (SELECT 1 FROM Expected AS e
                      WHERE e.SchemaName = s.name AND e.TableName = t.name
                        AND e.ColumnName = c.name))
)
SELECT COALESCE(e.SchemaName, a.SchemaName) AS SchemaName,
       COALESCE(e.TableName, a.TableName) AS TableName,
       COALESCE(e.ColumnName, a.ColumnName) AS ColumnName,
       e.ExpectedType, a.ActualType, e.ExpectedNullable, a.ActualNullable, a.IsIdentity,
       CASE WHEN e.ColumnName IS NULL THEN N'UNLISTED'
            WHEN a.ColumnName IS NULL THEN N'MISSING'
            WHEN e.ExpectedType <> a.ActualType
              OR e.ExpectedNullable <> a.ActualNullable THEN N'DIFFERENT'
            ELSE N'MATCH' END AS ReviewStatus
FROM Expected AS e
FULL OUTER JOIN Actual AS a
    ON e.SchemaName = a.SchemaName AND e.TableName = a.TableName AND e.ColumnName = a.ColumnName
ORDER BY SchemaName, TableName, ColumnName;

-- Optional computed-column verification. The main result compares types and
-- nullability only; compare this definition and persistence flag with DDL.
SELECT s.name AS SchemaName, t.name AS TableName, c.name AS ColumnName,
       c.definition AS ComputedDefinition, c.is_persisted AS IsPersisted
FROM sys.computed_columns AS c
JOIN sys.tables AS t ON c.object_id = t.object_id
JOIN sys.schemas AS s ON t.schema_id = s.schema_id
WHERE s.name = N'core' AND t.name = N'ingestion_run'
  AND c.name = N'duration_ms';
