/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.gui;

import com.towermarsh.opendata.config.ConfigurationEditSession;
import com.towermarsh.opendata.config.ConfigurationRecoveryPlan;
import com.towermarsh.opendata.config.ConfigurationSynchronisationPlan;
import static com.towermarsh.opendata.foundation.NumberFormatter.formatInteger;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCombination;
import javafx.stage.DirectoryChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

/**
 * Configuration Management window.
 * <p>
 * Loads read-only snapshots and exports release defaults or encrypted installed
 * backups on background tasks. Synchronisation previews and confirmed
 * transactions use shared Core services. Ordinary non-sensitive edits are
 * staged and committed with verified backup; authenticated restore and
 * operational reset use confirmed recovery plans.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.6.0
 */
public final class ConfigurationManagementController {

    /**
     * Class logger for configuration management diagnostics.
     */
    private static final Logger LOGGER = Logger.getLogger(ConfigurationManagementController.class.getName());

    /**
     * Opens the shared Settings window, owned by the main window.
     *
     * @param owner main window
     * @param gateway configuration management gateway
     * @throws IOException if the FXML resource cannot be loaded
     */
    static void show(Window owner, ConfigurationManagementGateway gateway) throws IOException {
        var resource = Objects.requireNonNull(ConfigurationManagementController.class
                .getResource("ConfigurationManagementView.fxml"), "Configuration Management FXML");
        var loader = new FXMLLoader(resource);
        Parent root = loader.load();
        ConfigurationManagementController controller = loader.getController();
        controller.gateway = Objects.requireNonNull(gateway, "gateway");
        var window = new Stage();
        controller.stage = window;
        if (owner != null) {
            window.initOwner(owner);
            window.initModality(Modality.WINDOW_MODAL);
        } else {
            window.initModality(Modality.APPLICATION_MODAL);
        }
        window.setTitle("OpenData — Configuration Management");
        window.setScene(new Scene(root, 1180, 740));
        window.setMinWidth(900);
        window.setMinHeight(540);
        var icon = ConfigurationManagementController.class.getResourceAsStream("/opendata-icon-32.png");
        if (icon != null) {
            try (icon) {
                window.getIcons().add(new Image(icon));
            }
        }
        window.setOnCloseRequest(event -> {
            if (controller.exportTask != null || controller.syncTask != null || controller.dirty.get()) {
                event.consume();
                controller.onClose();
            }
        });
        window.setOnHidden(event -> controller.cancelLoad());
        controller.onCheck();
        window.showAndWait();
    }
    /**
     * Gateway to the shared Core configuration management operations.
     */
    private ConfigurationManagementGateway gateway;
    /**
     * Settings window owned by this controller.
     */
    private Stage stage;
    /**
     * Background task loading the current configuration snapshot.
     */
    private Task<ConfigurationManagementSnapshot> loadTask;
    /**
     * Background task exporting configuration or creating a backup.
     */
    private Task<Path> exportTask;
    /**
     * Background task performing a configuration change or recovery operation.
     */
    private Task<?> syncTask;
    /**
     * Captured editing baseline and eligibility policy.
     */
    private ConfigurationEditSession editSession;
    /**
     * Staged property edits awaiting confirmation.
     */
    private final Map<String, String> pending = new LinkedHashMap<>();
    /**
     * Observable flag indicating a background operation is active.
     */
    private final SimpleBooleanProperty busy = new SimpleBooleanProperty(false);
    /**
     * Observable flag indicating unapplied changes.
     */
    private final SimpleBooleanProperty dirty = new SimpleBooleanProperty(false);
    /**
     * Configuration scope associated with the current editing session.
     */
    private String editScope;
    /**
     * Whether to close the window after successfully applying pending edits.
     */
    private boolean closeAfterApply;

