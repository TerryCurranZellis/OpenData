/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/*
 * ADR-0075 section 2.6 — P10-U01 text schema inventory.
 * Read-only metadata inspection; execute in the deployed OpenData database.
 * Baseline: c730e25bf359c98b201ee450da58db486f7c3584.
 * No user data, DDL, persistent tables or server configuration changes.
 * Expected max_length is bytes (nvarchar/nchar lengths use byte-pairs).
 * An expected database-default column collation is a review target,
 * not evidence that a deployed column was originally created that way.
 */

SET NOCOUNT ON;

SELECT DB_NAME() AS database_name,
       CONVERT(nvarchar(128), DATABASEPROPERTYEX(DB_NAME(), 'Collation')) AS database_collation,
       CONVERT(nvarchar(128), SERVERPROPERTY('Collation')) AS server_collation,
       CONVERT(nvarchar(128), SERVERPROPERTY('ProductVersion')) AS product_version,
       CONVERT(nvarchar(128), SERVERPROPERTY('Edition')) AS edition;

DECLARE @expected TABLE (
    schema_name sysname NOT NULL,
    table_name sysname NOT NULL,
    column_name sysname NOT NULL,
    type_name sysname NOT NULL,
    max_length smallint NOT NULL,
    is_nullable bit NOT NULL,
    PRIMARY KEY (schema_name, table_name, column_name)
);

INSERT INTO @expected
    (schema_name, table_name, column_name, type_name, max_length, is_nullable)
