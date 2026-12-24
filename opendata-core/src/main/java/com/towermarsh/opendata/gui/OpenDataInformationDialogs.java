/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.gui;

import com.towermarsh.opendata.app.ApplicationInfo;
import java.util.List;
import java.util.Objects;
import java.util.StringJoiner;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.stage.Modality;
import javafx.stage.Window;

/**
 * Custom JavaFX information dialogs used by the OpenData desktop interface.
 *
 * <p>
 * The dialogs are deliberately read-only. Configuration loading, file I/O and
 * database access happen outside this class on controller-owned JavaFX
 * tasks.</p>
 *
 * @author Terry Curran
 * @since 3.0.0
 * @version 4.6.0
 */
final class OpenDataInformationDialogs {

    /**
     * Classpath stylesheet shared by information dialogs.
     */
    private static final String STYLESHEET = "opendata-light.css";
    /**
     * Application splash image resource used in the About dialog.
     */
    private static final String SPLASH_IMAGE = "opendata-splash.png";
    /**
     * Shared dialog close button definition.
     */
    private static final ButtonType CLOSE = new ButtonType(
            "Close", ButtonBar.ButtonData.OK_DONE);

    //
    /**
     * Preferred width of the information table.
     */
    private static final int TABLE_WIDTH = 920;
    /**
     * Preferred height of the information table.
     */
    private static final int TABLE_HEIGHT = 560;
    /**
     * Preferred width of the property-name column.
     */
    private static final int COLUMN_PREFERRED_WIDTH = 300;
    /**
     * Minimum supported information column width.
     */
    private static final int COLUMN_MIN_WIDTH = 190;
    /**
     * Preferred width of the property-value column.
     */
    private static final int VALUE_COLUMN_PREFERED_WIDTH = 600;
    /**
     * Preferred information dialog width.
     */
    private static final int DIALOG_WIDTH = 960;
    /**
     * Preferred information dialog height.
     */
    private static final int DIALOG_HEIGHT = 600;
    /**
     * Requested width of the dialog image.
     */
    private static final int IMAGE_WIDTH = 760;
    /**
     * Requested height of the dialog image.
     */
    private static final int IMAGE_HEIGHT = 240;

    /**
     * Show properties.
     *
     * @param owner input owner
     * @param title input title
     * @param header input header
     * @param entries input entries
     */
    static void showProperties(
            Window owner,
            String title,
            String header,
            List<ConfigurationDisplayEntry> entries) {
        Objects.requireNonNull(entries, "entries");
        var dialog = createDialog(owner, title, ButtonType.OK);
        dialog.setHeaderText(header);

        var table = new TableView<ConfigurationDisplayEntry>();
        table.setEditable(false);
        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPrefSize(TABLE_WIDTH, TABLE_HEIGHT);
        table.setPlaceholder(new Label("No values are available."));

        var propertyColumn = new TableColumn<ConfigurationDisplayEntry, String>("Property");
        propertyColumn.setCellValueFactory(data
                -> new ReadOnlyStringWrapper(data.getValue().property()));
        propertyColumn.setPrefWidth(COLUMN_PREFERRED_WIDTH);
        propertyColumn.setMinWidth(COLUMN_MIN_WIDTH);

        var valueColumn = new TableColumn<ConfigurationDisplayEntry, String>("Value");
        valueColumn.setCellValueFactory(data
                -> new ReadOnlyStringWrapper(data.getValue().value()));
        valueColumn.setPrefWidth(VALUE_COLUMN_PREFERED_WIDTH);
        valueColumn.setCellFactory(column -> wrappingCell(column));

        table.getColumns().addAll(List.of(propertyColumn, valueColumn));
        table.getItems().setAll(entries);
        dialog.getDialogPane().setContent(table);
        dialog.getDialogPane().setPrefSize(DIALOG_WIDTH, DIALOG_HEIGHT);
        dialog.showAndWait();
    }

    /**
     * Show log.
     *
     * @param owner input owner
     * @param snapshot input snapshot
     */
    static void showLog(Window owner, LogSnapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        showText(
                owner,
                "OpenData Log",
                snapshot.file().toString(),
                snapshot.content(),
                false,
                true);
    }

    /**
     * Show help.
     *
     * @param owner input owner
     */
    static void showHelp(Window owner) {
        showText(
                owner,
                "OpenData Help",
                "OpenData Processing Framework",
                OpenDataHelpContent.load(),
                true,
                false);
    }

    /**
     * Show about.
     *
     * @param owner input owner
     * @param information input information
     */
    static void showAbout(Window owner, ApplicationInfo information) {
        Objects.requireNonNull(information, "information");
        var dialog = createDialog(owner, "About OpenData", ButtonType.OK);
        dialog.setHeaderText(null);

        var content = new VBox(12);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(8, 18, 12, 18));

        var image = loadSplashImage();
        if (image != null) {
            var imageView = new ImageView(image);
            imageView.setPreserveRatio(true);
            imageView.setSmooth(true);
            imageView.setFitWidth(IMAGE_WIDTH);
            imageView.setFitHeight(IMAGE_HEIGHT);
            content.getChildren().add(imageView);
        }

