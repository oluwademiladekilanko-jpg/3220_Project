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
import org.example.Objects.Role;
import org.example.Objects.UIObjects.Theme;
import org.example.backend.Session;
import org.example.backend.service.AppContext;
import org.example.backend.service.SessionContext;

import java.util.Optional;

/** Login screen. The end of the email decides which home page opens (see README). */
public class LoginPage extends VBox {
    private Stage stage;
    private TextField emailField = new TextField();
    private PasswordField passwordField = new PasswordField();
    private Button loginButton = new Button("Login");
    private Label message = new Label();

    public LoginPage(Stage stage) {
        super(15);
        this.stage = stage;
        setAlignment(Pos.CENTER);
        setPadding(new Insets(20));

        emailField.setPromptText("Email");
        emailField.setPrefWidth(250);
        passwordField.setPromptText("Password");
        passwordField.setPrefWidth(250);

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.setAlignment(Pos.CENTER);
        form.add(new Label("Email:"), 0, 0);
        form.add(emailField, 1, 0);
        form.add(new Label("Password:"), 0, 1);
        form.add(passwordField, 1, 1);

        Button signupButton = new Button("Sign up");
        loginButton.setPrefWidth(100);
        signupButton.setPrefWidth(100);

        HBox buttons = new HBox(10);
        buttons.getChildren().addAll(loginButton, signupButton);
        buttons.setAlignment(Pos.CENTER);

        Label note = new Label("Doctors log in with an @doctor.ca email and receptionists with an @clinic.ca email.");
        note.setStyle("-fx-font-size: 11px; -fx-text-fill: #aaaaaa;");

        loginButton.setOnAction(e -> login());
        passwordField.setOnAction(e -> login());
        signupButton.setOnAction(e -> stage.getScene().setRoot(new SignupPage(stage)));

        getChildren().addAll(Theme.title("Clinic Appointment Booking System"),
                new Label("Please log in to continue."), form, buttons, message, note);
    }

    private void login() {
        String email = emailField.getText();
        String password = passwordField.getText();

        if (email.trim().isEmpty() || password.isEmpty()) {
            Theme.showMessage(message, "Please enter your email and password.", false);
            return;
        }

        Theme.showStatus(message, "Logging in...");
        loginButton.setDisable(true);

        // Checking the password is slow (hashing), so it is done on a separate thread.
        // Platform.runLater is used to go back to the JavaFX thread to update the screen.
        new Thread(() -> {
            Optional<SessionContext> result = AppContext.get().auth().login(email, password);
            Platform.runLater(() -> {
                loginButton.setDisable(false);
                if (!result.isPresent()) {
                    Theme.showMessage(message, "Incorrect email or password.", false);
                    passwordField.clear();
                } else {
                    openHomePage(result.get());
                }
            });
        }).start();
    }

    private void openHomePage(SessionContext user) {
        Session.id = user.getUserId();
        Session.role = user.getRole().getTableName();

        if (user.getRole() == Role.DOCTOR) {
            stage.getScene().setRoot(new DoctorPageHome(stage));
        } else if (user.getRole() == Role.RECEPTIONIST) {
            stage.getScene().setRoot(new ReceptionistPageHome(stage));
        } else {
            stage.getScene().setRoot(new PatientPageHome(stage));
        }
    }
}