    /**
     * FXML tree for selecting configuration sections.
     */
    @FXML
    private TreeView<ConfigurationManagementSnapshot.Section> navigation;
    /**
     * FXML table presenting property comparison rows.
     */
    @FXML
    private TableView<ConfigurationManagementSnapshot.Row> properties;
    /**
     * Table column displaying property keys.
     */
    @FXML
    private TableColumn<ConfigurationManagementSnapshot.Row, String> propertyColumn;
    /**
     * Table column displaying installed values.
     */
    @FXML
    private TableColumn<ConfigurationManagementSnapshot.Row, String> currentColumn;
    /**
     * Table column displaying release defaults.
     */
    @FXML
    private TableColumn<ConfigurationManagementSnapshot.Row, String> defaultColumn;
    /**
     * Table column displaying declared property types.
     */
    @FXML
    private TableColumn<ConfigurationManagementSnapshot.Row, String> typeColumn;
    /**
     * Table column displaying comparison status.
     */
    @FXML
    private TableColumn<ConfigurationManagementSnapshot.Row, String> statusColumn;
    /**
     * Label identifying the selected configuration scope.
     */
    @FXML
    private Label scopeLabel;
    /**
     * Label identifying the displayed configuration source.
     */
    @FXML
    private Label sourceLabel;
    /**
     * Label describing the selected section or property.
     */
    @FXML
    private Label descriptionLabel;
    /**
     * Label displaying the current configuration operation state.
     */
    @FXML
    private Label stateLabel;
    /**
     * Label summarizing the displayed row count.
     */
    @FXML
    private Label countLabel;
    /**
     * Menu action for checking installed configuration.
     */
    @FXML
    private MenuItem checkMenu;
    /**
     * Button for checking installed configuration.
     */
    @FXML
    private Button checkButton;
    /**
     * Menu action for closing the Settings window.
     */
    @FXML
    private MenuItem closeMenu;
    /**
     * Menu action for exporting configuration.
     */
    @FXML
    private MenuItem exportMenu;
    /**
     * Button for exporting configuration.
     */
    @FXML
    private Button exportButton;
    /**
     * Menu action for creating an encrypted backup.
     */
    @FXML
    private MenuItem backupMenu;
    /**
     * Button for creating an encrypted backup.
     */
    @FXML
    private Button backupButton;
    /**
     * Menu action for previewing and applying synchronization.
     */
    @FXML
    private MenuItem syncMenu;
    /**
     * Button for initiating synchronization.
     */
    @FXML
    private Button syncButton;
    /**
     * Menu action for restoring configuration from a backup.
     */
    @FXML
    private MenuItem restoreMenu;
    /**
     * Button for initiating backup restoration.
     */
    @FXML
    private Button restoreButton;
    /**
     * Menu action for resetting operational configuration.
     */
    @FXML
    private MenuItem resetMenu;
    /**
     * Menu action for entering configuration editing.
     */
    @FXML
    private MenuItem editMenu;
    /**
     * Menu action for applying staged changes.
     */
    @FXML
    private MenuItem applyMenu;
    /**
     * Menu action for discarding staged changes.
     */
    @FXML
    private MenuItem discardMenu;
    /**
     * Button for applying staged changes.
     */
    @FXML
    private Button applyButton;
    /**
     * Button for discarding staged changes.
     */
    @FXML
    private Button discardButton;
    /**
     * Table column displaying proposed values before application.
     */
    @FXML
    private TableColumn<ConfigurationManagementSnapshot.Row, String> pendingColumn;

    /**
     * Creates the controller for FXML loading; view dependencies are assigned
     * when the Settings window is opened.
     */
    public ConfigurationManagementController() {
    }

