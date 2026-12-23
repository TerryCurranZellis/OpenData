/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.octopus.common.load;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.towermarsh.opendata.plugin.octopus.common.transform.model.ElectricityRecord;
import com.towermarsh.opendata.plugin.octopus.common.transform.model.GasRecord;
import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Verifies the exact numeric contract shared by the two Octopus ledgers.
 *
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
class OctopusDecimalContractTest {

    /** Checks signed quantities, exact boundaries, and six-place normalisation. */
    @Test
    void normalisesExactBillingValues() {
        var electricity = electricity(electricityValues());
        var gas = gas(gasValues());
        assertEquals(new BigDecimal("999999999999.999999"), electricity.startReadingValue());
        assertEquals(new BigDecimal("0.000000"), electricity.endReadingValue());
        assertEquals(new BigDecimal("-123.450000"), electricity.energyUsedKwh());
        assertEquals(new BigDecimal("999999.999999"), electricity.unitRatePKwh());
        assertEquals(new BigDecimal("19.230000"), electricity.standingChargeRatePDay());
        assertEquals(new BigDecimal("-5.960000"), electricity.standingChargeTotalGbp());
        assertEquals(new BigDecimal("-9999999999999.999999"), electricity.totalCostGbp());
        assertEquals(new BigDecimal("-10.123456"), gas.consumptionM3());
        assertEquals(new BigDecimal("-123.450000"), gas.energyUsedKwh());
        assertEquals(new BigDecimal("-9999999999999.999999"), gas.totalCostGbp());
    }

    /** Checks excess fractional precision, overflow and null for every decimal field. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsInvalidDecimalFields() {
        var electricityPrecision = new int[]{18, 18, 18, 12, 12, 19, 19};
        var gasPrecision = new int[]{18, 18, 18, 18, 12, 12, 19, 19};
        for (var index = 0; index < electricityPrecision.length; index++) {
            var values = electricityValues();
            values.set(index, new BigDecimal("0.0000001"));
            assertThrows(IllegalArgumentException.class, () -> electricity(values));
            values.set(index, BigDecimal.TEN.pow(electricityPrecision[index] - 6));
            assertThrows(IllegalArgumentException.class, () -> electricity(values));
            values.set(index, null);
            assertThrows(NullPointerException.class, () -> electricity(values));
        }
        for (var index = 0; index < gasPrecision.length; index++) {
            var values = gasValues();
            values.set(index, new BigDecimal("0.0000001"));
            assertThrows(IllegalArgumentException.class, () -> gas(values));
            values.set(index, BigDecimal.TEN.pow(gasPrecision[index] - 6));
            assertThrows(IllegalArgumentException.class, () -> gas(values));
            values.set(index, null);
            assertThrows(NullPointerException.class, () -> gas(values));
        }
    }

    /** Checks the existing SQL non-negative constraint for readings and rates. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsNegativeReadingsAndRates() {
        for (var index : new int[]{0, 1, 3, 4}) {
            var values = electricityValues();
            values.set(index, new BigDecimal("-0.000001"));
            assertThrows(IllegalArgumentException.class, () -> electricity(values));
        }
        for (var index : new int[]{0, 1, 4, 5}) {
            var values = gasValues();
            values.set(index, new BigDecimal("-0.000001"));
            assertThrows(IllegalArgumentException.class, () -> gas(values));
        }
    }

    /**
     * Checks every decimal parameter in both ledger families, for insert and update.
     *
     * @throws SQLException if binding fails
     */
    @Test
    void bindsExactDecimalsForBothLedgers() throws SQLException {
        var electricity = electricity(electricityValues());
        var gas = gas(gasValues());
        var runId = UUID.randomUUID();
        for (var target : OctopusBillingTarget.values()) {
            var electricityAdapter = new ElectricityRecordUpsertAdapter(target);
            var gasAdapter = new GasRecordUpsertAdapter(target);
            var electricityInsert = mock(PreparedStatement.class);
            var electricityUpdate = mock(PreparedStatement.class);
            var gasInsert = mock(PreparedStatement.class);
            var gasUpdate = mock(PreparedStatement.class);
            electricityAdapter.bindInsert(electricityInsert, electricity, runId);
            electricityAdapter.bindUpdate(electricityUpdate, electricity, runId);
            gasAdapter.bindInsert(gasInsert, gas, runId);
            gasAdapter.bindUpdate(gasUpdate, gas, runId);
            verify(electricityInsert).setNString(4, electricity.tariffName());
            verify(electricityInsert).setString(7, electricity.mpan());
            verify(electricityInsert).setString(8, electricity.meterId());
            verify(electricityInsert).setNString(11, electricity.startReadingType());
            verify(electricityInsert).setNString(14, electricity.endReadingType());
            verify(electricityUpdate).setNString(4, electricity.startReadingType());
            verify(electricityUpdate).setNString(6, electricity.endReadingType());
            verify(gasInsert).setNString(4, gas.tariffName());
            verify(gasInsert).setString(7, gas.mprn());
            verify(gasInsert).setString(8, gas.meterId());
            verify(gasInsert).setNString(11, gas.startReadingType());
            verify(gasInsert).setNString(14, gas.endReadingType());
            verify(gasUpdate).setNString(4, gas.startReadingType());
            verify(gasUpdate).setNString(6, gas.endReadingType());
            verifyDecimals(electricityInsert, new int[]{10, 13, 15, 16, 17, 18, 19}, electricityValues());
            verifyDecimals(electricityUpdate, new int[]{3, 5, 7, 8, 9, 10, 11}, electricityValues());
            verifyDecimals(gasInsert, new int[]{10, 13, 15, 16, 17, 18, 19, 20}, gasValues());
            verifyDecimals(gasUpdate, new int[]{3, 5, 7, 8, 9, 10, 11, 12}, gasValues());
        }
    }

