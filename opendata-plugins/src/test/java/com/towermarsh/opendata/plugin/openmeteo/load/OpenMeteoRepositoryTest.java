/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.openmeteo.load;

import com.towermarsh.opendata.database.PersistenceResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.towermarsh.opendata.database.DatabaseAccessException;
import com.towermarsh.opendata.database.DatabaseResourceManager;
import com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration;
import com.towermarsh.opendata.plugin.openmeteo.transform.DailyWeatherRecord;
import java.math.BigDecimal;
import java.net.URI;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Tests Open-Meteo integration with the shared JDBC transaction and batch helpers.
 *
 * @author Terry Curran
 * @version 4.6.0
 * @since 2.0.0
 */
class OpenMeteoRepositoryTest {

    /**
     * Verifies that the implementation empty input avoids database connection.
     */
    @Test
    void emptyInputAvoidsDatabaseConnection() {
        DatabaseResourceManager database = mock(DatabaseResourceManager.class);
        OpenMeteoRepository repository = new OpenMeteoRepository(database);

        PersistenceResult result = repository.save(
                configuration(2),
                List.of(),
                UUID.randomUUID());

        assertEquals(new PersistenceResult(0, 0, 0), result);
        verifyNoInteractions(database);
    }

    /**
     * Verifies that the implementation persists using shared transaction batch and qualified identifiers.
     *
     * @throws Exception if persists using shared transaction batch and qualified identifiers fails
     */
    @Test
    void persistsUsingSharedTransactionBatchAndQualifiedIdentifiers()
            throws Exception {
        Fixture fixture = new Fixture(2);
        when(fixture.stageStatement.executeBatch()).thenReturn(new int[]{1});
        when(fixture.updateDailyStatement.executeUpdate()).thenReturn(0);
        when(fixture.insertDailyStatement.executeUpdate()).thenReturn(1);

        PersistenceResult result = fixture.repository.save(
                fixture.configuration,
                List.of(record(1)),
                UUID.randomUUID());

        assertEquals(1L, result.inserted());
        assertEquals(0L, result.updated());
        assertEquals(0L, result.skipped());
        verify(fixture.connection).setAutoCommit(false);
        verify(fixture.connection, times(2)).commit();
        verify(fixture.connection).setAutoCommit(true);
        verify(fixture.connection, never()).rollback();
        verify(fixture.updateLocationStatement).setNString(1, fixture.configuration.locationName());
        verify(fixture.updateLocationStatement).setNString(4, fixture.configuration.timezone().getId());
        verify(fixture.updateLocationStatement).setNString(5, fixture.configuration.locationKey());
        verify(fixture.selectLocationStatement).setNString(1, fixture.configuration.locationKey());
        verify(fixture.stageStatement).setNString(9, record(1).weatherDescription());
        verify(fixture.updateLocationStatement).setBigDecimal(2, new BigDecimal("51.674304"));
        verify(fixture.updateLocationStatement).setBigDecimal(3, new BigDecimal("-0.785602"));
        verify(fixture.stageStatement).setBigDecimal(2, new BigDecimal("10.00"));
        verify(fixture.stageStatement).setBigDecimal(3, new BigDecimal("20.00"));
        verify(fixture.stageStatement).setBigDecimal(4, new BigDecimal("15.00"));
        verify(fixture.stageStatement).setInt(7, 960);
        verify(fixture.stageStatement).setInt(8, 1);
        verify(fixture.stageStatement, never()).setDouble(
                org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyDouble());
        verify(fixture.stageStatement).addBatch();
        verify(fixture.stageStatement).executeBatch();
        verify(fixture.sqlStatement).execute("SET XACT_ABORT OFF");
    }

    /**
     * Verifies that the implementation honours configured stage batch size.
     *
     * @throws Exception if honours configured stage batch size fails
     */
    @Test
    void honoursConfiguredStageBatchSize() throws Exception {
        Fixture fixture = new Fixture(2);
        when(fixture.stageStatement.executeBatch()).thenReturn(
                new int[]{1, 1},
                new int[]{1});
        when(fixture.updateDailyStatement.executeUpdate()).thenReturn(0);
        when(fixture.insertDailyStatement.executeUpdate()).thenReturn(3);

        PersistenceResult result = fixture.repository.save(
                fixture.configuration,
                List.of(record(1), record(2), record(3)),
                UUID.randomUUID());

        assertEquals(3L, result.inserted());
        verify(fixture.stageStatement, times(2)).executeBatch();
    }

    /**
     * Verifies that the implementation database failure rolls back and resets pooled session.
     *
     * @throws Exception if database failure rolls back and resets pooled session fails
     */
    @Test
    void databaseFailureRollsBackAndResetsPooledSession() throws Exception {
        Fixture fixture = new Fixture(2);
        when(fixture.updateLocationStatement.executeUpdate())
                .thenThrow(new SQLException("broken location update"));

        assertThrows(
                DatabaseAccessException.class,
                () -> fixture.repository.save(
                        fixture.configuration,
                        List.of(record(1)),
                        UUID.randomUUID()));

        verify(fixture.connection).rollback();
        verify(fixture.sqlStatement).execute("SET XACT_ABORT OFF");
        verify(fixture.connection).setAutoCommit(true);
    }

