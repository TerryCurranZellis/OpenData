/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.gui;

import com.towermarsh.opendata.app.ApplicationInfo;
import com.towermarsh.opendata.core.logging.LoggingManager;
import com.towermarsh.opendata.core.plugin.PluginExecutionSummary;
import static com.towermarsh.opendata.foundation.ExceptionMessages.rootCauseMessage;
import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.control.cell.CheckBoxTableCell;
import javafx.scene.input.KeyCombination;
import javafx.stage.Window;

/**
 * Controller for {@code OpenDataMainView.fxml}.
 *
 * <p>
 * Plugin reads, administration, information and execution operations run behind
 * focused service adapters on JavaFX {@link Task}s. The controller owns only
 * selection snapshots, dialogs, status feedback, live-log attachment and
 * presentation refresh.</p>
 *
 * @author Terry Curran
 * @since 3.3.0
 * @version 4.6.0
 */
public final class OpenDataMainController {

    /**
     * Class logger for main-window operations.
     */
    private static final Logger LOGGER = Logger.getLogger(OpenDataMainController.class.getName());

    /**
     * Selection summary.
     *
     * @param pluginIds requested plugin ids
     * @return result of selection summary
     */
    private static String selectionSummary(List<String> pluginIds) {
        return "Selected plugin" + pluralSuffix(pluginIds) + ":\n"
                + String.join(System.lineSeparator(), pluginIds);
    }

    /**
     * Registration summary.
     *
     * @param candidates requested candidates
     * @return result of registration summary
     */
    private static String registrationSummary(
            List<PluginRegistrationCandidate> candidates) {
        return candidates.stream()
                .map(candidate -> "%s — %s (%s)".formatted(
                        candidate.pluginId(),
                        candidate.displayName(),
                        candidate.file().getFileName()))
                .collect(java.util.stream.Collectors.joining(System.lineSeparator()));
    }

    /**
     * Plural suffix.
     *
     * @param values value of values
     * @return result of plural suffix
     */
    private static String pluralSuffix(List<?> values) {
        return values.size() == 1 ? "" : "s";
    }

    /**
     * Service loading registered plugins and their latest run status.
     */
    private final PluginTableDataLoader pluginDataLoader;
    /**
     * Gateway for registering, unregistering, enabling and disabling plugins.
     */
    private final PluginAdministrationGateway pluginAdministration;
    /**
     * Gateway loading details for a selected plugin.
     */
    private final PluginDetailGateway pluginDetailGateway;
    /**
     * Gateway to configuration management operations.
     */
    private final ConfigurationManagementGateway settingsGateway;
    /**
     * Service reading the current application log.
     */
    private final LogViewerService logViewerService;
    /**
     * Gateway executing selected plugins in normal or dry-run mode.
     */
    private final PluginExecutionGateway pluginExecutionGateway;
    /**
     * Table header checkbox controlling row selection.
     */
    private final CheckBox selectAllCheckBox = new CheckBox();
    /**
     * Background task refreshing plugin table entries.
     */
    private Task<List<PluginTableEntry>> pluginLoadTask;
    /**
     * Background task performing plugin administration.
     */
    private Task<?> administrationTask;
    /**
     * Background task loading information for presentation.
     */
    private Task<?> informationTask;
    /**
     * Background task executing selected plugins.
     */
    private Task<PluginExecutionSummary> executionTask;
    /**
     * Guard against recursive selection updates.
     */
    private boolean updatingSelectAllState;

    /**
     * FXML table displaying registered plugins.
     */
    @FXML
    private TableView<PluginRow> pluginTable;

    /**
     * Table column containing selection checkboxes.
     */
    @FXML
    private TableColumn<PluginRow, Boolean> selectedColumn;

    /**
     * Table column displaying plugin identifiers.
     */
    @FXML
    private TableColumn<PluginRow, String> pluginIdColumn;

    /**
     * Table column displaying plugin descriptions.
     */
    @FXML
    private TableColumn<PluginRow, String> descriptionColumn;

    /**
     * Table column displaying enabled or disabled state.
     */
    @FXML
    private TableColumn<PluginRow, String> enabledColumn;

    /**
     * Table column displaying the most recent run status.
     */
    @FXML
    private TableColumn<PluginRow, String> lastRunStatusColumn;

