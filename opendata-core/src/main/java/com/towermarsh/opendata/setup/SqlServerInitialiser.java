/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.setup;

import com.towermarsh.opendata.config.PluginRegistration;
import com.towermarsh.opendata.core.plugin.PluginRegistrarLocator;
import com.towermarsh.opendata.database.DatabaseResourceManager;
import com.towermarsh.opendata.database.JdbcQueries;
import com.towermarsh.opendata.database.SqlScriptExecutor;
import com.towermarsh.opendata.exception.ConfigurationException;
import com.towermarsh.opendata.foundation.SqlNames;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Creates an SQL Server database, SQL login, core schema, and permissions.
 * Administrator credentials remain in memory and are not persisted. SQL
 * resources are idempotent and run using administrator connections.
 *
 * @author Terry Curran
 * @since 4.0.0
 * @version 4.6.0
 */
public final class SqlServerInitialiser {

    /**
     * Agreed default for newly created OpenData databases.
     */
    private static final String DATABASE_COLLATION = "Latin1_General_CI_AS";

    /**
     * Ordered core DDL resources, excluding CLI-only login creation scripts.
     */
    private static final List<String> CORE_SCRIPTS
            = List.of(
                    "sql/setup/002-create-core-schema.sql",
                    "sql/setup/003-create-configuration-store.sql",
                    "sql/setup/003a-create-plugin-registry.sql",
                    "sql/setup/006-create-plugin-run-audit.sql");

    /**
     * Creates the target database if it does not already exist.
     *
     * @param master connection to master
     * @param request install request
     * @throws SQLException when SQL Server rejects the statement
     */
    private static void createDatabase(Connection master, InitialisationRequest request)
            throws SQLException {
        var db = request.database();
        var exists = JdbcQueries.query(master, "SELECT DB_ID(?)",
                statement -> statement.setString(1, db),
                result -> result.next() && result.getObject(1) != null);
        if (exists) {
            return;
        }
        try (var sql = master.createStatement()) {
            sql.execute("CREATE DATABASE " + SqlNames.quote(db, "database") + " COLLATE " + DATABASE_COLLATION);
        }
    }

    /**
     * Reports an existing database collation without changing it.
     *
     * @param connection target database connection
     * @param progress setup status callback
     * @throws SQLException if metadata cannot be read
     */
    private static void reportCollation(Connection connection, Consumer<String> progress) throws SQLException {
        try (var statement
                = connection.createStatement(); var result
                = statement.executeQuery("SELECT CONVERT(nvarchar(128), DATABASEPROPERTYEX(DB_NAME(), 'Collation'))")) {
            if (result.next() && !DATABASE_COLLATION.equalsIgnoreCase(result.getNString(1))) {
                progress.accept("WARNING: Database collation differs from " + DATABASE_COLLATION
                        + "; existing collation retained.");
            }
        }
    }

    /**
     * Creates the application login if missing, without changing an existing
     * login or resetting its password.
     *
     * @param master connection to master
     * @param request install request
     * @throws SQLException when login creation fails
     */
    @SuppressFBWarnings(value = "SQL_NONCONSTANT_STRING_PASSED_TO_EXECUTE", justification
            = "CREATE LOGIN does not accept JDBC parameters for identifiers or its DDL password; "
            + "InitialisationRequest restricts login identifiers to letters, digits and underscores "
            + "and the password SQL literal has apostrophes escaped.")
    private static void createSqlLogin(Connection master, InitialisationRequest request)
            throws SQLException {
        var exists = JdbcQueries.query(master,
                "SELECT COUNT(*) FROM sys.server_principals WHERE name = ?",
                statement -> statement.setString(1, request.applicationUser()), result -> {
                    result.next();
                    return result.getInt(1) != 0;
                });
        if (exists) {
            return;
        }
        // SQL Server CREATE LOGIN forbids bind placeholders in the PASSWORD DDL.
        // Escape the SQL literal and restrict the login to a validated identifier.
        var command = "CREATE LOGIN " + SqlNames.quote(request.applicationUser(), "applicationUser")
                + " WITH PASSWORD = N'" + request.applicationPassword().replace("'", "''")
                + "', CHECK_POLICY = ON, CHECK_EXPIRATION = OFF";
        try (var sql = master.createStatement()) {
            sql.execute(command);
        }
    }

