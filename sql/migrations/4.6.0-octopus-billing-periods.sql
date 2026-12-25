/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 *
 * OpenData 4.6.0: ordinary Octopus billing periods.
 * Run in the intended OpenData database using an authorised DDL account.
 * No row data, keys, or other constraints are changed.
 */
SET XACT_ABORT ON;

IF OBJECT_ID(N'[octopus].[electric_data]', N'U') IS NULL
    OR OBJECT_ID(N'[octopus].[gas_data]', N'U') IS NULL
    THROW 50001, 'Expected ordinary Octopus billing tables are missing; check database context.', 1;

BEGIN TRANSACTION;
-- Tariff charging periods are independent of the overall statement period.
-- Remove the obsolete containment rule from existing ordinary billing tables.
ALTER TABLE [octopus].[electric_data]
    DROP CONSTRAINT IF EXISTS [CK_octopus_electric_data_tariff_within_bill];
ALTER TABLE [octopus].[gas_data]
    DROP CONSTRAINT IF EXISTS [CK_octopus_gas_data_tariff_within_bill];
COMMIT TRANSACTION;
GO
