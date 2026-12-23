/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.plugin;

import com.towermarsh.opendata.plugin.PluginDescriptor;
import com.towermarsh.opendata.parser.PdfBoxTextExtractor;
import com.towermarsh.opendata.plugin.PluginMetrics;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.towermarsh.opendata.config.model.PluginDefinition;
import com.towermarsh.opendata.database.DatabaseResourceManager;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/**
 * Verifies parallel plugin execution, failure isolation and cancellation.
 *
 * @author Terry Curran
 * @since 2.1.0
 * @version 4.6.0
 */
class PluginExecutionCoordinatorTest {

    /**
     * Verifies that the implementation runs two plugins concurrently and
     * preserves result order.
     *
     * @throws Exception if runs two plugins concurrently and preserves result
     * order fails
     */
    @Test
    void runsTwoPluginsConcurrentlyAndPreservesResultOrder() throws Exception {
        var active = new AtomicInteger();
        var maximum = new AtomicInteger();
        PluginFactory factory = ignored -> context -> {
            assertInstanceOf(PdfBoxTextExtractor.class, context.pdfTextExtractor());
            int now = active.incrementAndGet();
            maximum.accumulateAndGet(now, Math::max);
            try {
                Thread.sleep(150);
                return new PluginMetrics(1, 1, 0, 0);
            } finally {
                active.decrementAndGet();
            }
        };
        DatabaseResourceManager database = new DatabaseResourceManager() {
            /** {@inheritDoc} */
            @Override

            public Connection getConnection() throws SQLException {
                throw new SQLException("not used");
            }

            /** {@inheritDoc} */
            @Override
            public void close() {
            }
        };
        var coordinator = new PluginExecutionCoordinator(
                factory,
                new NoOpPluginRunAudit(),
                database,
                Clock.systemUTC(),
                Duration.ofSeconds(2));

        var summary = coordinator.execute(
                List.of(plugin("first"), plugin("second")), 2, true);

        assertEquals(2, maximum.get());
        assertEquals(List.of("first", "second"),
                summary.results().stream().map(PluginRunResult::pluginId).toList());
        assertTrue(summary.allSuccessful());
    }

    /**
     * Verifies that the implementation isolates failure and allows other plugin
     * to complete.
     *
     * @throws Exception if isolates failure and allows other plugin to complete
     * fails
     */
    @Test
    void isolatesFailureAndAllowsOtherPluginToComplete() throws Exception {
        PluginFactory factory = resolved -> context -> {
            if ("broken".equals(resolved.descriptor().id())) {
                throw new IllegalStateException("expected failure");
            }
            return new PluginMetrics(1, 1, 0, 0);
        };
        DatabaseResourceManager database = new DatabaseResourceManager() {
            /** {@inheritDoc} */
            @Override
            public Connection getConnection() throws SQLException {
                throw new SQLException("not used");
            }

            /** {@inheritDoc} */
            @Override
            public void close() {
            }
        };
        var coordinator = new PluginExecutionCoordinator(
                factory,
                new NoOpPluginRunAudit(),
                database,
                Clock.systemUTC(),
                Duration.ofSeconds(2));

        var summary = coordinator.execute(
                List.of(plugin("broken"), plugin("working")), 2, true);

        assertEquals(PluginRunStatus.FAILED, summary.results().get(0).status());
        assertEquals(PluginRunStatus.DRY_RUN, summary.results().get(1).status());
        assertEquals(1L, summary.succeeded());
        assertEquals(1L, summary.failed());
    }

    /**
     * Interrupting the caller must also interrupt the active plugin worker,
     * rather than leaving it running after the coordinator exits.
     */
    @Test
    void interruptsActivePluginAndPropagatesCallerCancellation() throws Exception {
        var entered = new CountDownLatch(1);
        var cancelled = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var failure = new AtomicReference<Throwable>();
        var interruptedFlag = new AtomicBoolean();
        PluginFactory factory = ignored -> context -> {
            entered.countDown();
            try {
                release.await(5, TimeUnit.SECONDS);
                return PluginMetrics.ZERO;
            } catch (InterruptedException exception) {
                cancelled.countDown();
                throw exception;
            }
        };
        DatabaseResourceManager database
                = org.mockito.Mockito.mock(DatabaseResourceManager.class);
        var coordinator = new PluginExecutionCoordinator(
                factory, new NoOpPluginRunAudit(), database,
                Clock.systemUTC(), Duration.ofSeconds(2));
        var caller = new Thread(() -> {
            try {
                coordinator.execute(List.of(plugin("slow")), 1, true);
            } catch (InterruptedException exception) {
                failure.set(exception);
                interruptedFlag.set(Thread.currentThread().isInterrupted());
            }
        }, "plugin-execution-test-caller");
        caller.setDaemon(true);
        try {
            caller.start();
            assertTrue(entered.await(3, TimeUnit.SECONDS), "Plugin did not start");
            caller.interrupt();
            caller.join(3_000);
            assertFalse(caller.isAlive(), "Coordinator did not exit after interruption");
            assertInstanceOf(InterruptedException.class, failure.get());
            assertTrue(interruptedFlag.get(), "Caller interruption flag was not preserved");
            assertTrue(cancelled.await(3, TimeUnit.SECONDS), "Active plugin was not interrupted");
        } finally {
            release.countDown();
            caller.interrupt();
            caller.join(3_000);
        }
    }