    /**
     * Table column displaying the most recent run timestamp.
     */
    @FXML
    private TableColumn<PluginRow, String> lastRunDateColumn;

    /**
     * Label displaying application operation status.
     */
    @FXML
    private Label stateLabel;

    /**
     * Label displaying the number of selected plugins.
     */
    @FXML
    private Label selectedLabel;

    /**
     * Current logging mode, independent of plugin execution status.
     */
    @FXML
    private Label verboseStatusLabel;

    /**
     * Session-wide verbose logging toggle.
     */
    @FXML
    private CheckMenuItem verboseLoggingMenuItem;

    /**
     * Placeholder label shown when the plugin table has no rows.
     */
    @FXML
    private Label tablePlaceholderLabel;

    /**
     * Menu action opening Settings.
     */
    @FXML
    private MenuItem settingsMenuItem;

    /**
     * Menu action exiting the application.
     */
    @FXML
    private MenuItem exitMenuItem;

    /**
     * Menu action selecting all plugin rows.
     */
    @FXML
    private MenuItem selectAllMenuItem;

    /**
     * Menu action discovering and registering available plugins.
     */
    @FXML
    private MenuItem registerMenuItem;

    /**
     * Menu action registering a plugin from an explicitly selected file.
     */
    @FXML
    private MenuItem registerFromFileMenuItem;

    /**
     * Menu action removing selected plugin registrations.
     */
    @FXML
    private MenuItem unregisterMenuItem;

    /**
     * Menu action enabling selected plugins.
     */
    @FXML
    private MenuItem enableMenuItem;

    /**
     * Menu action disabling selected plugins.
     */
    @FXML
    private MenuItem disableMenuItem;

    /**
     * Menu action executing selected plugins.
     */
    @FXML
    private MenuItem executeMenuItem;

    /**
     * Menu action executing selected plugins without persistence.
     */
    @FXML
    private MenuItem dryRunMenuItem;

    /**
     * Menu action opening the user guide.
     */
    @FXML
    private MenuItem helpMenuItem;

    /**
     * Toolbar button registering available plugins.
     */
    @FXML
    private Button registerButton;

    /**
     * Toolbar button removing selected plugin registrations.
     */
    @FXML
    private Button unregisterButton;

    /**
     * Toolbar button enabling selected plugins.
     */
    @FXML
    private Button enableButton;

    /**
     * Toolbar button disabling selected plugins.
     */
    @FXML
    private Button disableButton;

    /**
     * Toolbar button executing selected plugins.
     */
    @FXML
    private Button executeButton;

    /**
     * Toolbar button executing selected plugins in dry-run mode.
     */
    @FXML
    private Button dryRunButton;

    /**
     * Creates the FXML controller using production GUI services.
     */
    public OpenDataMainController() {
        this(
                new PluginTableDataLoader(),
                new PluginAdministrationGateway(),
                new PluginDetailGateway(),
                new ConfigurationManagementGateway(),
                new LogViewerService(),
                new PluginExecutionGateway());
    }

    /**
     * Creates the controller with explicit services for focused tests.
     *
     * @param pluginDataLoader plugin-table data loader
     * @param pluginAdministration plugin administration adapter
     */
    OpenDataMainController(
            PluginTableDataLoader pluginDataLoader,
            PluginAdministrationGateway pluginAdministration) {
        this(
                pluginDataLoader,
                pluginAdministration,
                new PluginDetailGateway(),
                new ConfigurationManagementGateway(),
                new LogViewerService(),
                new PluginExecutionGateway());
    }

    /**
     * Creates the controller with explicit read and administration services.
     *
     * @param pluginDataLoader main table loader
     * @param pluginAdministration plugin administration adapter
     * @param pluginDetailGateway plugin detail reader
     * @param settingsGateway application settings reader
     * @param logViewerService application log reader
     * @param pluginExecutionGateway plugin Execute/Dry-run adapter
     */
    OpenDataMainController(
            PluginTableDataLoader pluginDataLoader,
            PluginAdministrationGateway pluginAdministration,
            PluginDetailGateway pluginDetailGateway,
            ConfigurationManagementGateway settingsGateway,
            LogViewerService logViewerService,
            PluginExecutionGateway pluginExecutionGateway) {
        this.pluginDataLoader = Objects.requireNonNull(pluginDataLoader, "pluginDataLoader");
        this.pluginAdministration = Objects.requireNonNull(
                pluginAdministration, "pluginAdministration");
        this.pluginDetailGateway = Objects.requireNonNull(
                pluginDetailGateway, "pluginDetailGateway");
        this.settingsGateway = Objects.requireNonNull(settingsGateway, "settingsGateway");
        this.logViewerService = Objects.requireNonNull(logViewerService, "logViewerService");
        this.pluginExecutionGateway = Objects.requireNonNull(
                pluginExecutionGateway, "pluginExecutionGateway");
    }