VALUES
    (N'core', N'schema_version', N'version', N'varchar', 20, 0),
    (N'core', N'schema_version', N'description', N'nvarchar', 400, 0),
    (N'core', N'dataset', N'plugin_code', N'varchar', 50, 0),
    (N'core', N'dataset', N'dataset_code', N'varchar', 100, 0),
    (N'core', N'dataset', N'dataset_name', N'nvarchar', 400, 0),
    (N'core', N'dataset', N'publisher_name', N'nvarchar', 400, 0),
    (N'core', N'dataset', N'description', N'nvarchar', 2000, 1),
    (N'core', N'dataset', N'source_page_url', N'nvarchar', 4096, 1),
    (N'core', N'ingestion_run', N'status', N'varchar', 32, 0),
    (N'core', N'ingestion_run', N'source_page_url', N'nvarchar', 4096, 1),
    (N'core', N'ingestion_run', N'host_name', N'nvarchar', 510, 1),
    (N'core', N'ingestion_run', N'application_version', N'varchar', 50, 1),
    (N'core', N'ingestion_run', N'status_message', N'nvarchar', 4000, 1),
    (N'core', N'source_file', N'source_uri', N'nvarchar', 4096, 0),
    (N'core', N'source_file', N'original_file_name', N'nvarchar', 1024, 0),
    (N'core', N'source_file', N'content_type', N'nvarchar', 510, 1),
    (N'core', N'source_file', N'sha256', N'char', 64, 0),
    (N'core', N'ingestion_error', N'processing_stage', N'varchar', 50, 0),
    (N'core', N'ingestion_error', N'error_code', N'varchar', 100, 1),
    (N'core', N'ingestion_error', N'error_message', N'nvarchar', 8000, 0),
    (N'core', N'ingestion_error', N'raw_payload', N'nvarchar', -1, 1),
    (N'core', N'application_property', N'property_key', N'varchar', 200, 0),
    (N'core', N'application_property', N'property_value', N'nvarchar', -1, 0),
    (N'core', N'plugin_property', N'plugin_id', N'varchar', 100, 0),
    (N'core', N'plugin_property', N'property_key', N'varchar', 200, 0),
    (N'core', N'plugin_property', N'property_value', N'nvarchar', -1, 0),
    (N'core', N'plugin_registry', N'plugin_id', N'varchar', 100, 0),
    (N'core', N'plugin_registry', N'display_name', N'nvarchar', 400, 0),
    (N'core', N'plugin_registry', N'description', N'nvarchar', 2000, 0),
    (N'core', N'plugin_registry', N'implementation_class', N'varchar', 500, 0),
    (N'core', N'PluginRun', N'PluginId', N'nvarchar', 200, 0),
    (N'core', N'PluginRun', N'Status', N'varchar', 20, 0),
    (N'core', N'PluginRun', N'ThreadName', N'nvarchar', 256, 0),
    (N'core', N'PluginRun', N'HostName', N'nvarchar', 256, 0),
    (N'core', N'PluginRun', N'ErrorMessage', N'nvarchar', 8000, 1),
    (N'octopus', N'adjustment_file', N'file_name', N'nvarchar', 520, 0),
    (N'octopus', N'adjustment_file', N'sha256', N'char', 64, 0),
    (N'octopus', N'adjustment_file', N'status', N'varchar', 20, 0),
    (N'octopus', N'adjustment_file', N'failure_message', N'nvarchar', 4000, 1),
    (N'octopus', N'adjustment_electric_data', N'tariff_name', N'nvarchar', 400, 0),
    (N'octopus', N'adjustment_electric_data', N'mpan', N'varchar', 13, 0),
    (N'octopus', N'adjustment_electric_data', N'meter_id', N'varchar', 100, 0),
    (N'octopus', N'adjustment_electric_data', N'start_reading_type', N'nvarchar', 200, 0),
    (N'octopus', N'adjustment_electric_data', N'end_reading_type', N'nvarchar', 200, 0),
    (N'octopus', N'adjustment_gas_data', N'tariff_name', N'nvarchar', 400, 0),
    (N'octopus', N'adjustment_gas_data', N'mprn', N'varchar', 20, 0),
    (N'octopus', N'adjustment_gas_data', N'meter_id', N'varchar', 100, 0),
    (N'octopus', N'adjustment_gas_data', N'start_reading_type', N'nvarchar', 200, 0),
    (N'octopus', N'adjustment_gas_data', N'end_reading_type', N'nvarchar', 200, 0),
    (N'octopus', N'statement_file', N'file_name', N'nvarchar', 520, 0),
    (N'octopus', N'statement_file', N'sha256', N'char', 64, 0),
    (N'octopus', N'statement_file', N'status', N'varchar', 20, 0),
    (N'octopus', N'statement_file', N'failure_message', N'nvarchar', 4000, 1),
    (N'octopus', N'electric_data', N'tariff_name', N'nvarchar', 400, 0),
    (N'octopus', N'electric_data', N'mpan', N'varchar', 13, 0),
    (N'octopus', N'electric_data', N'meter_id', N'varchar', 100, 0),
    (N'octopus', N'electric_data', N'start_reading_type', N'nvarchar', 200, 0),
    (N'octopus', N'electric_data', N'end_reading_type', N'nvarchar', 200, 0),
    (N'octopus', N'gas_data', N'tariff_name', N'nvarchar', 400, 0),
    (N'octopus', N'gas_data', N'mprn', N'varchar', 20, 0),
    (N'octopus', N'gas_data', N'meter_id', N'varchar', 100, 0),
    (N'octopus', N'gas_data', N'start_reading_type', N'nvarchar', 200, 0),
    (N'octopus', N'gas_data', N'end_reading_type', N'nvarchar', 200, 0),
    (N'ofgem', N'charge_restriction_region', N'region_code', N'varchar', 40, 0),
    (N'ofgem', N'charge_restriction_region', N'region_name', N'nvarchar', 200, 0),
    (N'ofgem', N'payment_method', N'payment_method_code', N'varchar', 30, 0),
    (N'ofgem', N'payment_method', N'payment_method_name', N'nvarchar', 200, 0),
    (N'ofgem', N'tariff_type', N'tariff_type_code', N'varchar', 40, 0),
    (N'ofgem', N'tariff_type', N'tariff_type_name', N'nvarchar', 300, 0),
    (N'ofgem', N'tariff_type', N'fuel_code', N'varchar', 20, 0),
    (N'ofgem', N'tariff_type', N'metering_arrangement', N'varchar', 30, 1),
    (N'ofgem', N'consumption_basis', N'consumption_basis_code', N'varchar', 20, 0),
    (N'ofgem', N'consumption_basis', N'consumption_basis_name', N'nvarchar', 200, 0),
    (N'ofgem', N'price_cap_period', N'period_name', N'nvarchar', 200, 0),
    (N'ofgem', N'price_cap_level', N'region_code', N'varchar', 40, 0),
    (N'ofgem', N'price_cap_level', N'payment_method_code', N'varchar', 30, 0),
    (N'ofgem', N'price_cap_level', N'tariff_type_code', N'varchar', 40, 0),
    (N'ofgem', N'price_cap_level', N'consumption_basis_code', N'varchar', 20, 0),
    (N'ofgem', N'price_cap_level', N'source_sheet', N'nvarchar', 256, 0),
    (N'ofgem', N'price_cap_level', N'source_cell', N'varchar', 20, 0),
    (N'ofgem', N'price_cap_component', N'component_code', N'varchar', 20, 0),
    (N'ofgem', N'price_cap_component', N'component_name', N'nvarchar', 300, 0),
    (N'ofgem', N'price_cap_component', N'description', N'nvarchar', 2000, 1),
    (N'ofgem', N'price_cap_component_value', N'region_code', N'varchar', 40, 0),
    (N'ofgem', N'price_cap_component_value', N'payment_method_code', N'varchar', 30, 0),
    (N'ofgem', N'price_cap_component_value', N'tariff_type_code', N'varchar', 40, 0),
    (N'ofgem', N'price_cap_component_value', N'consumption_basis_code', N'varchar', 20, 0),
    (N'ofgem', N'price_cap_component_value', N'component_code', N'varchar', 20, 0),
    (N'ofgem', N'price_cap_component_value', N'source_sheet', N'nvarchar', 256, 0),
    (N'ofgem', N'price_cap_component_value', N'source_cell', N'varchar', 20, 0),
    (N'openmeteo', N'Location', N'LocationKey', N'nvarchar', 200, 0),
    (N'openmeteo', N'Location', N'LocationName', N'nvarchar', 400, 0),
    (N'openmeteo', N'Location', N'TimeZone', N'nvarchar', 200, 0),
    (N'openmeteo', N'DailyWeather', N'WeatherDescription', N'nvarchar', 400, 0);

