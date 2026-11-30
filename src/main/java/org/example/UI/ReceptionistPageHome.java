package org.example.UI;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Tab;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.example.Objects.Appointment;
import org.example.Objects.Doctor;
import org.example.Objects.TimeSlot;
import org.example.Objects.UIObjects.GlobalPageStandard;
import org.example.Objects.UIObjects.Theme;
import org.example.backend.Session;
import org.example.backend.service.AppContext;
import org.example.backend.service.AppointmentService;
import org.example.backend.service.SessionContext;
import org.example.backend.service.SignupService;
import org.example.backend.service.SlotRules;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Receptionist home page with 3 tabs: All Appointments, Doctor Availability and Register User. */
public class ReceptionistPageHome extends GlobalPageStandard {
    private AppointmentService service = AppContext.get().appointments();
    private SignupService signup = AppContext.get().signup();

    // All Appointments tab
    private TableView<Appointment> appointmentTable = new TableView<>();
    private Label appointmentMessage = new Label();

    // Doctor Availability tab
    private ComboBox<String> doctorBox = new ComboBox<>();
    private List<Doctor> doctors = new ArrayList<>(); // same order as the names shown in doctorBox
    private DatePicker datePicker = new DatePicker();
    private ComboBox<LocalTime> timeBox = new ComboBox<>();
    private TableView<TimeSlot> slotTable = new TableView<>();
    private Label slotMessage = new Label();

    // Register User tab
    private ComboBox<String> typeBox = new ComboBox<>();
    private TextField nameField = new TextField();
    private TextField emailField = new TextField();
    private PasswordField passwordField = new PasswordField();
    private TextField phoneField = new TextField();
    private Label extraLabel1 = new Label();
    private TextField extraField1 = new TextField();
    private Label extraLabel2 = new Label();
    private TextField extraField2 = new TextField();
    private Label registerMessage = new Label();

    public ReceptionistPageHome(Stage stage) {
        super(stage, "receptionist");

        Tab appointmentsTab = addTab("All Appointments", makeAppointmentsTab());
        Tab availabilityTab = addTab("Doctor Availability", makeAvailabilityTab());
        addTab("Register User", makeRegisterTab());

        appointmentsTab.setOnSelectionChanged(e -> {
            if (appointmentsTab.isSelected()) loadAppointments();
        });
        availabilityTab.setOnSelectionChanged(e -> {
            if (availabilityTab.isSelected()) loadDoctors();
        });

        loadAppointments();
    }

    // ===================== All Appointments =====================