    /**
     * Assigns main-window shortcuts to the existing menu, toolbar and selection
     * actions. Menu item disablement prevents shortcuts from bypassing
     * task-state guards. F1 uses the existing Help action and Windows
     * CHM/JavaFX fallback.
     */
    private void configureAccelerators() {
        exitMenuItem.setAccelerator(KeyCombination.keyCombination("Alt+X"));
        settingsMenuItem.setAccelerator(KeyCombination.keyCombination("Alt+S"));
        selectAllMenuItem.setAccelerator(KeyCombination.keyCombination("Alt+A"));
        unregisterMenuItem.setAccelerator(KeyCombination.keyCombination("Alt+U"));
        registerMenuItem.setAccelerator(KeyCombination.keyCombination("Alt+R"));
        disableMenuItem.setAccelerator(KeyCombination.keyCombination("Alt+D"));
        enableMenuItem.setAccelerator(KeyCombination.keyCombination("Alt+E"));
        dryRunMenuItem.setAccelerator(KeyCombination.keyCombination("Alt+Y"));
        executeMenuItem.setAccelerator(KeyCombination.keyCombination("Alt+P"));
        helpMenuItem.setAccelerator(KeyCombination.keyCombination("F1"));
    }

    /**
     * Configures the main page once the FXML has been loaded.
     */
    @FXML
    private void initialize() {
        configureAccelerators();
        refreshVerboseLoggingStatus();
        pluginTable.setEditable(true);
        pluginTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        configureSelectAllCheckBox();
        selectedColumn.setCellValueFactory(data -> data.getValue().selectedProperty());
        selectedColumn.setCellFactory(CheckBoxTableCell.forTableColumn(selectedColumn));
        pluginIdColumn.setCellValueFactory(data -> data.getValue().pluginIdProperty());
        descriptionColumn.setCellValueFactory(data -> data.getValue().descriptionProperty());
        enabledColumn.setCellValueFactory(data -> data.getValue().enabledStateProperty());
        lastRunStatusColumn.setCellValueFactory(data -> data.getValue().lastRunStatusProperty());
        lastRunDateColumn.setCellValueFactory(data -> data.getValue().lastRunDateProperty());

        refreshPluginTable();
    }

    /**
     * Applies the selected session logging level without restarting the GUI or
     * replacing the currently open log files.
     */
    @FXML
    private void onVerboseLogging() {
        LoggingManager.setVerbose(verboseLoggingMenuItem.isSelected());
        refreshVerboseLoggingStatus();
        LOGGER.log(Level.INFO, "Verbose logging {0}",
                LoggingManager.isVerbose() ? "enabled (FINE)" : "disabled (INFO)");
    }

    /**
     * Reflects the actual logging mode in both the menu and the persistent
     * status-bar indicator, including a verbose command-line launch.
     */
    private void refreshVerboseLoggingStatus() {
        var verbose = LoggingManager.isVerbose();
        verboseLoggingMenuItem.setSelected(verbose);
        verboseStatusLabel.setText(verbose ? "Verbose logging: ON (FINE)" : "Verbose logging: OFF (INFO)");
    }

    /**
     * Configures the bulk-selection checkbox shown in the Selected column
     * header.
     */
    private void configureSelectAllCheckBox() {
        selectAllCheckBox.setAllowIndeterminate(false);
        selectAllCheckBox.setFocusTraversable(false);
        selectAllCheckBox.setAccessibleText("Select or clear all plugins");
        selectAllCheckBox.setTooltip(new Tooltip("Select or clear all plugins (Alt+A selects all)"));
        selectAllMenuItem.disableProperty().bind(selectAllCheckBox.disableProperty());
        selectAllCheckBox.setOnAction(event -> applyBulkSelection(selectAllCheckBox.isSelected()));
        selectedColumn.setGraphic(selectAllCheckBox);
    }

