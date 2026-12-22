/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.electric;

import com.towermarsh.opendata.config.model.PluginDefinition;
import com.towermarsh.opendata.database.DatabaseResourceManager;
import com.towermarsh.opendata.plugin.PluginDescriptor;
import com.towermarsh.opendata.plugin.PluginExecutionContext;
import com.towermarsh.opendata.plugin.PluginMetrics;
import com.towermarsh.opendata.plugin.electricdemand.load.ElectricDemandLoad;
import com.towermarsh.opendata.plugin.electricdemand.transform.DemandRecord;
import com.towermarsh.opendata.plugin.electricsupply.load.ElectricSupplyLoad;
import com.towermarsh.opendata.plugin.electricsupply.transform.GenerationMixRecord;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Checks exact electricity record values and JDBC insert/update parameter order.
 *
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
class ElectricDecimalPersistenceTest {

    /**
     * Verifies both models validate, normalise and defensively copy measures.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void validatesImmutableRecords() {
        var values = measures(DemandRecord.MEASURES);
        var date = LocalDate.of(2025, 1, 1);
        var record = new DemandRecord(date, 50, values);
        values.set(0, BigDecimal.ZERO);
        assertEquals(new BigDecimal("999999999999999.999"), record.values().get(0));
        assertNull(record.values().get(1));
        assertEquals(new BigDecimal("-12.340"), record.values().get(2));
        assertThrows(UnsupportedOperationException.class, () -> record.values().set(0, BigDecimal.ZERO));
        assertNotSame(record.values(), record.values());
        assertThrows(IllegalArgumentException.class, () -> new DemandRecord(date, 51, values));
        assertThrows(IllegalArgumentException.class, () -> new DemandRecord(date, 1, List.of()));
        var supply = measures(GenerationMixRecord.MEASURES);
        var instant = Instant.parse("2025-01-01T00:00:00Z");
        var generation = new GenerationMixRecord(instant, supply);
        supply.set(0, BigDecimal.ZERO);
        assertEquals(new BigDecimal("999999999999999.999"), generation.values().get(0));
        assertNull(generation.values().get(1));
        assertEquals(new BigDecimal("-12.340"), generation.values().get(2));
        assertEquals(new BigDecimal("0.000"), generation.values().get(3));
        assertThrows(UnsupportedOperationException.class, () -> generation.values().set(0, BigDecimal.ZERO));
        assertNotSame(generation.values(), generation.values());
        supply.set(12, new BigDecimal("1.0001"));
        assertThrows(IllegalArgumentException.class, () -> new GenerationMixRecord(instant, supply));
    }

    /**
     * Verifies exact demand update and insert parameters, including the composite key.
     *
     * @throws SQLException if JDBC work fails
     */
    @Test
    void bindsDemandMeasuresAndKeys() throws SQLException {
        var database = mock(DatabaseResourceManager.class);
        var connection = mock(Connection.class);
        var update = mock(PreparedStatement.class);
        var insert = mock(PreparedStatement.class);
        configure(database, connection, update, insert, "electricdemand.Demand");
        var date = LocalDate.of(2025, 1, 1);
        var records = List.of(new DemandRecord(date, 1, measures(6)), new DemandRecord(date, 2, measures(6)));
        assertEquals(new PluginMetrics(2, 1, 1, 0), new ElectricDemandLoad().load(records, context(database, false)));
        verifyMeasures(update, 1, records.get(0).values(), 2);
        verifyMeasures(insert, 3, records.get(1).values(), 1);
        verify(update, times(2)).setDate(7, Date.valueOf(date));
        verify(update).setInt(8, 1);
        verify(update).setInt(8, 2);
        verify(insert).setDate(1, Date.valueOf(date));
        verify(insert).setInt(2, 2);
        verify(connection).commit();
    }

