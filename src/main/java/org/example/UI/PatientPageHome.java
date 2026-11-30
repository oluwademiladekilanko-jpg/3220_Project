package org.example.UI;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.Tab;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.example.Objects.Appointment;
import org.example.Objects.Doctor;
import org.example.Objects.Patient;
import org.example.Objects.TimeSlot;
import org.example.Objects.UIObjects.GlobalPageStandard;
import org.example.Objects.UIObjects.Theme;
import org.example.backend.Session;
import org.example.backend.service.AppContext;
import org.example.backend.service.AppointmentService;
import org.example.backend.service.ProfileService;
import org.example.backend.service.SessionContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Patient home page with 3 tabs: Book Appointment, My Appointments and My Profile. */
public class PatientPageHome extends GlobalPageStandard {
    private AppointmentService service = AppContext.get().appointments();
    private ProfileService profileService = AppContext.get().profile();
    private int patientId = Session.id;

    // Book Appointment tab
    private ComboBox<String> specialtyBox = new ComboBox<>();
    private TableView<Doctor> doctorTable = new TableView<>();
    private ListView<String> slotList = new ListView<>();
    private List<TimeSlot> slots = new ArrayList<>(); // same order as the times shown in slotList
    private Label bookMessage = new Label();

    // My Appointments tab
    private TableView<Appointment> appointmentTable = new TableView<>();
    private Label appointmentMessage = new Label();

    // My Profile tab
    private Label emailLabel = new Label();
    private TextField nameField = new TextField();
    private TextField phoneField = new TextField();
    private TextField illnessField = new TextField();
    private TextField symptomsField = new TextField();
    private Label profileMessage = new Label();

    public PatientPageHome(Stage stage) {
        super(stage, "patient");

        Tab bookTab = addTab("Book Appointment", makeBookingTab());
        Tab appointmentsTab = addTab("My Appointments", makeAppointmentsTab());
        Tab profileTab = addTab("My Profile", makeProfileTab());

        // reload the data every time the user opens a tab
        bookTab.setOnSelectionChanged(e -> {
            if (bookTab.isSelected()) loadSpecialties();
        });
        appointmentsTab.setOnSelectionChanged(e -> {
            if (appointmentsTab.isSelected()) loadAppointments();
        });
        profileTab.setOnSelectionChanged(e -> {
            if (profileTab.isSelected()) loadProfile();
        });

        loadSpecialties();
    }

    // ===================== Book Appointment =====================