    /**
     * Selects every displayed plugin without toggling an existing full
     * selection. Used by Edit > Select All and its Alt+A accelerator.
     */
    @FXML
    private void onSelectAll() {
        applyBulkSelection(true);
    }

    /**
     * Applies a shared bulk selection for the header checkbox and Select All
     * menu. Does nothing while selection is disabled or the header state is
     * being refreshed.
     *
     * @param selected whether to select or clear all displayed plugins
     */
    private void applyBulkSelection(boolean selected) {
        if (updatingSelectAllState || selectAllCheckBox.isDisabled()) {
            return;
        }
        PluginSelectionSupport.setAllSelected(pluginTable.getItems(), selected);
        updateSelectionCount();
    }

    /**
     * Reloads the main table from the persistent plugin registry.
     */
    void refreshPluginTable() {
        if (pluginLoadTask != null && pluginLoadTask.isRunning()) {
            pluginLoadTask.cancel();
        }

        setState("Loading plugin details...");
        tablePlaceholderLabel.setText("Loading plugin details...");
        setMutatingActionsDisabled(true);
        setPluginTableDisabled(true);
        pluginTable.getItems().clear();
        updateSelectionCount();

        var task = new Task<List<PluginTableEntry>>() {
            /**
             * {@inheritDoc}
             *
             * @return result of call
             */
            @Override
            protected List<PluginTableEntry> call() {
                return pluginDataLoader.load();
            }
        };
        pluginLoadTask = task;

        task.setOnSucceeded(event -> {
            if (task != pluginLoadTask) {
                return;
            }
            replaceRows(task.getValue());
            tablePlaceholderLabel.setText("No plugins registered");
            setPluginTableDisabled(false);
            setMutatingActionsDisabled(false);
            setState("Ready");
        });

        task.setOnFailed(event -> {
            if (task != pluginLoadTask) {
                return;
            }
            var exception = task.getException();
            LOGGER.log(Level.SEVERE,
                    "Unable to load plugin details: {0}",
                    rootCauseMessage(exception));
            LOGGER.log(Level.FINE, "Plugin table loading failure details.", exception);
            pluginTable.getItems().clear();
            tablePlaceholderLabel.setText("Plugin details could not be loaded");
            setPluginTableDisabled(true);
            setMutatingActionsDisabled(false);
            updateSelectionCount();
            setState("Unable to load plugin details");
        });

        var worker = new Thread(task, "OpenData-GUI-PluginLoader");
        worker.setDaemon(true);
        worker.start();
    }

    /**
     * Replace rows.
     *
     * @param entries input entries
     */
    private void replaceRows(List<PluginTableEntry> entries) {
        var rows = FXCollections.observableArrayList(
                entries.stream().map(PluginRow::from).toList());
        rows.forEach(row -> row.selectedProperty().addListener(
                (observable, oldValue, newValue) -> updateSelectionCount()));
        pluginTable.setItems(rows);
        updateSelectionCount();
    }

    /**
     * Updates selection count.
     */
    private void updateSelectionCount() {
        var count = PluginSelectionSupport.countSelected(pluginTable.getItems());
        selectedLabel.setText(count + (count == 1 ? " item selected" : " items selected"));
        updateSelectAllCheckBox();
    }

    /**
     * Updates the header checkbox so it mirrors the current row-selection
     * state.
     */
    private void updateSelectAllCheckBox() {
        updatingSelectAllState = true;
        try {
            var rows = pluginTable.getItems();
            var anySelected = PluginSelectionSupport.anySelected(rows);
            var allSelected = PluginSelectionSupport.allSelected(rows);
            selectAllCheckBox.setSelected(allSelected);
            selectAllCheckBox.setIndeterminate(anySelected && !allSelected);
            selectAllCheckBox.setDisable(pluginTable.isDisable() || rows.isEmpty());
        } finally {
            updatingSelectAllState = false;
        }
    }

    /**
     * Enables or disables the table and its bulk-selection checkbox together.
     *
     * @param disabled whether the table should be disabled
     */
    private void setPluginTableDisabled(boolean disabled) {
        pluginTable.setDisable(disabled);
        updateSelectAllCheckBox();
    }

    /**
     * Updates state.
     *
     * @param state input state
     */
    private void setState(String state) {
        stateLabel.setText(state);
    }

