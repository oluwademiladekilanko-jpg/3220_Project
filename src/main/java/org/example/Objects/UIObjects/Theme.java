package org.example.Objects.UIObjects;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.stage.Stage;

import java.net.URL;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Small helpers shared by all screens. The colours themselves are in src/main/resources/dark.css. */
public final class Theme {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private Theme() {
    }

    /** URL of dark.css, or null if the file is missing. */
    public static String stylesheet() {
        URL url = Theme.class.getResource("/dark.css");
        return url == null ? null : url.toExternalForm();
    }

    public static Label title(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("title");
        return label;
    }

    public static Label sectionTitle(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("section-title");
        return label;
    }

    public static String format(LocalDateTime dateTime) {
        return dateTime == null ? "" : dateTime.format(FORMAT);
    }

    /** Shows a success message in green or an error in red. */
    public static void showMessage(Label label, String text, boolean success) {
        label.setText(text);
        label.setStyle(success ? "-fx-text-fill: #4caf50;" : "-fx-text-fill: #ff5252;");
    }

    /** Shows a neutral status message (e.g. "Saving..."). */
    public static void showStatus(Label label, String text) {
        label.setText(text);
        label.setStyle("-fx-text-fill: #ffffff;");
    }

    public static void info(Stage owner, String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        setUp(alert, owner, title);
        alert.showAndWait();
    }

    public static boolean confirm(Stage owner, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.YES, ButtonType.NO);
        setUp(alert, owner, "Please confirm");
        return alert.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    private static void setUp(Alert alert, Stage owner, String title) {
        alert.setTitle(title);
        alert.setHeaderText(null);
        if (owner != null) {
            alert.initOwner(owner);
        }
        String css = stylesheet();
        if (css != null) {
            alert.getDialogPane().getStylesheets().add(css);
        }
    }
}
