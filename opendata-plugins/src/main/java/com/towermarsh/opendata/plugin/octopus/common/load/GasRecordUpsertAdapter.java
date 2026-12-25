/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.octopus.common.load;

import com.towermarsh.opendata.database.AbstractJdbcUpsertAdapter;
import com.towermarsh.opendata.plugin.octopus.common.transform.model.GasRecord;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.util.UUID;

/**
 * SQL Server bindings for Octopus gas billing records.
 *
 * @author Terry Curran
 * @version 4.6.0
 * @since 2.0.0
 */
public final class GasRecordUpsertAdapter extends AbstractJdbcUpsertAdapter<GasRecord, UUID> {

    /** Checks for an existing gas billing record by bill date, tariff period, tariff, MPRN, meter and reading dates. */
    private static final String EXISTS_SQL
            = """
            SELECT 1
              FROM ${table}
             WHERE bill_date = ?
               AND tariff_period_start = ?
               AND tariff_period_end = ?
               AND tariff_name = ?
               AND mprn = ?
               AND meter_id = ?
               AND start_reading_date = ?
               AND end_reading_date = ?
            """;

    /** Inserts a new gas billing record with its source run identifier. */
    private static final String INSERT_SQL = """
            INSERT INTO ${table}
                (bill_date, bill_period_start, bill_period_end, tariff_name,
                 tariff_period_start, tariff_period_end, mprn, meter_id,
                 start_reading_date, start_reading_value, start_reading_type,
                 end_reading_date, end_reading_value, end_reading_type,
                 consumption_m3, energy_used_kwh, unit_rate_p_kwh,
                 standing_charge_rate_p_day, standing_charge_total_gbp,
                 total_cost_gbp, last_run_id)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    /** Updates the measures and audit metadata of a matching gas billing record. */
    private static final String UPDATE_SQL
            = """
            UPDATE ${table}
               SET bill_period_start = ?,
                   bill_period_end = ?,
                   start_reading_value = ?,
                   start_reading_type = ?,
                   end_reading_value = ?,
                   end_reading_type = ?,
                   consumption_m3 = ?,
                   energy_used_kwh = ?,
                   unit_rate_p_kwh = ?,
                   standing_charge_rate_p_day = ?,
                   standing_charge_total_gbp = ?,
                   total_cost_gbp = ?,
                   last_run_id = ?,
                   updated_at = SYSUTCDATETIME()
             WHERE bill_date = ?
               AND tariff_period_start = ?
               AND tariff_period_end = ?
               AND tariff_name = ?
               AND mprn = ?
               AND meter_id = ?
               AND start_reading_date = ?
               AND end_reading_date = ?
            """;

    /**
     * Creates a binding adapter for one of the two supported ledger targets.
     *
     * @param target statement or adjustment table family
     */
    public GasRecordUpsertAdapter(OctopusBillingTarget target) {
        super(EXISTS_SQL.replace("${table}", target.gasTable()),
                INSERT_SQL.replace("${table}", target.gasTable()),
                UPDATE_SQL.replace("${table}", target.gasTable()));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected int bindKey(
            PreparedStatement statement,
            GasRecord record,
            int index) throws SQLException {
        var parameter = index;
        statement.setDate(parameter++, Date.valueOf(record.billDate()));
        statement.setDate(parameter++, Date.valueOf(record.tariffPeriodStart()));
        statement.setDate(parameter++, Date.valueOf(record.tariffPeriodEnd()));
        statement.setNString(parameter++, record.tariffName());
        statement.setString(parameter++, record.mprn());
        statement.setString(parameter++, record.meterId());
        statement.setDate(parameter++, Date.valueOf(record.startReadingDate()));
        statement.setDate(parameter++, Date.valueOf(record.endReadingDate()));
        return parameter;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void bindInsert(
            PreparedStatement statement,
            GasRecord record,
            UUID runId) throws SQLException {
        var parameter = 1;
        statement.setDate(parameter++, Date.valueOf(record.billDate()));
        statement.setDate(parameter++, Date.valueOf(record.billPeriodStart()));
        statement.setDate(parameter++, Date.valueOf(record.billPeriodEnd()));
        statement.setNString(parameter++, record.tariffName());
        statement.setDate(parameter++, Date.valueOf(record.tariffPeriodStart()));
        statement.setDate(parameter++, Date.valueOf(record.tariffPeriodEnd()));
        statement.setString(parameter++, record.mprn());
        statement.setString(parameter++, record.meterId());
        statement.setDate(parameter++, Date.valueOf(record.startReadingDate()));
        statement.setBigDecimal(parameter++, record.startReadingValue());
        statement.setNString(parameter++, record.startReadingType());
        statement.setDate(parameter++, Date.valueOf(record.endReadingDate()));
        statement.setBigDecimal(parameter++, record.endReadingValue());
        statement.setNString(parameter++, record.endReadingType());
        statement.setBigDecimal(parameter++, record.consumptionM3());
        statement.setBigDecimal(parameter++, record.energyUsedKwh());
        statement.setBigDecimal(parameter++, record.unitRatePKwh());
        statement.setBigDecimal(parameter++, record.standingChargeRatePDay());
        statement.setBigDecimal(parameter++, record.standingChargeTotalGbp());
        statement.setBigDecimal(parameter++, record.totalCostGbp());
        statement.setObject(parameter, runId, Types.VARCHAR);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void bindUpdate(
            PreparedStatement statement,
            GasRecord record,
            UUID runId) throws SQLException {
        var parameter = 1;
        statement.setDate(parameter++, Date.valueOf(record.billPeriodStart()));
        statement.setDate(parameter++, Date.valueOf(record.billPeriodEnd()));
        statement.setBigDecimal(parameter++, record.startReadingValue());
        statement.setNString(parameter++, record.startReadingType());
        statement.setBigDecimal(parameter++, record.endReadingValue());
        statement.setNString(parameter++, record.endReadingType());
        statement.setBigDecimal(parameter++, record.consumptionM3());
        statement.setBigDecimal(parameter++, record.energyUsedKwh());
        statement.setBigDecimal(parameter++, record.unitRatePKwh());
        statement.setBigDecimal(parameter++, record.standingChargeRatePDay());
        statement.setBigDecimal(parameter++, record.standingChargeTotalGbp());
        statement.setBigDecimal(parameter++, record.totalCostGbp());
        statement.setObject(parameter++, runId, Types.VARCHAR);
        bindKey(statement, record, parameter);
    }
}
