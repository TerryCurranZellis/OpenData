/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/*
 * ADR-0075 P10-U05 — Unicode storage and collation probe.
 * Execute in OpenData. Synthetic values only, table variable scoped to
 * this batch; no permanent table, data, collation or schema changes.
 * Compare binary bytes rather than relying on collation-based equality.
 * Supplementary text is constructed from UTF-16LE bytes, not NCHAR(>65535),
 * because the agreed legacy collation is not supplementary-character aware.
 */
SET NOCOUNT ON;

DECLARE @sample nvarchar(200) =
    N'Ll' + NCHAR(0x0177) + N'n caf' + NCHAR(0x00E9)
    + N' cafe' + NCHAR(0x0301)
    + N' ' + NCHAR(0x4E2D) + NCHAR(0x6587)
    + N' ' + NCHAR(0x00A3) + NCHAR(0x20AC);
DECLARE @supplementary nvarchar(2) = CONVERT(nvarchar(2), 0x3DD880DE);
DECLARE @long nvarchar(max) = REPLICATE(CONVERT(nvarchar(max), @sample), 300);

DECLARE @probe TABLE (
    id int PRIMARY KEY,
    bounded_value nvarchar(200) COLLATE DATABASE_DEFAULT NULL,
    large_value nvarchar(max) COLLATE DATABASE_DEFAULT NULL,
    code varchar(100) COLLATE DATABASE_DEFAULT NOT NULL,
    hash_value char(64) COLLATE DATABASE_DEFAULT NOT NULL
);

INSERT @probe (id, bounded_value, large_value, code, hash_value)
VALUES
    (1, @sample, @long, 'OFGEM_PRICE_CAP', REPLICATE('a', 64)),
    (2, @supplementary, @supplementary, 'MPAN_001', REPLICATE('b', 64)),
    (3, N'', NULL, 'EMPTY', REPLICATE('c', 64)),
    (4, NULL, N'', 'NULL', REPLICATE('d', 64)),
    (5, N'a' + NCHAR(0xFEFF) + N'b ', N'cafe' + NCHAR(0x0301), 'EXACT', REPLICATE('e', 64));

SELECT DB_NAME() AS database_name,
       CONVERT(nvarchar(128), DATABASEPROPERTYEX(DB_NAME(), 'Collation')) AS database_collation,
       CONVERT(nvarchar(128), SERVERPROPERTY('Collation')) AS server_collation,
       CONVERT(nvarchar(128), SERVERPROPERTY('ProductVersion')) AS product_version;

;WITH expected AS (
    SELECT 1 AS id, CONVERT(nvarchar(200), @sample) AS bounded_value, @long AS large_value
    UNION ALL SELECT 2, @supplementary, CONVERT(nvarchar(max), @supplementary)
    UNION ALL SELECT 3, N'', CONVERT(nvarchar(max), NULL)
    UNION ALL SELECT 4, CONVERT(nvarchar(200), NULL), CONVERT(nvarchar(max), N'')
    UNION ALL SELECT 5, N'a' + NCHAR(0xFEFF) + N'b ', CONVERT(nvarchar(max), N'cafe' + NCHAR(0x0301))
)
SELECT p.id, p.bounded_value, p.code, DATALENGTH(p.bounded_value) AS bounded_bytes,
       DATALENGTH(p.large_value) AS large_bytes,
       DATALENGTH(p.hash_value) AS hash_bytes,
       LEN(p.bounded_value) AS sql_len,
       CASE WHEN (p.bounded_value IS NULL AND e.bounded_value IS NULL)
                 OR (DATALENGTH(p.bounded_value) = DATALENGTH(e.bounded_value)
                     AND CONVERT(varbinary(max), p.bounded_value) = CONVERT(varbinary(max), e.bounded_value))
            THEN N'MATCH' ELSE N'MISMATCH' END AS bounded_round_trip,
       CASE WHEN (p.large_value IS NULL AND e.large_value IS NULL)
                 OR (DATALENGTH(p.large_value) = DATALENGTH(e.large_value)
                     AND CONVERT(varbinary(max), p.large_value) = CONVERT(varbinary(max), e.large_value))
            THEN N'MATCH' ELSE N'MISMATCH' END AS large_round_trip
FROM @probe AS p
JOIN expected AS e ON e.id = p.id
ORDER BY p.id;

-- Comparison observations, not instructions to normalise application keys.
SELECT CASE WHEN N'A' = N'a' THEN 1 ELSE 0 END AS case_equal,
       CASE WHEN N'cafe' = N'caf' + NCHAR(0x00E9) THEN 1 ELSE 0 END AS accent_equal,
       CASE WHEN N'caf' + NCHAR(0x00E9) = N'cafe' + NCHAR(0x0301)
            THEN 1 ELSE 0 END AS canonical_forms_equal,
       LEN(@supplementary) AS supplementary_sql_len,
       DATALENGTH(@supplementary) AS supplementary_bytes,
       CONVERT(varbinary(4), @supplementary) AS supplementary_utf16le,
       CONVERT(varbinary(4), SUBSTRING(@supplementary, 1, 1)) AS first_sql_substring_bytes;

-- Observe loss when Unicode data is assigned to a legacy VARCHAR.
-- These conversions are deliberately confined to synthetic expressions.
DECLARE @legacy varchar(100) = CONVERT(varchar(100), @sample);
SELECT @sample AS original_unicode, @legacy AS converted_varchar,
       CASE WHEN CONVERT(varbinary(max), @sample) =
                 CONVERT(varbinary(max), CONVERT(nvarchar(200), @legacy))
            THEN 1 ELSE 0 END AS varchar_preserved_unicode;