    private VBox makeAppointmentsTab() {
        TableColumn<Appointment, String> dateCol = new TableColumn<>("Date / Time");
        dateCol.setCellValueFactory(cell -> new SimpleStringProperty(Theme.format(cell.getValue().getDate())));
        dateCol.setPrefWidth(150);

        TableColumn<Appointment, String> patientCol = new TableColumn<>("Patient");
        patientCol.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getPatient().getName()));
        patientCol.setPrefWidth(160);

        TableColumn<Appointment, String> doctorCol = new TableColumn<>("Doctor");
        doctorCol.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getDoctor().getName()));
        doctorCol.setPrefWidth(160);

        TableColumn<Appointment, String> fieldCol = new TableColumn<>("Specialty");
        fieldCol.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getDoctor().getField()));
        fieldCol.setPrefWidth(140);

        TableColumn<Appointment, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(cell -> new SimpleStringProperty(getStatus(cell.getValue())));
        statusCol.setPrefWidth(100);

        appointmentTable.getColumns().add(dateCol);
        appointmentTable.getColumns().add(patientCol);
        appointmentTable.getColumns().add(doctorCol);
        appointmentTable.getColumns().add(fieldCol);
        appointmentTable.getColumns().add(statusCol);
        appointmentTable.setPlaceholder(new Label("No appointments have been booked yet."));
        VBox.setVgrow(appointmentTable, Priority.ALWAYS);

        Button cancelButton = new Button("Cancel Selected Appointment");
        Button refreshButton = new Button("Refresh");
        cancelButton.setOnAction(e -> cancelSelected());
        refreshButton.setOnAction(e -> loadAppointments());

        HBox buttons = new HBox(10);
        buttons.getChildren().addAll(cancelButton, refreshButton);

        VBox box = makeTabBox();
        box.getChildren().addAll(Theme.sectionTitle("All appointments in the clinic"), appointmentTable, buttons, appointmentMessage);
        return box;
    }

    private String getStatus(Appointment a) {
        if (a.getDate().isAfter(service.now())) {
            return "Upcoming";
        }
        return "Past";
    }

    private void loadAppointments() {
        new Thread(() -> {
            List<Appointment> list = service.allAppointments();
            Platform.runLater(() -> appointmentTable.getItems().setAll(list));
        }).start();
    }

    /** The receptionist can cancel (override) any booking. */
    private void cancelSelected() {
        Appointment selected = appointmentTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            Theme.showMessage(appointmentMessage, "Please select an appointment first.", false);
            return;
        }
        if (!confirm("Cancel " + selected.getPatient().getName() + "'s appointment on "
                + Theme.format(selected.getDate()) + "?")) {
            return;
        }

        SessionContext user = Session.current();
        new Thread(() -> {
            boolean cancelled = service.cancel(selected.getId(), user);
            Platform.runLater(() -> {
                if (cancelled) {
                    Theme.showMessage(appointmentMessage, "Appointment cancelled.", true);
                } else {
                    Theme.showMessage(appointmentMessage, "The appointment could not be cancelled.", false);
                }
                loadAppointments();
            });
        }).start();
    }

    // ===================== Doctor Availability =====================

    private VBox makeAvailabilityTab() {
        doctorBox.setPromptText("Choose a doctor");
        doctorBox.setPrefWidth(250);
        doctorBox.setOnAction(e -> loadSlots());

        datePicker.setPromptText("Date");
        datePicker.setEditable(false);

        timeBox.getItems().addAll(SlotRules.dayStartTimes()); // 08:00, 08:30 ... 15:30
        timeBox.setPromptText("Time");

        Button addSlotButton = new Button("Add Slot");
        Button addDayButton = new Button("Add Full Day");
        Button removeButton = new Button("Remove Selected Slot");
        addSlotButton.setOnAction(e -> addSlot());
        addDayButton.setOnAction(e -> addDay());
        removeButton.setOnAction(e -> removeSelected());

        TableColumn<TimeSlot, String> timeCol = new TableColumn<>("Time slot");
        timeCol.setCellValueFactory(cell -> new SimpleStringProperty(Theme.format(cell.getValue().getStart())));
        timeCol.setPrefWidth(200);

        TableColumn<TimeSlot, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(cell -> {
            if (cell.getValue().isBooked()) {
                return new SimpleStringProperty("Booked");
            }
            return new SimpleStringProperty("Open");
        });
        statusCol.setPrefWidth(120);

        slotTable.getColumns().add(timeCol);
        slotTable.getColumns().add(statusCol);
        slotTable.setPlaceholder(new Label("No time slots for this doctor."));
        VBox.setVgrow(slotTable, Priority.ALWAYS);

        HBox doctorRow = new HBox(10);
        doctorRow.getChildren().addAll(new Label("Doctor:"), doctorBox);

        HBox addRow = new HBox(10);
        addRow.getChildren().addAll(new Label("Date:"), datePicker, new Label("Time:"), timeBox, addSlotButton, addDayButton);

        VBox box = makeTabBox();
        box.getChildren().addAll(doctorRow, addRow,
                new Label("Slots are 30 minutes, Monday to Friday, 8:00 to 16:00."),
                slotTable, removeButton, slotMessage);
        return box;
    }

    /** Returns the doctor picked in the combo box, or null if none is picked. */
    private Doctor getSelectedDoctor() {
        int index = doctorBox.getSelectionModel().getSelectedIndex();
        if (index < 0 || index >= doctors.size()) {
            return null;
        }
        return doctors.get(index);
    }

    private void loadDoctors() {
        new Thread(() -> {
            List<Doctor> list = service.doctors(null);
            Platform.runLater(() -> {
                doctors.clear();
                doctors.addAll(list);
                doctorBox.getItems().clear();
                for (Doctor d : doctors) {
                    doctorBox.getItems().add(d.getName() + " (" + d.getField() + ")");
                }
                slotTable.getItems().clear();
            });
        }).start();
    }

    private void loadSlots() {
        Doctor doctor = getSelectedDoctor();
        if (doctor == null) {
            return;
        }

        new Thread(() -> {
            List<TimeSlot> list = service.allSlots(doctor.getId());
            Platform.runLater(() -> slotTable.getItems().setAll(list));
        }).start();
    }

    private void addSlot() {
        Doctor doctor = getSelectedDoctor();
        LocalDate date = datePicker.getValue();
        LocalTime time = timeBox.getValue();

        if (doctor == null || date == null || time == null) {
            Theme.showMessage(slotMessage, "Please choose a doctor, a date and a time.", false);
            return;
        }

        LocalDateTime slot = LocalDateTime.of(date, time);
        if (!slot.isAfter(service.now())) {
            Theme.showMessage(slotMessage, "Please choose a time in the future.", false);
            return;
        }
        if (!SlotRules.isValid(slot)) {
            Theme.showMessage(slotMessage, "The clinic is open Monday to Friday, 8:00 to 16:00.", false);
            return;
        }

        SessionContext user = Session.current();
        new Thread(() -> {
            boolean added = service.addSlot(user, doctor.getId(), slot);
            Platform.runLater(() -> {
                if (added) {
                    Theme.showMessage(slotMessage, "Slot added: " + Theme.format(slot), true);
                } else {
                    Theme.showMessage(slotMessage, "The slot could not be added.", false);
                }
                loadSlots();
            });
        }).start();
    }

    private void addDay() {
        Doctor doctor = getSelectedDoctor();
        LocalDate date = datePicker.getValue();

        if (doctor == null || date == null) {
            Theme.showMessage(slotMessage, "Please choose a doctor and a date.", false);
            return;
        }

        SessionContext user = Session.current();
        new Thread(() -> {
            int count = service.addDay(user, doctor.getId(), date);
            Platform.runLater(() -> {
                if (count > 0) {
                    Theme.showMessage(slotMessage, count + " slots added on " + date + ".", true);
                } else if (count == 0) {
                    Theme.showMessage(slotMessage, "No slots could be added on " + date + " (weekend or already past).", false);
                } else {
                    Theme.showMessage(slotMessage, "You are not allowed to change availability.", false);
                }
                loadSlots();
            });
        }).start();
    }

    private void removeSelected() {
        Doctor doctor = getSelectedDoctor();
        TimeSlot selected = slotTable.getSelectionModel().getSelectedItem();

        if (doctor == null || selected == null) {
            Theme.showMessage(slotMessage, "Please select a slot first.", false);
            return;
        }
        if (selected.isBooked()) {
            Theme.showMessage(slotMessage, "This slot is booked. Cancel the appointment first.", false);
            return;
        }
        if (!confirm("Remove the slot on " + Theme.format(selected.getStart()) + "?")) {
            return;
        }

        SessionContext user = Session.current();
        new Thread(() -> {
            boolean removed = service.removeSlot(user, doctor.getId(), selected.getStart());
            Platform.runLater(() -> {
                if (removed) {
                    Theme.showMessage(slotMessage, "Slot removed.", true);
                } else {
                    Theme.showMessage(slotMessage, "You are not allowed to change availability.", false);
                }
                loadSlots();
            });
        }).start();
    }

    // ===================== Register User =====================

    private VBox makeRegisterTab() {
        typeBox.getItems().addAll("Patient", "Doctor");
        typeBox.setValue("Patient");
        typeBox.setOnAction(e -> updateExtraFields());
        updateExtraFields();

        nameField.setPrefWidth(250);

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.setPadding(new Insets(10, 0, 10, 0));
        form.add(new Label("User type:"), 0, 0);
        form.add(typeBox, 1, 0);
        form.add(new Label("Full name:"), 0, 1);
        form.add(nameField, 1, 1);
        form.add(new Label("Email:"), 0, 2);
        form.add(emailField, 1, 2);
        form.add(new Label("Password:"), 0, 3);
        form.add(passwordField, 1, 3);
        form.add(new Label("Phone:"), 0, 4);
        form.add(phoneField, 1, 4);
        form.add(extraLabel1, 0, 5);
        form.add(extraField1, 1, 5);
        form.add(extraLabel2, 0, 6);
        form.add(extraField2, 1, 6);

        Button registerButton = new Button("Register");
        registerButton.setOnAction(e -> register());

        VBox box = makeTabBox();
        box.getChildren().addAll(Theme.sectionTitle("Register a new patient or doctor"),
                new Label("Doctor emails must end in @doctor.ca."), form, registerButton, registerMessage);
        return box;
    }

    /** Patients and doctors need different information, so the last two fields change. */
    private void updateExtraFields() {
        if (typeBox.getValue().equals("Doctor")) {
            extraLabel1.setText("Specialty:");
            extraLabel2.setText("Emergency phone:");
            extraField2.setPromptText("");
        } else {
            extraLabel1.setText("Reason for visit:");
            extraLabel2.setText("Symptoms:");
            extraField2.setPromptText("optional");
        }
        extraField1.clear();
        extraField2.clear();
        registerMessage.setText("");
    }

    private void register() {
        boolean isDoctor = typeBox.getValue().equals("Doctor");
        String name = nameField.getText();
        String email = emailField.getText();
        String password = passwordField.getText();
        String phone = phoneField.getText();
        String extra1 = extraField1.getText();
        String extra2 = extraField2.getText();

        Theme.showStatus(registerMessage, "Registering...");
        new Thread(() -> {
            String result;
            if (isDoctor) {
                result = signup.signupDoctor(name, email, password, phone, extra1, extra2);
            } else {
                result = signup.signupPatient(name, email, password, phone, extra1, extra2);
            }
            Platform.runLater(() -> {
                if (result.equals("success")) {
                    if (isDoctor) {
                        Theme.showMessage(registerMessage, "Doctor registered.", true);
                    } else {
                        Theme.showMessage(registerMessage, "Patient registered.", true);
                    }
                    nameField.clear();
                    emailField.clear();
                    passwordField.clear();
                    phoneField.clear();
                    extraField1.clear();
                    extraField2.clear();
                } else {
                    Theme.showMessage(registerMessage, "Error: " + result, false);
                }
            });
        }).start();
    }
}
