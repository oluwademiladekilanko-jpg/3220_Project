package org.example.Objects.UIObjects;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.example.UI.LoginPage;
import org.example.backend.Session;

/**
 * Base screen used by the patient, doctor and receptionist pages.
 * It has a top bar (title + Log out button) and a TabPane in the middle.
 */
public class GlobalPageStandard extends BorderPane {
    protected Stage stage;
    private TabPane tabs = new TabPane();

    public GlobalPageStandard(Stage primaryStage, String role) {
        stage = primaryStage;

        // "patient" -> "Patient"
        String roleTitle = role.substring(0, 1).toUpperCase() + role.substring(1);

        Label title = Theme.title("Clinic Appointment System - " + roleTitle);

        Button logoutButton = new Button("Log out");
        logoutButton.setOnAction(e -> signOut());

        // empty region that pushes the logout button to the right
        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);

        HBox topBar = new HBox(10);
        topBar.getChildren().addAll(title, space, logoutButton);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(10, 15, 10, 15));
        topBar.getStyleClass().add("top-bar");

        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        setTop(topBar);
        setCenter(tabs);
    }

    /** Adds a tab to the page and returns it. */
    protected Tab addTab(String name, Node content) {
        Tab tab = new Tab(name, content);
        tabs.getTabs().add(tab);
        return tab;
    }

    /** Makes an empty VBox with padding to hold the content of one tab. */
    protected VBox makeTabBox() {
        VBox box = new VBox(10);
        box.setPadding(new Insets(15));
        return box;
    }

    protected boolean confirm(String message) {
        return Theme.confirm(stage, message);
    }

    protected void info(String title, String message) {
        Theme.info(stage, title, message);
    }

    protected void signOut() {
        Session.id = 0;
        Session.role = null;
        stage.getScene().setRoot(new LoginPage(stage));
    }
}