    /**
     * Rejects a shutdown timeout that cannot be used for a meaningful wait.
     */
    @Test
    void rejectsNonPositiveShutdownTimeout() {
        DatabaseResourceManager database
                = org.mockito.Mockito.mock(DatabaseResourceManager.class);
        PluginFactory factory = ignored -> context -> PluginMetrics.ZERO;
        assertThrows(IllegalArgumentException.class, ()
                -> new PluginExecutionCoordinator(factory, new NoOpPluginRunAudit(),
                        database, Clock.systemUTC(), Duration.ZERO));
        assertThrows(IllegalArgumentException.class, ()
                -> new PluginExecutionCoordinator(factory, new NoOpPluginRunAudit(),
                        database, Clock.systemUTC(), Duration.ofMillis(-1)));
    }

    /**
     * A normal execution records start and successful completion once.
     */
    @Test
    void liveRunCreatesAndCompletesAudit() throws Exception {
        PluginRunAudit audit = mock(PluginRunAudit.class);
        DatabaseResourceManager database = mock(DatabaseResourceManager.class);
        PluginFactory factory = ignored -> context -> new PluginMetrics(4, 3, 1, 0);
        var coordinator = new PluginExecutionCoordinator(
                factory, audit, database, Clock.systemUTC(), Duration.ofSeconds(2));

        var summary = coordinator.execute(List.of(plugin("ofgem")), 1, false);

        assertEquals(PluginRunStatus.SUCCESS, summary.results().get(0).status());
        verify(audit).started(any(UUID.class), eq("ofgem"), anyString(), any());
        verify(audit).completed(argThat(result
                -> result.status() == PluginRunStatus.SUCCESS
                && result.metrics().inserted() == 3));
    }

    /**
     * Dry runs never create audit rows even when they complete successfully.
     */
    @Test
    void dryRunDoesNotRecordAudit() throws Exception {
        PluginRunAudit audit = mock(PluginRunAudit.class);
        DatabaseResourceManager database = mock(DatabaseResourceManager.class);
        PluginFactory factory = ignored -> context -> PluginMetrics.ZERO;
        var coordinator = new PluginExecutionCoordinator(
                factory, audit, database, Clock.systemUTC(), Duration.ofSeconds(2));

        var summary = coordinator.execute(List.of(plugin("ofgem")), 1, true);

        assertEquals(PluginRunStatus.DRY_RUN, summary.results().get(0).status());
        verify(audit, never()).started(any(), anyString(), anyString(), any());
        verify(audit, never()).completed(any());
    }

    /**
     * An audit completion failure must not be reported as plugin success.
     */
    @Test
    void reportsFailedAuditCompletionAsFailedRun() throws Exception {
        PluginRunAudit audit = mock(PluginRunAudit.class);
        doThrow(new IllegalStateException("Audit update failed"))
                .when(audit).completed(any());
        DatabaseResourceManager database = mock(DatabaseResourceManager.class);
        PluginFactory factory = ignored -> context -> PluginMetrics.ZERO;
        var coordinator = new PluginExecutionCoordinator(
                factory, audit, database, Clock.systemUTC(), Duration.ofSeconds(2));

        var summary = coordinator.execute(List.of(plugin("ofgem")), 1, false);

        assertEquals(PluginRunStatus.FAILED, summary.results().get(0).status());
        assertNotNull(summary.results().get(0).errorMessage().orElse(null));
        assertTrue(summary.results().get(0).errorMessage().orElse("")
                .contains("run-audit completion failed"));
        verify(audit).started(any(UUID.class), eq("ofgem"), anyString(), any());
        verify(audit).completed(any());
    }

    /**
     * Plugin.
     *
     * @param id id
     * @return result of plugin
     */
    private static ResolvedPlugin plugin(String id) {
        var descriptor = new PluginDescriptor(id, id, "", "example." + id, true, 1);
        var definition = new PluginDefinition(
                id, id, "", "example." + id, true, 1, id, List.of(), Map.of(), Map.of());
        return new ResolvedPlugin(descriptor, definition);
    }
}