    /**
     * Handles the exit GUI action.
     */
    @FXML
    private void onExit() {
        Platform.exit();
    }

    /**
     * Opens Configuration Management from both existing Settings actions.
     */
    @FXML
    private void onSettings() {
        if (pluginLoadTask != null && pluginLoadTask.isRunning()
                || informationTask != null && informationTask.isRunning()
                || administrationTask != null && administrationTask.isRunning()
                || executionTask != null && executionTask.isRunning()) {
            setState("Wait for the active operation to finish before opening Settings");
            return;
        }
        try {
            ConfigurationManagementController.show(ownerWindow(), settingsGateway);
            setState("Ready");
        } catch (IOException | RuntimeException exception) {
            LOGGER.log(Level.WARNING, "Unable to open Configuration Management: " + exception.getClass().getSimpleName());
            OpenDataDialogs.error(ownerWindow(), "Unable to open Configuration Management",
                    "The configuration window could not be loaded.");
        }
    }

    /**
     * Scans the plugin configuration folder for valid definitions that are not
     * already registered, confirms the discoveries, and registers them.
     */
    @FXML
    private void onRegister() {
        runAdministrationTask(
                "Scanning plugin configuration folder...",
                pluginAdministration::discoverNewPlugins,
                candidates -> {
                    if (candidates.isEmpty()) {
                        setState("Ready");
                        OpenDataDialogs.information(
                                ownerWindow(),
                                "No new plugins found",
                                "No unregistered plugin properties files were found in the "
                                + "OpenData plugin configuration folder.");
                        return;
                    }
                    setState("Ready");
                    if (OpenDataDialogs.confirm(
                            ownerWindow(),
                            "Confirm Registration",
                            "Register discovered plugin" + pluralSuffix(candidates) + "?",
                            registrationSummary(candidates))) {
                        registerDiscoveredPlugins(candidates);
                    }
                },
                "Unable to scan plugin configuration folder");
    }

    /**
     * Selects a complete plugin properties file with JavaFX FileChooser and
     * registers that definition.
     */
    @FXML
    private void onRegisterFromFile() {
        OpenDataDialogs.choosePluginDefinitionFile(
                ownerWindow(), pluginAdministration.registrationDirectories())
                .ifPresent(file -> runAdministrationTask(
                        "Registering plugin from " + file.getFileName() + "...",
                        () -> pluginAdministration.registerFromFile(file),
                        pluginId -> {
                            LOGGER.log(Level.INFO, "Registered or retained plugin from file: {0}", pluginId);
                            refreshPluginTable();
                        },
                        "Unable to register plugin from file"));
    }

    /**
     * Unregisters all explicitly checked plugins after confirmation.
     */
    @FXML
    private void onUnregister() {
        var pluginIds = selectedPluginIdsOrWarn();
        if (pluginIds.isEmpty()) {
            return;
        }
        if (!OpenDataDialogs.confirm(
                ownerWindow(),
                "Confirm Unregister",
                "Unregister selected plugin" + pluralSuffix(pluginIds) + "?",
                selectionSummary(pluginIds))) {
            return;
        }
        runAdministrationTask(
                "Unregistering selected plugin" + pluralSuffix(pluginIds) + "...",
                () -> pluginAdministration.unregister(pluginIds),
                completed -> {
                    LOGGER.log(Level.INFO, "Unregistered plugin(s): {0}", completed);
                    refreshPluginTable();
                },
                "Unable to unregister selected plugin" + pluralSuffix(pluginIds));
    }

    /**
     * Enables all explicitly checked plugins after confirmation.
     */
    @FXML
    private void onEnable() {
        changeEnabledState(true);
    }

    /**
     * Disables all explicitly checked plugins after confirmation.
     */
    @FXML
    private void onDisable() {
        changeEnabledState(false);
    }

    /**
     * Handles the execute GUI action.
     */
    @FXML
    private void onExecute() {
        startExecution(false);
    }

    /**
     * Handles the dry run GUI action.
     */
    @FXML
    private void onDryRun() {
        startExecution(true);
    }