        var product = new Label(
                information.productName() + "  Version " + information.version());
        product.getStyleClass().add("about-product-title");

        var slogan = new Label(information.slogan());
        slogan.getStyleClass().add("about-slogan");

        var description = new Label(String.join(System.lineSeparator(),
                information.description(),
                "Licensed under the " + information.licence() + ".",
                information.copyright()));
        description.setWrapText(true);
        description.setMaxWidth(Double.MAX_VALUE);

        var details = new GridPane();
        details.getStyleClass().add("about-details");
        details.setMaxWidth(Double.MAX_VALUE);
        var copyText = new StringJoiner(System.lineSeparator());
        int row = 0;
        for (var entry : information.diagnosticDetails().entrySet()) {
            var name = new Label(entry.getKey() + ":");
            name.getStyleClass().add("about-detail-name");
            var value = new Label(entry.getValue());
            value.setWrapText(true);
            value.setMinWidth(0);
            value.setMaxWidth(Double.MAX_VALUE);
            GridPane.setValignment(name, VPos.TOP);
            GridPane.setValignment(value, VPos.TOP);
            GridPane.setHgrow(value, Priority.ALWAYS);
            details.addRow(row++, name, value);
            copyText.add(entry.getKey() + ": " + entry.getValue());
        }

        var copyDetails = new ButtonType("Copy Details", ButtonBar.ButtonData.OTHER);
        dialog.getDialogPane().getButtonTypes().add(copyDetails);
        dialog.getDialogPane().lookupButton(copyDetails)
                .addEventFilter(ActionEvent.ACTION, event -> {
                    var clipboard = new ClipboardContent();
                    clipboard.putString(copyText.toString());
                    Clipboard.getSystemClipboard().setContent(clipboard);
                    event.consume();
                });

        content.getChildren().addAll(product, slogan, description, details);
        var scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        dialog.getDialogPane().setContent(scroll);
        dialog.getDialogPane().setPrefSize(840, 720);
        dialog.showAndWait();
    }

    /**
     * Show text.
     *
     * @param owner input owner
     * @param title input title
     * @param header input header
     * @param content input content
     * @param wrapText input wrap text
     * @param logStyle input log style
     */
    private static void showText(
            Window owner,
            String title,
            String header,
            String content,
            boolean wrapText,
            boolean logStyle) {
        var dialog = createDialog(owner, title, CLOSE);
        dialog.setHeaderText(header);

        var textArea = new TextArea(Objects.requireNonNullElse(content, ""));
        textArea.setEditable(false);
        textArea.setWrapText(wrapText);
        textArea.setPrefColumnCount(110);
        textArea.setPrefRowCount(32);
        textArea.setFocusTraversable(true);
        if (logStyle) {
            textArea.getStyleClass().add("log-viewer");
        }

        dialog.getDialogPane().setContent(textArea);
        dialog.getDialogPane().setPrefSize(980, 680);
        dialog.showAndWait();
    }

    /**
     * Creates dialog.
     *
     * @param owner input owner
     * @param title input title
     * @param buttonType input button type
     * @return result of create dialog
     */
    private static Dialog<ButtonType> createDialog(
            Window owner,
            String title,
            ButtonType buttonType) {
        var dialog = new Dialog<ButtonType>();
        dialog.setTitle(title);
        if (owner != null) {
            dialog.initOwner(owner);
            dialog.initModality(Modality.WINDOW_MODAL);
        } else {
            dialog.initModality(Modality.APPLICATION_MODAL);
        }
        dialog.setResizable(true);
        dialog.getDialogPane().getButtonTypes().add(buttonType);
        var stylesheet = OpenDataInformationDialogs.class.getResource(STYLESHEET);
        if (stylesheet != null) {
            dialog.getDialogPane().getStylesheets().add(stylesheet.toExternalForm());
        }
        return dialog;
    }

    /**
     * Wrapping cell.
     *
     * @param column input column
     * @return result of wrapping cell
     */
    private static TableCell<ConfigurationDisplayEntry, String> wrappingCell(
            TableColumn<ConfigurationDisplayEntry, String> column) {
        return new TableCell<>() {
            /**
             * Wrapping text node bound to the cell item and column width.
             */
            private final Text text = new Text();

            {
                text.wrappingWidthProperty().bind(column.widthProperty().subtract(18));
                text.textProperty().bind(itemProperty());
            }

            /**
             * {@inheritDoc}
             *
             * @param item input item
             * @param empty input empty
             */
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || item == null ? null : text);
                setText(null);
            }
        };
    }

    /**
     * Returns load splash image.
     *
     * @return result of load splash image
     */
    private static Image loadSplashImage() {
        try (var input = OpenDataInformationDialogs.class
                .getResourceAsStream(SPLASH_IMAGE)) {
            return input == null ? null : new Image(input);
        } catch (Exception exception) {
            return null;
        }
    }

    /**
     * Creates a open data information dialogs instance.
     */
    private OpenDataInformationDialogs() {
    }
}
