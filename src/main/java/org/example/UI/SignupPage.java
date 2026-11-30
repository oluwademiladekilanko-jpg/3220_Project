package org.example.UI;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.example.Objects.UIObjects.Theme;
import org.example.backend.service.AppContext;

/** Patient registration screen. Doctors are registered by the receptionist instead. */
public class SignupPage extends VBox {
    private Stage stage;
    private TextField nameField = new TextField();
    private TextField emailField = new TextField();
    private PasswordField passwordField = new PasswordField();
    private TextField phoneField = new TextField();
    private TextField illnessField = new TextField();
    private TextField symptomsField = new TextField();
    private Button registerButton = new Button("Register");
    private Label message = new Label();

    public SignupPage(Stage stage) {
        super(15);
        this.stage = stage;
        setAlignment(Pos.CENTER);
        setPadding(new Insets(20));

        nameField.setPrefWidth(250);
        symptomsField.setPromptText("optional");

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.setAlignment(Pos.CENTER);
        form.add(new Label("Full name:"), 0, 0);
        form.add(nameField, 1, 0);
        form.add(new Label("Email:"), 0, 1);
        form.add(emailField, 1, 1);
        form.add(new Label("Password:"), 0, 2);
        form.add(passwordField, 1, 2);
        form.add(new Label("Phone:"), 0, 3);
        form.add(phoneField, 1, 3);
        form.add(new Label("Reason for visit:"), 0, 4);
        form.add(illnessField, 1, 4);
        form.add(new Label("Symptoms:"), 0, 5);
        form.add(symptomsField, 1, 5);

        Button backButton = new Button("Back to login");
        registerButton.setOnAction(e -> register());
        backButton.setOnAction(e -> stage.getScene().setRoot(new LoginPage(stage)));

        HBox buttons = new HBox(10);
        buttons.getChildren().addAll(registerButton, backButton);
        buttons.setAlignment(Pos.CENTER);

        getChildren().addAll(Theme.title("Patient Registration"), form, buttons, message);
    }

    private void register() {
        String name = nameField.getText();
        String email = emailField.getText();
        String password = passwordField.getText();
        String phone = phoneField.getText();
        String illness = illnessField.getText();
        String symptoms = symptomsField.getText();

        registerButton.setDisable(true);
        Theme.showStatus(message, "Creating account...");

        new Thread(() -> {
            String result = AppContext.get().signup().signupPatient(name, email, password, phone, illness, symptoms);
            Platform.runLater(() -> {
                registerButton.setDisable(false);
                if (result.equals("success")) {
                    Theme.info(stage, "Account created", "Your account was created. You can now log in.");
                    stage.getScene().setRoot(new LoginPage(stage));
                } else {
                    Theme.showMessage(message, "Error: " + result, false);
                }
            });
        }).start();
    }
}