    /**
     * Creates the application database principal and grants registry, core, and
     * schema-DDL rights required by the existing plugin registration API.
     *
     * @param connection administrator connection to target database
     * @param request install request
     * @throws SQLException if permissions cannot be granted
     */
    private static void createApplicationUser(
            Connection connection, InitialisationRequest request) throws SQLException {
        var login = SqlNames.quote(request.applicationUser(), "applicationUser");
        try (var statement = connection.createStatement()) {
            statement.execute("IF DATABASE_PRINCIPAL_ID(N'" + request.applicationUser()
                    + "') IS NULL CREATE USER " + login + " FOR LOGIN " + login);
            statement.execute("IF DATABASE_PRINCIPAL_ID(N'opendata_app') IS NULL "
                    + "CREATE ROLE [opendata_app] AUTHORIZATION [dbo]");
            statement.execute("IF IS_ROLEMEMBER(N'opendata_app', N'" + request.applicationUser()
                    + "') <> 1 ALTER ROLE [opendata_app] ADD MEMBER " + login);
            // Existing SQL registration hooks issue CREATE SCHEMA/TABLE; the app
            // must retain DDL rights for later plugin registrations as designed.
            statement.execute("IF IS_ROLEMEMBER(N'db_ddladmin', N'" + request.applicationUser()
                    + "') <> 1 ALTER ROLE [db_ddladmin] ADD MEMBER " + login);
            statement.execute("GRANT SELECT, INSERT, UPDATE, DELETE ON SCHEMA::[core] TO [opendata_app]");
        }
    }

    /**
     * Reads and executes each GO-delimited script, replacing only the original
     * literal OpenData database directive for custom database names.
     *
     * @param connection target database administrator connection
     * @param resource classpath SQL resource
     * @param dbName validated database identifier
     * @throws SQLException if an SQL batch fails
     */
    private static void runResource(
            Connection connection, String resource, String dbName) throws SQLException {
        String script;
        try {
            script = SqlScriptExecutor.readResource(SqlServerInitialiser.class.getClassLoader(), resource)
                    .replace("USE [OpenData];", "USE " + SqlNames.quote(dbName, "database") + ";");
        } catch (FileNotFoundException exception) {
            throw new ConfigurationException("Missing core SQL setup resource: " + resource, exception);
        } catch (IOException exception) {
            throw new ConfigurationException("Unable to read core SQL setup resource " + resource, exception);
        }
        SqlScriptExecutor.execute(connection, script, "Core SQL " + resource);
    }

    /**
     * Creates an SQL Server initialiser.
     */
    public SqlServerInitialiser() {
        // Intentionally stateless.
    }

    /**
     * Creates the database and application SQL login when absent, then runs the
     * established core DDL scripts and grants the access needed for plugin
     * schema installation. On a retry, existing objects are retained.
     *
     * @param request validated first-run settings
     * @param progress status callback, never sent credentials
     */
    public void initialise(InitialisationRequest request, Consumer<String> progress) {
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(progress, "progress");
        try {
            Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
            progress.accept("Connecting to SQL Server using the temporary administrator login...");
            try (var master = DriverManager.getConnection(
                    request.jdbcUrl("master"), request.administrator(), request.administratorPassword())) {
                createDatabase(master, request);
                createSqlLogin(master, request);
            }
            try (var database = DriverManager.getConnection(
                    request.jdbcUrl(request.database()), request.administrator(), request.administratorPassword())) {
                reportCollation(database, progress);
                progress.accept("Creating OpenData core tables and schema...");
                for (var resource : CORE_SCRIPTS) {
                    runResource(database, resource, request.database());
                }
                progress.accept("Granting SQL permissions to the OpenData application login...");
                createApplicationUser(database, request);
            }
        } catch (SQLException | ClassNotFoundException exception) {
            throw new ConfigurationException(
                    "SQL Server initialisation failed. Verify login permissions, TLS and network settings. "
                    + exception.getMessage(), exception);
        }
    }

    /**
     * Uses administrator privileges for plugin DDL and GRANT statements.
     * Database metadata is still subsequently persisted by the normal
     * application login; the administrative password is never persisted.
     *
     * @param request temporary administrator connection settings
     * @param plugins validated plugins to initialise
     * @param progress status callback
     */
    public void installPluginSchemas(
            InitialisationRequest request,
            List<PluginRegistration> plugins,
            Consumer<String> progress) {
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(plugins, "plugins");
        Objects.requireNonNull(progress, "progress");
        try (var adminDatabase = new AdministratorDatabase(request)) {
            var locator = new PluginRegistrarLocator();
            for (var registration : plugins) {
                progress.accept("Installing database tables for " + registration.descriptor().id() + "...");
                locator.install(registration.descriptor(), adminDatabase);
            }
        }
    }

    /**
     * Minimal connection-owning adapter for administrative plugin DDL. Every
     * plugin registration hook borrows a fresh SQL Server connection.
     */
    private static final class AdministratorDatabase implements DatabaseResourceManager {

        /**
         * First-run request containing connection settings and temporary
         * administrator credentials.
         */
        private final InitialisationRequest request;

        /**
         * Stores the temporary administrator credentials for this setup run.
         *
         * @param request first-run settings
         */
        private AdministratorDatabase(InitialisationRequest request) {
            this.request = request;
        }

        /**
         * Opens one administrator connection to the new database.
         *
         * @return database connection owned by the caller
         * @throws SQLException if the connection cannot be established
         */
        @Override
        public Connection getConnection() throws SQLException {
            return DriverManager.getConnection(request.jdbcUrl(request.database()),
                    request.administrator(), request.administratorPassword());
        }

        /**
         * Closes this connection factory; connections are scoped per call.
         */
        @Override
        public void close() {
            // No pooled connections or state to close.
        }
    }

}