    private VBox makeBookingTab() {
        specialtyBox.setPrefWidth(200);
        specialtyBox.setOnAction(e -> loadDoctors());

        TableColumn<Doctor, String> nameCol = new TableColumn<>("Doctor");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));
        nameCol.setPrefWidth(200);

        TableColumn<Doctor, String> fieldCol = new TableColumn<>("Specialty");
        fieldCol.setCellValueFactory(new PropertyValueFactory<>("field"));
        fieldCol.setPrefWidth(180);

        doctorTable.getColumns().add(nameCol);
        doctorTable.getColumns().add(fieldCol);
        doctorTable.setPlaceholder(new Label("No doctors found."));

        // when a doctor is clicked, show their open times
        doctorTable.setOnMouseClicked(e -> loadSlots());

        slotList.setPlaceholder(new Label("Select a doctor to see open times."));

        Button bookButton = new Button("Book Selected Time");
        bookButton.setOnAction(e -> book());

        HBox specialtyRow = new HBox(10);
        specialtyRow.getChildren().addAll(new Label("Specialty:"), specialtyBox);

        VBox doctorsBox = new VBox(5);
        doctorsBox.getChildren().addAll(new Label("Doctors:"), doctorTable);

        VBox slotsBox = new VBox(5);
        slotsBox.getChildren().addAll(new Label("Available times:"), slotList, bookButton);

        HBox lists = new HBox(15);
        lists.getChildren().addAll(doctorsBox, slotsBox);

        VBox.setVgrow(doctorTable, Priority.ALWAYS);
        VBox.setVgrow(slotList, Priority.ALWAYS);
        HBox.setHgrow(doctorsBox, Priority.ALWAYS);
        VBox.setVgrow(lists, Priority.ALWAYS);

        VBox box = makeTabBox();
        box.getChildren().addAll(specialtyRow, lists, bookMessage);
        return box;
    }

    private void loadSpecialties() {
        new Thread(() -> {
            List<String> fields = service.doctorFields();
            Platform.runLater(() -> {
                specialtyBox.getItems().clear();
                specialtyBox.getItems().add("All specialties");
                specialtyBox.getItems().addAll(fields);
                specialtyBox.setValue("All specialties");
                loadDoctors();
            });
        }).start();
    }

    private void loadDoctors() {
        String choice = specialtyBox.getValue();
        String field = null; // null means "show every doctor"
        if (choice != null && !choice.equals("All specialties")) {
            field = choice;
        }
        String chosenField = field;

        new Thread(() -> {
            List<Doctor> doctors = service.doctors(chosenField);
            Platform.runLater(() -> {
                doctorTable.getItems().setAll(doctors);
                slotList.getItems().clear();
                slots.clear();
            });
        }).start();
    }

    private void loadSlots() {
        Doctor doctor = doctorTable.getSelectionModel().getSelectedItem();
        if (doctor == null) {
            return;
        }

        new Thread(() -> {
            List<TimeSlot> openSlots = service.openSlots(doctor.getId());
            Platform.runLater(() -> {
                slots.clear();
                slotList.getItems().clear();
                for (TimeSlot slot : openSlots) {
                    slots.add(slot);
                    slotList.getItems().add(Theme.format(slot.getStart()));
                }
                if (slots.isEmpty()) {
                    Theme.showStatus(bookMessage, doctor.getName() + " has no open times right now.");
                } else {
                    bookMessage.setText("");
                }
            });
        }).start();
    }

    private void book() {
        Doctor doctor = doctorTable.getSelectionModel().getSelectedItem();
        int index = slotList.getSelectionModel().getSelectedIndex();

        if (doctor == null || index < 0) {
            Theme.showMessage(bookMessage, "Please select a doctor and a time first.", false);
            return;
        }

        TimeSlot slot = slots.get(index);
        String time = Theme.format(slot.getStart());
        if (!confirm("Book " + time + " with " + doctor.getName() + "?")) {
            return;
        }

        new Thread(() -> {
            boolean booked = service.book(patientId, doctor.getId(), slot.getStart());
            Platform.runLater(() -> {
                if (booked) {
                    Theme.showMessage(bookMessage, "Appointment booked for " + time + " with " + doctor.getName() + ".", true);
                } else {
                    Theme.showMessage(bookMessage, "That time is no longer available. Please choose another one.", false);
                }
                loadSlots();
            });
        }).start();
    }

    // ===================== My Appointments =====================

    private VBox makeAppointmentsTab() {
        TableColumn<Appointment, String> dateCol = new TableColumn<>("Date / Time");
        dateCol.setCellValueFactory(cell -> new SimpleStringProperty(Theme.format(cell.getValue().getDate())));
        dateCol.setPrefWidth(150);

        TableColumn<Appointment, String> doctorCol = new TableColumn<>("Doctor");
        doctorCol.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getDoctor().getName()));
        doctorCol.setPrefWidth(170);

        TableColumn<Appointment, String> fieldCol = new TableColumn<>("Specialty");
        fieldCol.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getDoctor().getField()));
        fieldCol.setPrefWidth(150);

        TableColumn<Appointment, String> locationCol = new TableColumn<>("Location");
        locationCol.setCellValueFactory(new PropertyValueFactory<>("location"));
        locationCol.setPrefWidth(100);

        TableColumn<Appointment, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(cell -> new SimpleStringProperty(getStatus(cell.getValue())));
        statusCol.setPrefWidth(100);

        appointmentTable.getColumns().add(dateCol);
        appointmentTable.getColumns().add(doctorCol);
        appointmentTable.getColumns().add(fieldCol);
        appointmentTable.getColumns().add(locationCol);
        appointmentTable.getColumns().add(statusCol);
        appointmentTable.setPlaceholder(new Label("You have no appointments."));
        VBox.setVgrow(appointmentTable, Priority.ALWAYS);

        Button cancelButton = new Button("Cancel Selected Appointment");
        Button refreshButton = new Button("Refresh");
        cancelButton.setOnAction(e -> cancelSelected());
        refreshButton.setOnAction(e -> loadAppointments());

        HBox buttons = new HBox(10);
        buttons.getChildren().addAll(cancelButton, refreshButton);

        VBox box = makeTabBox();
        box.getChildren().addAll(Theme.sectionTitle("Upcoming and past appointments"), appointmentTable, buttons, appointmentMessage);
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
            List<Appointment> list = service.appointmentsForPatient(patientId);
            Platform.runLater(() -> appointmentTable.getItems().setAll(list));
        }).start();
    }

    private void cancelSelected() {
        Appointment selected = appointmentTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            Theme.showMessage(appointmentMessage, "Please select an appointment first.", false);
            return;
        }
        if (getStatus(selected).equals("Past")) {
            Theme.showMessage(appointmentMessage, "Past appointments cannot be cancelled.", false);
            return;
        }
        if (!confirm("Cancel your appointment on " + Theme.format(selected.getDate()) + "?")) {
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

    // ===================== My Profile =====================

    private VBox makeProfileTab() {
        nameField.setPrefWidth(250);

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.setPadding(new Insets(10, 0, 10, 0));
        form.add(new Label("Email:"), 0, 0);
        form.add(emailLabel, 1, 0);
        form.add(new Label("Full name:"), 0, 1);
        form.add(nameField, 1, 1);
        form.add(new Label("Phone:"), 0, 2);
        form.add(phoneField, 1, 2);
        form.add(new Label("Reason for visit:"), 0, 3);
        form.add(illnessField, 1, 3);
        form.add(new Label("Symptoms:"), 0, 4);
        form.add(symptomsField, 1, 4);

        Button saveButton = new Button("Save Changes");
        saveButton.setOnAction(e -> saveProfile());

        VBox box = makeTabBox();
        box.getChildren().addAll(Theme.sectionTitle("My profile"), form, saveButton, profileMessage);
        return box;
    }

    private void loadProfile() {
        new Thread(() -> {
            Optional<Patient> found = profileService.patient(patientId);
            Platform.runLater(() -> {
                if (!found.isPresent()) {
                    Theme.showMessage(profileMessage, "Your profile could not be loaded.", false);
                    return;
                }
                Patient me = found.get();
                emailLabel.setText(me.getEmail());
                nameField.setText(me.getName());
                phoneField.setText(String.valueOf(me.getPhone()));
                illnessField.setText(me.getIllness());
                if (me.getSymptoms() != null) {
                    symptomsField.setText(me.getSymptoms());
                }
                profileMessage.setText("");
            });
        }).start();
    }

    private void saveProfile() {
        String name = nameField.getText();
        String phone = phoneField.getText();
        String illness = illnessField.getText();
        String symptoms = symptomsField.getText();
        SessionContext user = Session.current();

        Theme.showStatus(profileMessage, "Saving...");
        new Thread(() -> {
            String result = profileService.updatePatient(user, name, phone, illness, symptoms);
            Platform.runLater(() -> {
                if (result.equals("success")) {
                    Theme.showMessage(profileMessage, "Profile saved.", true);
                } else {
                    Theme.showMessage(profileMessage, "Could not save: " + result, false);
                }
            });
        }).start();
    }
}
