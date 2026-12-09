/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.gui;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import javafx.stage.DirectoryChooser;
import java.util.List;
import java.util.Objects;
import java.util.logging.Logger;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCombination;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

/**
 * Phase-two Configuration Management window. Loads read-only snapshots on
 * background tasks. Configuration-writing actions remain unavailable until
 * the shared ADR-0070 services are implemented.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
public final class ConfigurationManagementController {

    private static final Logger LOGGER = Logger.getLogger(ConfigurationManagementController.class.getName());
    private ConfigurationManagementGateway gateway;
    private Stage stage;
    private Task<ConfigurationManagementSnapshot> loadTask;
    private Task<Path> exportTask;

    @FXML private TreeView<ConfigurationManagementSnapshot.Section> navigation;
    @FXML private TableView<ConfigurationManagementSnapshot.Row> properties;
    @FXML private TableColumn<ConfigurationManagementSnapshot.Row, String> propertyColumn;
    @FXML private TableColumn<ConfigurationManagementSnapshot.Row, String> currentColumn;
    @FXML private TableColumn<ConfigurationManagementSnapshot.Row, String> defaultColumn;
    @FXML private TableColumn<ConfigurationManagementSnapshot.Row, String> typeColumn;
    @FXML private TableColumn<ConfigurationManagementSnapshot.Row, String> statusColumn;
    @FXML private Label scopeLabel;
    @FXML private Label sourceLabel;
    @FXML private Label descriptionLabel;
    @FXML private Label stateLabel;
    @FXML private Label countLabel;
    @FXML private MenuItem checkMenu;
    @FXML private Button checkButton;
    @FXML private MenuItem closeMenu;
    @FXML private MenuItem exportMenu;
    @FXML private Button exportButton;

    /**
     * Opens the shared Settings window, owned by the main window.
     *
     * @param owner main window
     * @param gateway read-only configuration gateway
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
            if (controller.exportTask != null) {
                event.consume();
            }
        });
        window.setOnHidden(event -> controller.cancelLoad());
        controller.onCheck();
        window.showAndWait();
    }

    /** Configures the read-only table, navigation and accelerators. */
    @FXML
    private void initialize() {
        propertyColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().property()));
        currentColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().current()));
        defaultColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().defaultValue()));
        typeColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().type()));
        statusColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().status()));
        properties.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        properties.setEditable(false);
        navigation.setShowRoot(false);
        navigation.getSelectionModel().selectedItemProperty().addListener((observable, previous, selected) ->
                showSection(selected == null ? null : selected.getValue()));
        properties.getSelectionModel().selectedItemProperty().addListener((observable, previous, selected) ->
                descriptionLabel.setText(selected == null ? "Select a property to see its description."
                        : selected.description().isBlank() ? "No release description available." : selected.description()));
        checkMenu.setAccelerator(KeyCombination.keyCombination("F5"));
        closeMenu.setAccelerator(KeyCombination.keyCombination("Shortcut+W"));
        checkButton.disableProperty().bind(checkMenu.disableProperty());
        exportButton.disableProperty().bind(exportMenu.disableProperty());
        exportMenu.disableProperty().bind(checkMenu.disableProperty());
        exportMenu.setAccelerator(KeyCombination.keyCombination("Shortcut+E"));
    }

    /** Reloads the installed/default snapshot without making configuration changes. */
    @FXML
    private void onCheck() {
        if (loadTask != null || exportTask != null) {
            return;
        }
        checkMenu.setDisable(true);
        stateLabel.setText("Checking installed properties…");
        var task = new Task<ConfigurationManagementSnapshot>() {
            @Override
            protected ConfigurationManagementSnapshot call() {
                return gateway.load();
            }
        };
        loadTask = task;
        task.setOnSucceeded(event -> {
            if (task == loadTask) {
                loadTask = null;
                installSnapshot(task.getValue());
                stateLabel.setText("Ready — comparison and release export available");
                checkMenu.setDisable(false);
            }
        });
        task.setOnFailed(event -> {
            if (task == loadTask) {
                loadTask = null;
                checkMenu.setDisable(false);
                stateLabel.setText("Check failed — displayed values may be stale");
                // Do not log raw configuration or exception messages at this GUI boundary.
                LOGGER.warning("Configuration snapshot failed: " + task.getException().getClass().getSimpleName());
                OpenDataDialogs.error(stage, "Unable to check configuration",
                        "Check the database connection and installed configuration, then try Check again.");
            }
        });
        var worker = new Thread(task, "OpenData-GUI-Configuration");
        worker.setDaemon(true);
        worker.start();
    }

    private void installSnapshot(ConfigurationManagementSnapshot snapshot) {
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
        navigation.getSelectionModel().select(selected == null ? root.getChildren().getFirst() : selected);
    }

    private void showSection(ConfigurationManagementSnapshot.Section section) {
        properties.getItems().setAll(section == null ? List.of() : section.rows());
        scopeLabel.setText(section == null ? "Configuration" : section.name());
        sourceLabel.setText(section == null ? "" : section.source());
        if (section == null) {
            countLabel.setText("");
        } else {
            var missing = section.rows().stream().filter(row -> row.status().equals("Catalogue only")).count();
            var customised = section.rows().stream().filter(row -> row.status().equals("Customised")).count();
            countLabel.setText(section.rows().size() + " properties • " + customised
                    + " customised • " + missing + " catalogue only");
        }
        descriptionLabel.setText("Select a property to see its description.");
    }

    /** Exports release defaults to a new timestamped child of a selected folder. */
    @FXML
    private void onExportDefaults() {
        if (loadTask != null || exportTask != null) {
            return;
        }
        var chooser = new DirectoryChooser();
        chooser.setTitle("Select parent folder for release defaults");
        var folder = chooser.showDialog(stage);
        if (folder == null) {
            return;
        }
        var name = "opendata-defaults-" + Instant.now().toEpochMilli();
        var target = folder.toPath().resolve(name);
        checkMenu.setDisable(true);
        stateLabel.setText("Exporting packaged release defaults…");
        var task = new Task<Path>() {
            @Override
            protected Path call() throws IOException {
                return gateway.exportDefaults(target);
            }
        };
        exportTask = task;
        task.setOnSucceeded(event -> {
            exportTask = null;
            checkMenu.setDisable(false);
            stateLabel.setText("Release defaults exported");
            OpenDataDialogs.information(stage, "Release defaults exported", task.getValue().toString());
        });
        task.setOnFailed(event -> {
            exportTask = null;
            checkMenu.setDisable(false);
            stateLabel.setText("Export failed");
            LOGGER.warning("Release defaults export failed: " + task.getException().getClass().getSimpleName());
            OpenDataDialogs.error(stage, "Unable to export release defaults",
                    "Check the destination permissions and packaged defaults.");
        });
        var worker = new Thread(task, "OpenData-GUI-DefaultsExport");
        worker.setDaemon(true);
        worker.start();
    }

    /** Closes the management window unless an export is in progress. */
    @FXML
    private void onClose() {
        if (exportTask == null) {
            stage.close();
        }
    }

    private void cancelLoad() {
        if (loadTask != null) {
            loadTask.cancel();
            loadTask = null;
        }
    }
}