    /**
     * Start execution.
     *
     * @param dryRun input dry run
     */
    private void startExecution(boolean dryRun) {
        var pluginIds = selectedPluginIdsOrWarn();
        if (pluginIds.isEmpty()) {
            return;
        }
        if (pluginLoadTask != null && pluginLoadTask.isRunning()) {
            setState("Plugin details are still loading");
            return;
        }
        if (executionTask != null && executionTask.isRunning()) {
            setState("A plugin execution is already running");
            return;
        }
        if (administrationTask != null && administrationTask.isRunning()) {
            setState("An administration operation is already running");
            return;
        }
        if (informationTask != null && informationTask.isRunning()) {
            setState("An information operation is already running");
            return;
        }

        var operationName = dryRun ? "Dry-run" : "Execute";
        var confirmation = selectionSummary(pluginIds)
                + System.lineSeparator() + System.lineSeparator()
                + (dryRun
                        ? "Dry-run performs extraction and transformation but does not write "
                        + "plugin data or generic run-audit rows."
                        : "Execute may insert or update persistent plugin data.");
        if (!OpenDataDialogs.confirm(
                ownerWindow(),
                "Confirm " + operationName,
                operationName + " selected plugin" + pluralSuffix(pluginIds) + "?",
                confirmation)) {
            return;
        }

        var executionWindow = new OpenDataExecutionWindow(
                ownerWindow(), operationName, pluginIds);
        var liveLogHandler = new JavaFxLogHandler(executionWindow::appendLog);
        var applicationLogger = LoggingManager.getLogger();
        applicationLogger.addHandler(liveLogHandler);

        setState((dryRun ? "Dry-running" : "Executing")
                + " selected plugin" + pluralSuffix(pluginIds) + "...");
        setMutatingActionsDisabled(true);
        setPluginTableDisabled(true);
        executionWindow.show();

        var task = new Task<PluginExecutionSummary>() {
            /**
             * {@inheritDoc}
             *
             * @return result of call
             * @throws Exception if call fails
             */
            @Override
            protected PluginExecutionSummary call() throws Exception {
                return pluginExecutionGateway.execute(pluginIds, dryRun);
            }
        };
        executionTask = task;

        task.setOnSucceeded(event -> {
            if (task != executionTask) {
                return;
            }
            executionTask = null;
            liveLogHandler.flush();
            applicationLogger.removeHandler(liveLogHandler);
            liveLogHandler.close();

            var summary = task.getValue();
            executionWindow.complete(summary);
            setState(summary.allSuccessful()
                    ? operationName + " completed successfully"
                    : operationName + " completed with failures");
            setMutatingActionsDisabled(false);
            setPluginTableDisabled(false);
            refreshPluginTable();
        });

        task.setOnFailed(event -> {
            if (task != executionTask) {
                return;
            }
            executionTask = null;
            var exception = task.getException();
            var message = rootCauseMessage(exception);
            LOGGER.log(Level.SEVERE, operationName + " failed: {0}", message);
            LOGGER.log(Level.FINE, "GUI plugin execution failure details.", exception);
            liveLogHandler.flush();
            applicationLogger.removeHandler(liveLogHandler);
            liveLogHandler.close();

            executionWindow.fail(message);
            setState(operationName + " failed");
            setMutatingActionsDisabled(false);
            setPluginTableDisabled(false);
            refreshPluginTable();
        });

        var worker = new Thread(task, "OpenData-GUI-PluginExecution");
        worker.setDaemon(true);
        worker.start();
    }

    /**
     * Handles the plugin detail GUI action.
     */
    @FXML
    private void onPluginDetail() {
        var pluginId = singleSelectedPluginIdOrWarn();
        if (pluginId == null) {
            return;
        }
        runInformationTask(
                "Loading plugin details for " + pluginId + "...",
                () -> pluginDetailGateway.load(pluginId),
                entries -> {
                    setState("Ready");
                    OpenDataInformationDialogs.showProperties(
                            ownerWindow(),
                            "Plugin Detail — " + pluginId,
                            "Stored configuration for " + pluginId,
                            entries);
                },
                "Unable to load plugin details");
    }

    /**
     * Handles the logs GUI action.
     */
    @FXML
    private void onLogs() {
        runInformationTask(
                "Loading application log...",
                logViewerService::load,
                snapshot -> {
                    setState("Ready");
                    OpenDataInformationDialogs.showLog(ownerWindow(), snapshot);
                },
                "Unable to load application log");
    }

    /**
     * Handles the help GUI action.
     */
    @FXML
    private void onHelp() {
        setState("Ready");
        OpenDataHelpLauncher.show(ownerWindow());
    }