;WITH actual AS (
    SELECT s.name AS schema_name, t.name AS table_name, c.name AS column_name,
           TYPE_NAME(c.system_type_id) AS type_name,
           c.max_length, c.is_nullable, c.collation_name,
           c.is_computed, c.object_id, c.column_id
    FROM sys.tables AS t
    JOIN sys.schemas AS s ON s.schema_id = t.schema_id
    JOIN sys.columns AS c ON c.object_id = t.object_id
    WHERE s.name IN (N'core', N'electricdemand', N'electricsupply',
                     N'octopus', N'ofgem', N'openmeteo')
      AND TYPE_NAME(c.system_type_id) IN
          (N'char', N'varchar', N'nchar', N'nvarchar', N'text', N'ntext')
)
SELECT COALESCE(e.schema_name, a.schema_name) AS schema_name,
       COALESCE(e.table_name, a.table_name) AS table_name,
       COALESCE(e.column_name, a.column_name) AS column_name,
       e.type_name AS expected_type, a.type_name AS actual_type,
       e.max_length AS expected_max_bytes, a.max_length AS actual_max_bytes,
       CASE WHEN a.max_length = -1 THEN NULL
            WHEN a.type_name IN (N'nchar', N'nvarchar') THEN a.max_length / 2
            WHEN a.type_name IN (N'char', N'varchar') THEN a.max_length
            ELSE NULL END AS declared_length_units,
       e.is_nullable AS expected_nullable, a.is_nullable AS actual_nullable,
       a.collation_name, a.is_computed,
       CASE WHEN e.column_name IS NULL THEN N'UNLISTED'
            WHEN a.column_name IS NULL THEN N'MISSING'
            WHEN e.type_name <> a.type_name OR e.max_length <> a.max_length
                 OR e.is_nullable <> a.is_nullable THEN N'MISMATCH'
            ELSE N'MATCH' END AS definition_status,
       CASE WHEN a.column_name IS NULL THEN NULL
            WHEN a.collation_name = N'Latin1_General_CI_AS' THEN N'AGREED_COLLATION'
            ELSE N'REVIEW_COLLATION' END AS collation_status
FROM @expected AS e
FULL OUTER JOIN actual AS a
    ON e.schema_name = a.schema_name
   AND e.table_name = a.table_name
   AND e.column_name = a.column_name
ORDER BY schema_name, table_name, column_name;

-- Indexed text columns: review keys, uniqueness and included columns.
SELECT s.name AS schema_name, t.name AS table_name, c.name AS column_name,
       i.name AS index_name, i.is_unique, i.is_primary_key,
       ic.key_ordinal, ic.is_included_column, c.collation_name
FROM sys.tables AS t
JOIN sys.schemas AS s ON s.schema_id = t.schema_id
JOIN sys.indexes AS i ON i.object_id = t.object_id
JOIN sys.index_columns AS ic
    ON ic.object_id = i.object_id AND ic.index_id = i.index_id
JOIN sys.columns AS c
    ON c.object_id = ic.object_id AND c.column_id = ic.column_id
WHERE s.name IN (N'core', N'electricdemand', N'electricsupply',
                 N'octopus', N'ofgem', N'openmeteo')
  AND TYPE_NAME(c.system_type_id) IN
      (N'char', N'varchar', N'nchar', N'nvarchar', N'text', N'ntext')
ORDER BY s.name, t.name, i.name, ic.key_ordinal, c.name;