    /**
     * Verifies exact supply update and insert parameters, including the UTC key.
     *
     * @throws SQLException if JDBC work fails
     */
    @Test
    void bindsSupplyMeasuresAndKeys() throws SQLException {
        var database = mock(DatabaseResourceManager.class);
        var connection = mock(Connection.class);
        var update = mock(PreparedStatement.class);
        var insert = mock(PreparedStatement.class);
        configure(database, connection, update, insert, "electricsupply.GenerationMix");
        var first = Instant.parse("2025-01-01T00:00:00Z");
        var second = first.plusSeconds(1800);
        var records = List.of(new GenerationMixRecord(first, measures(13)),
                new GenerationMixRecord(second, measures(13)));
        assertEquals(new PluginMetrics(2, 1, 1, 0), new ElectricSupplyLoad().load(records, context(database, false)));
        verifyMeasures(update, 1, records.get(0).values(), 2);
        verifyMeasures(insert, 2, records.get(1).values(), 1);
        verify(update).setTimestamp(14, Timestamp.from(first));
        verify(update).setTimestamp(14, Timestamp.from(second));
        verify(insert).setTimestamp(1, Timestamp.from(second));
        verify(connection).commit();
    }

    /**
     * Verifies dry runs do not borrow a connection for either loader.
     *
     * @throws SQLException if JDBC work unexpectedly fails
     */
    @Test
    void preservesDryRunIsolation() throws SQLException {
        var database = mock(DatabaseResourceManager.class);
        var context = context(database, true);
        var demand = new DemandRecord(LocalDate.of(2025, 1, 1), 1, measures(6));
        var supply = new GenerationMixRecord(Instant.parse("2025-01-01T00:00:00Z"), measures(13));
        assertEquals(new PluginMetrics(1, 0, 0, 1), new ElectricDemandLoad().load(List.of(demand), context));
        assertEquals(new PluginMetrics(1, 0, 0, 1), new ElectricSupplyLoad().load(List.of(supply), context));
        verifyNoInteractions(database);
    }

    /**
     * Creates distinct measures covering null, zero, sign, scale and precision boundaries.
     *
     * @param count number of measures
     * @return mutable fixture list
     */
    private static List<BigDecimal> measures(int count) {
        var values = new ArrayList<BigDecimal>();
        for (var index = 0; index < count; index++) {
            values.add(BigDecimal.valueOf(index + 1));
        }
        values.set(0, new BigDecimal("999999999999999.999"));
        values.set(1, null);
        values.set(2, new BigDecimal("-12.3400"));
        values.set(3, BigDecimal.ZERO);
        return values;
    }

    /**
     * Configures a transaction that updates the first record and inserts the second.
     *
     * @param database mock connection provider
     * @param connection mock connection
     * @param update mock update statement
     * @param insert mock insert statement
     * @param table destination table name
     * @throws SQLException if stubbing fails
     */
    private static void configure(DatabaseResourceManager database, Connection connection,
            PreparedStatement update, PreparedStatement insert, String table) throws SQLException {
        when(database.getConnection()).thenReturn(connection);
        when(connection.getAutoCommit()).thenReturn(true);
        when(connection.prepareStatement(startsWith("UPDATE " + table + " "))).thenReturn(update);
        when(connection.prepareStatement(startsWith("INSERT INTO " + table + "("))).thenReturn(insert);
        when(update.executeUpdate()).thenReturn(1, 0);
        when(insert.executeUpdate()).thenReturn(1);
    }

    /**
     * Checks every measure parameter and confirms no binary floating-point setter is used.
     *
     * @param statement mock prepared statement
     * @param first first measure parameter
     * @param values expected exact decimals
     * @param count expected setter invocation count per position
     * @throws SQLException if verification fails
     */
    private static void verifyMeasures(PreparedStatement statement, int first,
            List<BigDecimal> values, int count) throws SQLException {
        for (var index = 0; index < values.size(); index++) {
            var value = values.get(index);
            if (value == null) {
                verify(statement, times(count)).setNull(first + index, Types.DECIMAL);
            }
            else {
                verify(statement, times(count)).setBigDecimal(first + index, value);
            }
        }
        verify(statement, never()).setDouble(anyInt(), anyDouble());
    }

    /**
     * Creates a real run context with a mock database resource.
     *
     * @param database database resource
     * @param dryRun dry-run flag
     * @return execution context
     */
    private static PluginExecutionContext context(DatabaseResourceManager database, boolean dryRun) {
        var descriptor = new PluginDescriptor("test", "Test", "", "example.Test", true, 1);
        var definition = new PluginDefinition("test", "Test", "", "example.Test", true, 1,
                "test", List.of(), Map.of(), Map.of());
        return new PluginExecutionContext(UUID.randomUUID(), descriptor, definition, database, Clock.systemUTC(), dryRun);
    }
}