    /**
     * Handles the about GUI action.
     */
    @FXML
    private void onAbout() {
        setState("Ready");
        OpenDataInformationDialogs.showAbout(ownerWindow(), ApplicationInfo.current());
    }

    /**
     * Register discovered plugins.
     *
     * @param candidates requested candidates
     */
    private void registerDiscoveredPlugins(
            List<PluginRegistrationCandidate> candidates) {
        runAdministrationTask(
                "Registering discovered plugin" + pluralSuffix(candidates) + "...",
                () -> pluginAdministration.registerDiscovered(candidates),
                completed -> {
                    LOGGER.log(Level.INFO, "Registered discovered plugin(s): {0}", completed);
                    refreshPluginTable();
                },
                "Unable to register discovered plugin" + pluralSuffix(candidates));
    }

    /**
     * Change enabled state.
     *
     * @param enabled input enabled
     */
    private void changeEnabledState(boolean enabled) {
        var pluginIds = selectedPluginIdsOrWarn();
        if (pluginIds.isEmpty()) {
            return;
        }
        var action = enabled ? "Enable" : "Disable";
        if (!OpenDataDialogs.confirm(
                ownerWindow(),
                "Confirm " + action,
                action + " selected plugin" + pluralSuffix(pluginIds) + "?",
                selectionSummary(pluginIds))) {
            return;
        }
        runAdministrationTask(
                (enabled ? "Enabling" : "Disabling") + " selected plugin" + pluralSuffix(pluginIds) + "...",
                () -> pluginAdministration.setEnabled(pluginIds, enabled),
                completed -> {
                    LOGGER.log(Level.INFO, "{0}d plugin(s): {1}",
                            new Object[]{action, completed});
                    refreshPluginTable();
                },
                "Unable to " + action.toLowerCase() + " selected plugin"
                + pluralSuffix(pluginIds));
    }

    /**
     * Single selected plugin id or warn.
     *
     * @return result of single selected plugin id or warn
     */
    private String singleSelectedPluginIdOrWarn() {
        var pluginIds = selectedPluginIds();
        if (pluginIds.isEmpty()) {
            OpenDataDialogs.warning(
                    ownerWindow(),
                    "No plugin selected",
                    "Select one plugin using the Selected checkbox.");
            return null;
        }
        if (pluginIds.size() > 1) {
            OpenDataDialogs.warning(
                    ownerWindow(),
                    "Select one plugin",
                    "Plugin Detail can display one plugin at a time.");
            return null;
        }
        return pluginIds.get(0);
    }

    /**
     * Selected plugin ids.
     *
     * @return result of selected plugin ids
     */
    private List<String> selectedPluginIds() {
        return pluginTable.getItems().stream()
                .filter(PluginRow::isSelected)
                .map(row -> row.pluginIdProperty().get())
                .toList();
    }

    /**
     * Selected plugin ids or warn.
     *
     * @return result of selected plugin ids or warn
     */
    private List<String> selectedPluginIdsOrWarn() {
        var pluginIds = selectedPluginIds();
        if (pluginIds.isEmpty()) {
            OpenDataDialogs.warning(
                    ownerWindow(),
                    "No plugin selected",
                    "Select one or more plugins using the Selected checkbox.");
        }
        return pluginIds;
    }