    /**
     * Configures the property table, editing actions, navigation and
     * accelerators.
     */
    @FXML
    private void initialize() {
        propertyColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().property()));
        currentColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().current()));
        defaultColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().defaultValue()));
        typeColumn.setCellValueFactory(cell -> {
            var row = cell.getValue();
            var section = navigation.getSelectionModel().getSelectedItem();
            var type = row.type();
            if (type.isBlank() && editSession != null && section != null
                    && editSession.canEdit(section.getValue().id(), row.property(), row.current())) {
                type = editSession.type(section.getValue().id(), row.property());
            }
            return new ReadOnlyStringWrapper(type);
        });
        pendingColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                pending.getOrDefault(cell.getValue().property(), "—")));
        statusColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                pending.containsKey(cell.getValue().property()) ? "Pending" : cell.getValue().status()));
        properties.setRowFactory(table -> {
            var row = new TableRow<ConfigurationManagementSnapshot.Row>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty() && canEditSelected()) {
                    onEditProperty();
                }
            });
            return row;
        });
        properties.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        properties.setEditable(false);
        navigation.setShowRoot(false);
        navigation.getSelectionModel().selectedItemProperty().addListener((observable, previous, selected)
                -> showSection(selected == null ? null : selected.getValue()));
        properties.getSelectionModel().selectedItemProperty().addListener((observable, previous, selected)
                -> descriptionLabel.setText(selected == null ? "Select a property to see its description."
                        : selected.description().isBlank() ? "No release description available." : selected.description()));
        checkMenu.setAccelerator(KeyCombination.keyCombination("F5"));
        closeMenu.setAccelerator(KeyCombination.keyCombination("Shortcut+W"));
        checkMenu.disableProperty().bind(busy.or(dirty));
        checkButton.disableProperty().bind(checkMenu.disableProperty());
        exportButton.disableProperty().bind(exportMenu.disableProperty());
        exportMenu.disableProperty().bind(busy.or(dirty));
        exportMenu.setAccelerator(KeyCombination.keyCombination("Shortcut+E"));
        backupButton.disableProperty().bind(backupMenu.disableProperty());
        backupMenu.disableProperty().bind(busy.or(dirty));
        backupMenu.setAccelerator(KeyCombination.keyCombination("Shortcut+B"));
        syncMenu.setAccelerator(KeyCombination.keyCombination("Shortcut+Shift+S"));
        syncButton.disableProperty().bind(syncMenu.disableProperty());
        syncMenu.disableProperty().bind(Bindings.createBooleanBinding(()
                -> busy.get() || dirty.get() || !isSynchronisableScope(), busy, dirty,
                navigation.getSelectionModel().selectedItemProperty()));
        navigation.disableProperty().bind(dirty.or(busy));
        editMenu.disableProperty().bind(Bindings.createBooleanBinding(() -> !canEditSelected(),
                busy, properties.getSelectionModel().selectedItemProperty(),
                navigation.getSelectionModel().selectedItemProperty()));
        applyMenu.disableProperty().bind(busy.or(dirty.not()));
        discardMenu.disableProperty().bind(applyMenu.disableProperty());
        applyButton.disableProperty().bind(applyMenu.disableProperty());
        discardButton.disableProperty().bind(discardMenu.disableProperty());
        restoreMenu.disableProperty().bind(syncMenu.disableProperty());
        restoreButton.disableProperty().bind(restoreMenu.disableProperty());
        resetMenu.disableProperty().bind(syncMenu.disableProperty());
        restoreMenu.setAccelerator(KeyCombination.keyCombination("Shortcut+O"));
        applyMenu.setAccelerator(KeyCombination.keyCombination("Shortcut+S"));
        editMenu.setAccelerator(KeyCombination.keyCombination("F2"));
    }

    /**
     * Reloads the installed/default snapshot without making configuration
     * changes.
     */
    @FXML
    private void onCheck() {
        if (loadTask != null || exportTask != null || syncTask != null || dirty.get()) {
            return;
        }
        busy.set(true);
        editSession = null;
        stateLabel.setText("Checking installed properties…");
        var task = new Task<ConfigurationManagementSnapshot>() {
            /**
             * Loads a protected configuration snapshot off the FX thread.
             *
             * @return safe display snapshot
             * @throws IOException on snapshot transaction failure
             */
            @Override
            protected ConfigurationManagementSnapshot call() throws IOException {
                return gateway.load();
            }
        };
        loadTask = task;
        task.setOnSucceeded(event -> {
            if (task == loadTask) {
                loadTask = null;
                installSnapshot(task.getValue());
                stateLabel.setText("Ready — double-click a supported property to edit");
                busy.set(false);
            }
        });
        task.setOnFailed(event -> {
            if (task == loadTask) {
                loadTask = null;
                busy.set(false);
                stateLabel.setText("Check failed — displayed values may be stale");
                // Do not log raw configuration or exception messages at this GUI boundary.
                LOGGER.log(Level.WARNING, "Configuration snapshot failed: " + task.getException().getClass().getSimpleName());
                OpenDataDialogs.error(stage, "Unable to check configuration",
                        "Check the database connection and installed configuration, then try Check again.");
            }
        });
        var worker = new Thread(task, "OpenData-GUI-Configuration");
        worker.setDaemon(true);
        worker.start();
    }

    /**
     * Rebuilds navigation while retaining the selected scope where possible.
     *
     * @param snapshot safe display snapshot
     */
    private void installSnapshot(ConfigurationManagementSnapshot snapshot) {
        editSession = snapshot.editSession();
        var previous = navigation.getSelectionModel().getSelectedItem();
        var selectedId = previous == null ? "application" : previous.getValue().id();
        var root = new TreeItem<>(new ConfigurationManagementSnapshot.Section("root", "Configuration", "", List.of()));
        var plugins = new TreeItem<>(new ConfigurationManagementSnapshot.Section("plugins", "Plugins", "", List.of()));
        TreeItem<ConfigurationManagementSnapshot.Section> selected = null;
        for (var section : snapshot.sections()) {
            var item = new TreeItem<>(section);
            if (section.id().startsWith("plugin:")) {
                plugins.getChildren().add(item);
            } else {
                root.getChildren().add(item);
            }
            if (section.id().equals(selectedId)) {
                selected = item;
            }
        }
        root.getChildren().add(plugins);
        root.setExpanded(true);
        plugins.setExpanded(true);
        navigation.setRoot(root);
        navigation.getSelectionModel().select("plugins".equals(selectedId) ? plugins
                : selected == null ? root.getChildren().getFirst() : selected);
    }

    /**
     * Displays the selected scope and updates the status counts.
     *
     * @param section selected section, or null when no section is selected
     */
    private void showSection(ConfigurationManagementSnapshot.Section section) {
        properties.getItems().setAll(section == null ? List.of() : section.rows());
        scopeLabel.setText(section == null ? "Configuration" : section.name());
        sourceLabel.setText(section == null ? "" : section.source());
        if (section == null) {
            countLabel.setText("");
        } else {
            var missing = section.rows().stream().filter(row -> row.status().equals("Catalogue only")).count();
            var customised = section.rows().stream().filter(row -> row.status().equals("Customised")).count();
            countLabel.setText(formatInteger(section.rows().size()) + " properties • " + formatInteger(customised)
                    + " customised • " + formatInteger(missing) + " catalogue only");
        }
        descriptionLabel.setText("Select a property to see its description.");
    }

    /**
     * Opens the parent-folder chooser for release catalogue export.
     */
    @FXML
    private void onExportDefaults() {
        export(false);
    }

    /**
     * Opens the parent-folder chooser for a complete encrypted installed
     * backup.
     */
    @FXML
    private void onBackup() {
        export(true);
    }

    /**
     * Runs a selected export on a background task, with shared command-state
     * handling and safe error reporting.
     *
     * @param backup true for an installed backup, false for release defaults
     */
    private void export(boolean backup) {
        if (loadTask != null || exportTask != null || syncTask != null || dirty.get()) {
            return;
        }
        var chooser = new DirectoryChooser();
        chooser.setTitle(backup ? "Select parent folder for encrypted configuration backup"
                : "Select parent folder for release defaults");
        var folder = chooser.showDialog(stage);
        if (folder == null) {
            return;
        }
        var name = (backup ? "opendata-backup-" : "opendata-defaults-") + Instant.now().toEpochMilli();
        var target = folder.toPath().resolve(name);
        var operation = backup ? "Encrypted configuration backup" : "Release defaults export";
        busy.set(true);
        stateLabel.setText(operation + " in progress…");
        var task = new Task<Path>() {
            /**
             * Performs the selected export off the JavaFX application thread.
             *
             * @return published directory
             * @throws IOException on export failure
             */
            @Override
            protected Path call() throws IOException {
                return backup ? gateway.backup(target) : gateway.exportDefaults(target);
            }
        };
        exportTask = task;
        task.setOnSucceeded(event -> {
            exportTask = null;
            busy.set(false);
            stateLabel.setText(operation + " complete");
            OpenDataDialogs.information(stage, operation + " complete", task.getValue().toString());
        });
        task.setOnFailed(event -> {
            exportTask = null;
            busy.set(false);
            stateLabel.setText(operation + " failed");
            LOGGER.log(Level.WARNING, operation + " failed: " + task.getException().getClass().getSimpleName());
            OpenDataDialogs.error(stage, operation + " failed",
                    backup ? "Check database connectivity, AES key availability and destination permissions."
                            : "Check the destination permissions and packaged defaults.");
        });
        var worker = new Thread(task, "OpenData-GUI-ConfigurationExport");
        worker.setDaemon(true);
        worker.start();
    }

    /**
     * Determines whether the selected navigation item represents a stored
     * scope.
     *
     * @return true for application, all plugins or one registered plugin
     */
    private boolean isSynchronisableScope() {
        var item = navigation.getSelectionModel().getSelectedItem();
        if (item == null) {
            return false;
        }
        var id = item.getValue().id();
        return "application".equals(id) || "plugins".equals(id) || id.startsWith("plugin:");
    }

    /**
     * Captures a fresh validated plan for the selected scope on a background
     * task.
     */
    @FXML
    private void onSynchronise() {
        var selected = navigation.getSelectionModel().getSelectedItem();
        if (selected == null || !isSynchronisableScope() || loadTask != null
                || exportTask != null || syncTask != null || dirty.get()) {
            return;
        }
        var scope = selected.getValue().id();
        busy.set(true);
        stateLabel.setText("Preparing synchronisation preview…");
        var task = new Task<ConfigurationSynchronisationPlan>() {
            /**
             * Captures and validates the selected configuration.
             *
             * @return opaque validated plan
             * @throws IOException on snapshot failure
             */
            @Override
            protected ConfigurationSynchronisationPlan call() throws IOException {
                return gateway.previewSynchronisation(scope);
            }
        };
        syncTask = task;
        task.setOnSucceeded(event -> {
            var plan = task.getValue();
            if (confirmSynchronisation(plan)) {
                commitSynchronisation(plan);
            } else {
                syncTask = null;
                busy.set(false);
                stateLabel.setText("No configuration changes made");
            }
        });
        task.setOnFailed(event -> synchronisationFailed(task.getException()));
        var worker = new Thread(task, "OpenData-GUI-SynchronisationPreview");
        worker.setDaemon(true);
        worker.start();
    }

    /**
     * Shows the complete key-only report and obtains explicit confirmation.
     *
     * @param plan validated preview
     * @return true only if changes exist and the user confirms
     */
    private boolean confirmSynchronisation(ConfigurationSynchronisationPlan plan) {
        var alert = new Alert(plan.hasChanges() ? Alert.AlertType.CONFIRMATION
                : Alert.AlertType.INFORMATION);
        alert.initOwner(stage);
        alert.setTitle("Configuration synchronisation preview");
        alert.setHeaderText(plan.hasChanges()
                ? "An encrypted backup will be created before changes are committed."
                : "No configuration changes required.");
        var report = new TextArea(String.join(System.lineSeparator(), plan.report()));
        report.setEditable(false);
        report.setWrapText(false);
        report.setPrefColumnCount(90);
        report.setPrefRowCount(22);
        alert.getDialogPane().setContent(report);
        alert.setResizable(true);
        if (plan.hasChanges()) {
            alert.getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);
        }
        return alert.showAndWait().filter(ButtonType.OK::equals).isPresent() && plan.hasChanges();
    }

    /**
     * Commits the exact confirmed plan off the FX thread and refreshes on
     * success.
     *
     * @param plan previously confirmed plan
     */
    private void commitSynchronisation(ConfigurationSynchronisationPlan plan) {
        stateLabel.setText("Backing up and synchronising configuration…");
        var task = new Task<Optional<Path>>() {
            /**
             * Creates the verified backup and commits the locked transaction.
             *
             * @return backup directory, or empty for a no-op
             * @throws IOException on backup or transaction failure
             */
            @Override
            protected Optional<Path> call() throws IOException {
                return gateway.synchronise(plan);
            }
        };
        syncTask = task;
        task.setOnSucceeded(event -> {
            var message = task.getValue().map(path -> "Verified backup: " + path
                    + System.lineSeparator() + "Restart OpenData to activate application-level changes.")
                    .orElse("No configuration changes required.");
            OpenDataDialogs.information(stage, "Configuration synchronised", message);
            syncTask = null;
            busy.set(false);
            onCheck();
        });
        task.setOnFailed(event -> synchronisationFailed(task.getException()));
        var worker = new Thread(task, "OpenData-GUI-Synchronisation");
        worker.setDaemon(true);
        worker.start();
    }

    /**
     * Reports a safe failure and restores command availability.
     *
     * @param failure background task failure
     */
    private void synchronisationFailed(Throwable failure) {
        syncTask = null;
        busy.set(false);
        stateLabel.setText("Synchronisation failed — check configuration before retrying");
        LOGGER.log(Level.WARNING, "Configuration synchronisation failed: " + failure.getClass().getSimpleName());
        OpenDataDialogs.error(stage, "Synchronisation failed",
                "Check configuration versions, property validity, AES key and database access. "
                + "Refresh the configuration before retrying. Retain any created backup.");
    }

    /**
     * Selects an authenticated backup directory for the current scope.
     */
    @FXML
    private void onRestore() {
        if (busy.get() || dirty.get() || !isSynchronisableScope()) {
            return;
        }
        var chooser = new DirectoryChooser();
        chooser.setTitle("Select encrypted configuration backup directory");
        var folder = chooser.showDialog(stage);
        if (folder != null) {
            previewRecovery(Optional.of(folder.toPath()));
        }
    }

    /**
     * Previews the selected scope's supported operational defaults.
     */
    @FXML
    private void onReset() {
        if (!busy.get() && !dirty.get() && isSynchronisableScope()) {
            previewRecovery(Optional.empty());
        }
    }

    /**
     * Builds a read-only recovery preview off the FX thread.
     *
     * @param source backup directory for restore, or empty for reset
     */
    private void previewRecovery(Optional<Path> source) {
        var selected = navigation.getSelectionModel().getSelectedItem();
        if (selected == null || !isSynchronisableScope() || busy.get() || dirty.get()) {
            return;
        }
        var scope = selected.getValue().id();
        var operation = source.isPresent() ? "Restore configuration" : "Reset operational defaults";
        busy.set(true);
        stateLabel.setText("Preparing " + operation.toLowerCase(java.util.Locale.ROOT) + " preview…");
        var task = new Task<ConfigurationRecoveryPlan>() {
            /**
             * Authenticates and validates the selected recovery operation.
             *
             * @return opaque preview
             * @throws IOException on backup or database failure
             */
            @Override
            protected ConfigurationRecoveryPlan call() throws IOException {
                return source.isPresent() ? gateway.previewRestore(scope, source.orElseThrow())
                        : gateway.previewReset(scope);
            }
        };
        syncTask = task;
        task.setOnSucceeded(event -> {
            var plan = task.getValue();
            if (confirmRecovery(operation, plan)) {
                commitRecovery(operation, plan);
            } else {
                syncTask = null;
                busy.set(false);
                stateLabel.setText("No configuration changes made");
            }
        });
        task.setOnFailed(event -> recoveryFailed(operation, task.getException()));
        var worker = new Thread(task, "OpenData-GUI-RecoveryPreview");
        worker.setDaemon(true);
        worker.start();
    }

    /**
     * Displays the exact selected-scope recovery report without exposing
     * values. Cancel is the default action for a destructive operation.
     *
     * @param operation display label
     * @param plan authenticated preview
     * @return true only when changes exist and the user explicitly confirms
     */
    private boolean confirmRecovery(String operation, ConfigurationRecoveryPlan plan) {
        var alert = new Alert(plan.hasChanges() ? Alert.AlertType.CONFIRMATION
                : Alert.AlertType.INFORMATION);
        alert.initOwner(stage);
        alert.setTitle(operation + " — preview");
        alert.setHeaderText(plan.hasChanges()
                ? "Existing selected configuration will be replaced as shown. An encrypted pre-change backup is mandatory."
                : "No configuration changes required.");
        var report = new TextArea(String.join(System.lineSeparator(), plan.report()));
        report.setEditable(false);
        report.setWrapText(false);
        report.setPrefColumnCount(90);
        report.setPrefRowCount(22);
        alert.getDialogPane().setContent(report);
        alert.setResizable(true);
        if (!plan.hasChanges()) {
            alert.showAndWait();
            return false;
        }
        var confirm = new ButtonType(operation, javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
        alert.getButtonTypes().setAll(confirm, ButtonType.CANCEL);
        var confirmButton = (Button) alert.getDialogPane().lookupButton(confirm);
        var cancelButton = (Button) alert.getDialogPane().lookupButton(ButtonType.CANCEL);
        confirmButton.setDefaultButton(false);
        cancelButton.setDefaultButton(true);
        return alert.showAndWait().filter(confirm::equals).isPresent();
    }

    /**
     * Commits the exact explicitly confirmed plan in a background task.
     *
     * @param operation display label
     * @param plan confirmed plan
     */
    private void commitRecovery(String operation, ConfigurationRecoveryPlan plan) {
        stateLabel.setText("Creating pre-change backup and applying recovery…");
        var task = new Task<Optional<Path>>() {
            /**
             * Applies the guarded recovery transaction.
             *
             * @return verified backup path or empty for no changes
             * @throws IOException on backup or transaction failure
             */
            @Override
            protected Optional<Path> call() throws IOException {
                return gateway.recover(plan);
            }
        };
        syncTask = task;
        task.setOnSucceeded(event -> {
            var message = task.getValue().map(path -> "Verified pre-change backup: " + path
                    + System.lineSeparator() + "Restart OpenData for application-level changes.")
                    .orElse("No changes required.");
            OpenDataDialogs.information(stage, operation + " complete", message);
            syncTask = null;
            busy.set(false);
            onCheck();
        });
        task.setOnFailed(event -> recoveryFailed(operation, task.getException()));
        var worker = new Thread(task, "OpenData-GUI-Recovery");
        worker.setDaemon(true);
        worker.start();
    }

    /**
     * Reports a safe recovery failure without logging configuration values.
     *
     * @param operation display label
     * @param failure background task failure
     */
    private void recoveryFailed(String operation, Throwable failure) {
        syncTask = null;
        busy.set(false);
        stateLabel.setText(operation + " failed — check configuration before retrying");
        LOGGER.log(Level.WARNING, operation + " failed: " + failure.getClass().getSimpleName());
        OpenDataDialogs.error(stage, operation + " failed",
                "Check backup format, AES key, scope, database identity and supported plugin versions. "
                + "Refresh the configuration before retrying and retain any pre-change backup.");
    }

    /**
     * Checks whether the selected row is eligible under the captured baseline.
     *
     * @return true when ordinary editing is permitted
     */
    private boolean canEditSelected() {
        var section = navigation.getSelectionModel().getSelectedItem();
        var row = properties.getSelectionModel().getSelectedItem();
        return !busy.get() && editSession != null && section != null && row != null
                && ("Default".equals(row.status()) || "Customised".equals(row.status()))
                && editSession.canEdit(section.getValue().id(), row.property(), row.current());
    }

    /**
     * Stages a supported property using a dialog without modifying SQL Server.
     */
    @FXML
    private void onEditProperty() {
        if (!canEditSelected()) {
            return;
        }
        var selected = properties.getSelectionModel().getSelectedItem();
        var section = navigation.getSelectionModel().getSelectedItem();
        if (selected == null || section == null) {
            return;
        }
        var dialog = new TextInputDialog(pending.getOrDefault(selected.property(), selected.current()));
        dialog.initOwner(stage);
        dialog.setTitle("Edit configuration property");
        dialog.setHeaderText(selected.property());
        var type = editSession.type(section.getValue().id(), selected.property());
        dialog.setContentText("Pending value (" + type + ")");
        dialog.showAndWait().ifPresent(value -> {
            var proposed = value.trim();
            if (!editSession.acceptsOrdinaryValue(proposed)) {
                OpenDataDialogs.error(stage,
                        "Unsupported property value",
                        "Use ordinary non-sensitive values only. Credentials must use their dedicated configuration workflow.");
                return;
            }
            if (proposed.equals(selected.current())) {
                pending.remove(selected.property());
            } else {
                editScope = section.getValue().id();
                pending.put(selected.property(), proposed);
            }
            refreshPending();
        });
    }

    /**
     * Refreshes pending-value presentation and enables applicable commands.
     */
    private void refreshPending() {
        dirty.set(!pending.isEmpty());
        properties.refresh();
        stateLabel.setText(dirty.get() ? formatInteger(pending.size()) + " pending change(s) — Apply or Discard"
                : "Ready — no pending changes");
        if (!dirty.get()) {
            editScope = null;
        }
    }

    /**
     * Discards uncommitted changes following explicit confirmation.
     */
    @FXML
    private void onDiscard() {
        if (!dirty.get() || busy.get()) {
            return;
        }
        var alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Discard all pending changes? No database values will be changed.",
                ButtonType.OK, ButtonType.CANCEL);
        alert.initOwner(stage);
        alert.setTitle("Discard pending changes");
        if (alert.showAndWait().filter(ButtonType.OK::equals).isPresent()) {
            pending.clear();
            refreshPending();
        }
    }

    /**
     * Validates and commits pending changes in a background transaction.
     */
    @FXML
    private void onApply() {
        if (!dirty.get() || busy.get() || editSession == null || editScope == null) {
            return;
        }
        var session = editSession;
        var scope = editScope;
        var changes = Map.copyOf(pending);
        busy.set(true);
        stateLabel.setText("Validating pending changes and creating encrypted backup…");
        var task = new Task<Optional<Path>>() {
            /**
             * Validates and commits the selected pending changes.
             *
             * @return verified backup directory or empty for a no-op
             * @throws IOException on backup or transaction failure
             */
            @Override
            protected Optional<Path> call() throws IOException {
                return gateway.apply(session, scope, changes);
            }
        };
        syncTask = task;
        task.setOnSucceeded(event -> {
            pending.clear();
            refreshPending();
            var message = task.getValue().map(path -> "Verified backup: " + path
                    + System.lineSeparator() + "Restart OpenData for application-level changes.")
                    .orElse("No changes required.");
            OpenDataDialogs.information(stage, "Configuration changes applied", message);
            syncTask = null;
            busy.set(false);
            if (closeAfterApply) {
                closeAfterApply = false;
                stage.close();
            } else {
                onCheck();
            }
        });
        task.setOnFailed(event -> {
            closeAfterApply = false;
            syncTask = null;
            busy.set(false);
            stateLabel.setText("Apply failed — pending changes retained");
            LOGGER.log(Level.WARNING, "Configuration edit failed: " + task.getException().getClass().getSimpleName());
            OpenDataDialogs.error(stage, "Unable to apply configuration",
                    "Validation, backup or database checks failed. Review property types and limits. "
                    + "If configuration has changed elsewhere, discard edits and use Check. "
                    + "Retain any backup and verify the database before retrying.");
        });
        var worker = new Thread(task, "OpenData-GUI-ConfigurationApply");
        worker.setDaemon(true);
        worker.start();
    }

    /**
     * Handles close requests without silently losing pending changes.
     */
    @FXML
    private void onClose() {
        if (exportTask != null || syncTask != null) {
            return;
        }
        if (!dirty.get()) {
            stage.close();
            return;
        }
        var apply = new ButtonType("Apply");
        var discard = new ButtonType("Discard");
        var alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Apply or discard the pending configuration changes before closing?",
                apply, discard, ButtonType.CANCEL);
        alert.initOwner(stage);
        alert.setTitle("Unsaved configuration changes");
        var choice = alert.showAndWait().orElse(ButtonType.CANCEL);
        if (choice.equals(apply)) {
            closeAfterApply = true;
            onApply();
        } else if (choice.equals(discard)) {
            pending.clear();
            refreshPending();
            stage.close();
        }
    }

    /**
     * Cancels an outstanding read-only snapshot when the window closes.
     */
    private void cancelLoad() {
        if (loadTask != null) {
            loadTask.cancel();
            loadTask = null;
        }
    }
}
