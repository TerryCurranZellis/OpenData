/**
 * Stable OpenData plugin, database-resource and configuration contracts.
 * Other OpenData modules depend on this module, never the reverse.
 *
 * @author Terry Curran
 * @since 4.0.0
 * @version 4.5.1
 */
module com.towermarsh.opendata.api {
    requires transitive java.sql;
    requires java.logging;
    requires transitive java.net.http;
    exports com.towermarsh.opendata.config.model;
    exports com.towermarsh.opendata.database;
    exports com.towermarsh.opendata.foundation;
    exports com.towermarsh.opendata.domain.energy;
    exports com.towermarsh.opendata.domain.weather;
    exports com.towermarsh.opendata.exception;
    exports com.towermarsh.opendata.parsing;
    exports com.towermarsh.opendata.plugin;
    exports com.towermarsh.opendata.validation;
    exports com.towermarsh.opendata.transport;
}