    /**
     * Runs an administration operation on a background worker.
     *
     * @param <T> operation result type
     * @param workingState input working state
     * @param operation input operation
     * @param onSucceeded input on succeeded
     * @param failureState input failure state
     */
    private <T> void runAdministrationTask(
            String workingState,
            Callable<T> operation,
            Consumer<T> onSucceeded,
            String failureState) {
        Objects.requireNonNull(operation, "operation");
        Objects.requireNonNull(onSucceeded, "onSucceeded");

        if (pluginLoadTask != null && pluginLoadTask.isRunning()) {
            setState("Plugin details are still loading");
            return;
        }
        if (administrationTask != null && administrationTask.isRunning()) {
            setState("An administration operation is already running");
            return;
        }
        if (executionTask != null && executionTask.isRunning()) {
            setState("A plugin execution is already running");
            return;
        }
        if (informationTask != null && informationTask.isRunning()) {
            setState("An information operation is already running");
            return;
        }

        setState(workingState);
        setMutatingActionsDisabled(true);
        setPluginTableDisabled(true);

        var task = new Task<T>() {
            /**
             * {@inheritDoc}
             *
             * @return result of call
             * @throws Exception if call fails
             */
            @Override
            protected T call() throws Exception {
                return operation.call();
            }
        };
        administrationTask = task;

        task.setOnSucceeded(event -> {
            if (task != administrationTask) {
                return;
            }
            administrationTask = null;
            setMutatingActionsDisabled(false);
            setPluginTableDisabled(false);
            onSucceeded.accept(task.getValue());
        });

        task.setOnFailed(event -> {
            if (task != administrationTask) {
                return;
            }
            administrationTask = null;
            var exception = task.getException();
            var message = rootCauseMessage(exception);
            LOGGER.log(Level.SEVERE, failureState + ": {0}", message);
            LOGGER.log(Level.FINE, "GUI plugin administration failure details.", exception);
            setMutatingActionsDisabled(false);
            setPluginTableDisabled(false);
            setState(failureState);
            OpenDataDialogs.error(ownerWindow(), failureState, message);
        });

        var worker = new Thread(task, "OpenData-GUI-PluginAdministration");
        worker.setDaemon(true);
        worker.start();
    }

    /**
     * Runs an information retrieval operation on a background worker.
     *
     * @param <T> operation result type
     * @param workingState input working state
     * @param operation input operation
     * @param onSucceeded input on succeeded
     * @param failureState input failure state
     */
    private <T> void runInformationTask(
            String workingState,
            Callable<T> operation,
            Consumer<T> onSucceeded,
            String failureState) {
        Objects.requireNonNull(operation, "operation");
        Objects.requireNonNull(onSucceeded, "onSucceeded");

        if (pluginLoadTask != null && pluginLoadTask.isRunning()) {
            setState("Plugin details are still loading");
            return;
        }
        if (informationTask != null && informationTask.isRunning()) {
            setState("An information operation is already running");
            return;
        }
        if (administrationTask != null && administrationTask.isRunning()) {
            setState("An administration operation is already running");
            return;
        }
        if (executionTask != null && executionTask.isRunning()) {
            setState("A plugin execution is already running");
            return;
        }

        setState(workingState);
        var task = new Task<T>() {
            /**
             * {@inheritDoc}
             *
             * @return result of call
             * @throws Exception if call fails
             */
            @Override
            protected T call() throws Exception {
                return operation.call();
            }
        };
        informationTask = task;

        task.setOnSucceeded(event -> {
            if (task != informationTask) {
                return;
            }
            informationTask = null;
            onSucceeded.accept(task.getValue());
        });

        task.setOnFailed(event -> {
            if (task != informationTask) {
                return;
            }
            informationTask = null;
            var exception = task.getException();
            var message = rootCauseMessage(exception);
            LOGGER.log(Level.SEVERE, failureState + ": {0}", message);
            LOGGER.log(Level.FINE, "GUI information operation failure details.", exception);
            setState(failureState);
            OpenDataDialogs.error(ownerWindow(), failureState, message);
        });

        var worker = new Thread(task, "OpenData-GUI-Information");
        worker.setDaemon(true);
        worker.start();
    }

    /**
     * Updates mutating actions disabled.
     *
     * @param disabled input disabled
     */
    private void setMutatingActionsDisabled(boolean disabled) {
        setAdministrationActionsDisabled(disabled);
        executeMenuItem.setDisable(disabled);
        dryRunMenuItem.setDisable(disabled);
        executeButton.setDisable(disabled);
        dryRunButton.setDisable(disabled);
    }

    /**
     * Updates administration actions disabled.
     *
     * @param disabled input disabled
     */
    private void setAdministrationActionsDisabled(boolean disabled) {
        registerMenuItem.setDisable(disabled);
        registerFromFileMenuItem.setDisable(disabled);
        unregisterMenuItem.setDisable(disabled);
        enableMenuItem.setDisable(disabled);
        disableMenuItem.setDisable(disabled);
        registerButton.setDisable(disabled);
        unregisterButton.setDisable(disabled);
        enableButton.setDisable(disabled);
        disableButton.setDisable(disabled);
    }

    /**
     * Owner window.
     *
     * @return result of owner window
     */
    private Window ownerWindow() {
        return pluginTable.getScene() == null ? null : pluginTable.getScene().getWindow();
    }

}
