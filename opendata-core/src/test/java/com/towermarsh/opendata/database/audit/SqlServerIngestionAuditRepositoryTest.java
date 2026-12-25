/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.database.audit;

import com.towermarsh.opendata.core.database.DatabaseConnectionManager;
import com.towermarsh.opendata.database.DatabaseException;
import java.net.URI;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Types;
import java.time.Instant;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

/**
 * @author Terry Curran
 * @version 4.6.0
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SqlServerIngestionAuditRepositoryTest {

    /** Mock connection manager supplying the audit connection. */
    @Mock
    DatabaseConnectionManager manager;
    /** Mock JDBC connection used by repository operations. */
    @Mock(strictness = Mock.Strictness.LENIENT)
    Connection connection;
    /** Mock prepared statement for audit persistence. */
    @Mock
    PreparedStatement statement;
    /** Mock result set supplying generated audit identifiers. */
    @Mock
    ResultSet keys;
    /** Ingestion audit repository under test. */
    SqlServerIngestionAuditRepository repo;

    /**
     * Setup.
     *
     * @throws Exception if setup fails
     */
    @BeforeEach
    void setup() throws Exception {
        repo = new SqlServerIngestionAuditRepository(manager);
        when(manager.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString(), anyInt())).thenReturn(statement);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.getGeneratedKeys()).thenReturn(keys);
    }

    /**
     * Verifies that the implementation starts run and returns generated key.
     *
     * @throws Exception if starts run and returns generated key fails
     */
    @Test
    void startsRunAndReturnsGeneratedKey() throws Exception {
        when(statement.executeUpdate()).thenReturn(1);
        when(keys.next()).thenReturn(true);
        when(keys.getLong(1)).thenReturn(41L);
        assertEquals(41L, repo.startRun("ofgem", URI.create("https://ofgem.gov.uk"), "1.0"));
        verify(statement).setString(4, "ofgem");
        verify(statement).setNString(1, "https://ofgem.gov.uk");
    }

    /**
     * Verifies that the implementation rejects unknown dataset.
     *
     * @throws Exception if rejects unknown dataset fails
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsUnknownDataset() throws Exception {
        when(statement.executeUpdate()).thenReturn(0);
        assertThrows(DatabaseException.class, () -> repo.startRun("missing", null, "1.0"));
    }

    /**
     * Verifies that the implementation rejects missing generated key.
     *
     * @throws Exception if rejects missing generated key fails
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsMissingGeneratedKey() throws Exception {
        when(statement.executeUpdate()).thenReturn(1);
        when(keys.next()).thenReturn(false);
        assertThrows(DatabaseException.class, () -> repo.startRun("ofgem", null, "1.0"));
    }

    /**
     * Verifies that the implementation completes run.
     *
     * @throws Exception if completes run fails
     */
    @Test
    void completesRun() throws Exception {
        when(statement.executeUpdate()).thenReturn(1);
        var c = new IngestionRunCompletion(IngestionStatus.SUCCEEDED, 10, 9, 1, Instant.parse("2026-07-25T12:00:00Z"), "Café 中文");
        repo.completeRun(7, c);
        verify(statement).setLong(7, 7);
        verify(statement).setNString(6, "Café 中文");
    }

    /**
     * Verifies that the implementation complete rejects non started run.
     *
     * @throws Exception if complete rejects non started run fails
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void completeRejectsNonStartedRun() throws Exception {
        when(statement.executeUpdate()).thenReturn(0);
        var c = new IngestionRunCompletion(IngestionStatus.FAILED, 0, 0, 0, Instant.now(), "bad");
        assertThrows(DatabaseException.class, () -> repo.completeRun(7, c));
    }

    /**
     * Verifies that the implementation record error uses sql nulls.
     *
     * @throws Exception if record error uses sql nulls fails
     */
    @Test
    void recordErrorUsesSqlNulls() throws Exception {
        repo.recordError(1, null, null, "LOAD", "SQL", "bad", null);
        verify(statement).setNull(2, Types.BIGINT);
        verify(statement).setNull(3, Types.BIGINT);
        verify(statement).setNString(6, "bad");
        verify(statement).setNString(7, null);
    }
}