    /**
     * Configuration.
     *
     * @param batchSize batch size
     * @return result of configuration
     */
    private static OpenMeteoConfiguration configuration( int batchSize) {
        return new OpenMeteoConfiguration(
                URI.create("https://archive-api.open-meteo.com/v1/archive"),
                "home",
                "Home",
                new BigDecimal("51.674304"),
                new BigDecimal("-0.785602"),
                ZoneId.of("Europe/London"),
                Duration.ofSeconds(30),
                Duration.ofSeconds(60),
                Optional.empty(),
                Optional.empty(),
                365,
                false,
                "openmeteo",
                "Location",
                "DailyWeather",
                batchSize,
                Duration.ofSeconds(30));
    }

    /**
     * Record.
     *
     * @param day day
     * @return result of record
     */
    private static DailyWeatherRecord record( int day) {
        return new DailyWeatherRecord(
                LocalDate.of(2026, 7, day),
                "Home",
                new BigDecimal("51.674304"),
                new BigDecimal("-0.785602"),
                new BigDecimal("10.0"),
                new BigDecimal("20.0"),
                new BigDecimal("15.0"),
                LocalTime.of(5, 0),
                LocalTime.of(21, 0),
                960,
                1,
                "Clear");
    }

    /** JDBC test fixture providing controlled weather persistence operations and assertions. */
    private static final class Fixture {

        /** Mock database resource manager supplying the transaction connection. */
        private final DatabaseResourceManager database
                = mock(DatabaseResourceManager.class);
        /** Mock JDBC connection used by the repository. */
        private final Connection connection = mock(Connection.class);
        /** Mock statement for staging table lifecycle SQL. */
        private final Statement sqlStatement = mock(Statement.class);
        /** Mock prepared statement acquiring the application lock. */
        private final PreparedStatement lockStatement
                = mock(PreparedStatement.class);
        /** Mock prepared statement updating location metadata. */
        private final PreparedStatement updateLocationStatement
                = mock(PreparedStatement.class);
        /** Mock prepared statement selecting the persisted location identifier. */
        private final PreparedStatement selectLocationStatement
                = mock(PreparedStatement.class);
        /** Mock prepared statement staging daily weather observations. */
        private final PreparedStatement stageStatement
                = mock(PreparedStatement.class);
        /** Mock prepared statement updating existing daily observations. */
        private final PreparedStatement updateDailyStatement
                = mock(PreparedStatement.class);
        /** Mock prepared statement inserting new daily observations. */
        private final PreparedStatement insertDailyStatement
                = mock(PreparedStatement.class);
        /** Mock result set returning the application lock result. */
        private final ResultSet lockResult = mock(ResultSet.class);
        /** Mock result set returning the persisted location identifier. */
        private final ResultSet locationResult = mock(ResultSet.class);
        /** Weather plugin configuration used by the fixture. */
        private final OpenMeteoConfiguration configuration;
        /** Weather persistence repository under test. */
        private final OpenMeteoRepository repository;

        /**
         * Creates a fixture instance.
         *
         * @param batchSize batch size
         * @throws Exception if construction fails
         */
        private Fixture( int batchSize) throws Exception {
            configuration = configuration(batchSize);
            repository = new OpenMeteoRepository(database);

            when(database.getConnection()).thenReturn(connection);
            when(connection.getAutoCommit()).thenReturn(true, false);
            when(connection.createStatement()).thenReturn(sqlStatement);
            when(sqlStatement.execute(anyString())).thenReturn(true);
            when(connection.prepareStatement(anyString())).thenAnswer(invocation -> {
                String sql = invocation.getArgument(0, String.class);
                String trimmed = sql.trim();
                if (trimmed.contains("sp_getapplock")) {
                    return lockStatement;
                }
                if (trimmed.startsWith("UPDATE [openmeteo].[Location]")) {
                    return updateLocationStatement;
                }
                if (trimmed.startsWith("SELECT [LocationId]")) {
                    return selectLocationStatement;
                }
                if (trimmed.startsWith("INSERT INTO #OpenMeteoDaily")) {
                    return stageStatement;
                }
                if (trimmed.startsWith("UPDATE target")) {
                    return updateDailyStatement;
                }
                if (trimmed.startsWith("INSERT INTO [openmeteo].[DailyWeather]")) {
                    return insertDailyStatement;
                }
                throw new AssertionError("Unexpected prepared SQL: " + sql);
            });

            when(lockStatement.executeQuery()).thenReturn(lockResult);
            when(lockResult.next()).thenReturn(true);
            when(lockResult.getInt(1)).thenReturn(0);
            when(updateLocationStatement.executeUpdate()).thenReturn(1);
            when(selectLocationStatement.executeQuery()).thenReturn(locationResult);
            when(locationResult.next()).thenReturn(true);
            when(locationResult.getLong(1)).thenReturn(10L);
        }
    }
}