    /**
     * Verifies the exact scaled values and absence of binary floating-point bindings.
     *
     * @param statement captured statement
     * @param positions expected decimal parameter positions
     * @param values source values
     * @throws SQLException if verification fails
     */
    private static void verifyDecimals(PreparedStatement statement, int[] positions,
            List<BigDecimal> values) throws SQLException {
        for (var index = 0; index < positions.length; index++) {
            verify(statement).setBigDecimal(positions[index], values.get(index).setScale(6));
        }
        verify(statement, never()).setDouble(anyInt(), anyDouble());
    }

    /**
     * Creates exact electricity fixture values in record order.
     *
     * @return mutable fixture values
     */
    private static List<BigDecimal> electricityValues() {
        return new ArrayList<>(List.of(new BigDecimal("999999999999.999999"), BigDecimal.ZERO,
                new BigDecimal("-123.45000000"), new BigDecimal("999999.999999"),
                new BigDecimal("19.23"), new BigDecimal("-5.96"), new BigDecimal("-9999999999999.999999")));
    }

    /**
     * Creates gas fixture values with the additional signed gas consumption field.
     *
     * @return mutable fixture values
     */
    private static List<BigDecimal> gasValues() {
        var values = electricityValues();
        values.add(2, new BigDecimal("-10.123456"));
        return values;
    }

    /**
     * Builds a valid electricity record with supplied numeric fields.
     *
     * @param values numeric fields in record order
     * @return electricity record
     */
    private static ElectricityRecord electricity(List<BigDecimal> values) {
        return electricity(values, "Llŷn café 中文 tariff", "Meter");
    }

    /**
     * Builds a billing fixture with explicit text boundary values.
     *
     * @param values numeric fixture values
     * @param tariffName tariff text
     * @param meterId legacy meter identifier
     * @return electricity record
     */
    private static ElectricityRecord electricity(List<BigDecimal> values, String tariffName, String meterId) {
        var start = LocalDate.of(2025, 1, 1);
        var end = LocalDate.of(2025, 1, 31);
        return new ElectricityRecord(end, start, end, tariffName, start, end, "2000012845052", meterId,
                start, values.get(0), "Café reading", end, values.get(1), "中文 reading",
                values.get(2), values.get(3), values.get(4), values.get(5), values.get(6));
    }

    /**
     * Builds a valid gas record with supplied numeric fields.
     *
     * @param values numeric fields in record order
     * @return gas record
     */
    private static GasRecord gas(List<BigDecimal> values) {
        var start = LocalDate.of(2025, 1, 1);
        var end = LocalDate.of(2025, 1, 31);
        return new GasRecord(end, start, end, "Test tariff", start, end, "1234567890", "Meter",
                start, values.get(0), "Actual reading", end, values.get(1), "Actual reading",
                values.get(2), values.get(3), values.get(4), values.get(5), values.get(6), values.get(7));
    }

    /** Checks national tariff and legacy meter values without loss or canonical rewriting. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void validatesBillingTextStorage() {
        var tariff = "cafe\u0301 \uD83D\uDE80";
        var record = electricity(electricityValues(), tariff, "Café");
        assertEquals(tariff, record.tariffName());
        assertEquals("Café", record.meterId());
        assertEquals("\uD83D\uDE80".repeat(100),
                electricity(electricityValues(), "\uD83D\uDE80".repeat(100), "Meter").tariffName());
        assertThrows(IllegalArgumentException.class,
                () -> electricity(electricityValues(), "\uD83D\uDE80".repeat(100) + "x", "Meter"));
        assertThrows(IllegalArgumentException.class, () -> electricity(electricityValues(), tariff, "Llŷn"));
        assertThrows(IllegalArgumentException.class, () -> electricity(electricityValues(), tariff, "a".repeat(101)));
    }
}
