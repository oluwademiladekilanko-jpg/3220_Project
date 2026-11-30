package org.example.UI;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.example.Objects.Appointment;
import org.example.Objects.Patient;
import org.example.Objects.TimeSlot;
import org.example.Objects.UIObjects.GlobalPageStandard;
import org.example.Objects.UIObjects.Theme;
import org.example.backend.Session;
import org.example.backend.service.AppContext;
import org.example.backend.service.AppointmentService;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

/** Doctor home page with 2 tabs: My Schedule (daily / weekly) and My Availability. */
public class DoctorPageHome extends GlobalPageStandard {
    private AppointmentService service = AppContext.get().appointments();
    private int doctorId = Session.id;

    private ComboBox<String> viewBox = new ComboBox<>();
    private TableView<Appointment> scheduleTable = new TableView<>();
    private Label scheduleMessage = new Label();
    private TableView<TimeSlot> slotTable = new TableView<>();

    public DoctorPageHome(Stage stage) {
        super(stage, "doctor");

        Tab scheduleTab = addTab("My Schedule", makeScheduleTab());
        Tab availabilityTab = addTab("My Availability", makeAvailabilityTab());

        scheduleTab.setOnSelectionChanged(e -> {
            if (scheduleTab.isSelected()) loadSchedule();
        });
        availabilityTab.setOnSelectionChanged(e -> {
            if (availabilityTab.isSelected()) loadAvailability();
        });

        loadSchedule();
    }

    // ===================== My Schedule =====================

    private VBox makeScheduleTab() {
        viewBox.getItems().addAll("Today", "This week", "All appointments");
        viewBox.setValue("Today");
        viewBox.setOnAction(e -> loadSchedule());

        TableColumn<Appointment, String> dateCol = new TableColumn<>("Date / Time");
        dateCol.setCellValueFactory(cell -> new SimpleStringProperty(Theme.format(cell.getValue().getDate())));
        dateCol.setPrefWidth(150);

        TableColumn<Appointment, String> patientCol = new TableColumn<>("Patient");
        patientCol.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getPatient().getName()));
        patientCol.setPrefWidth(170);

        TableColumn<Appointment, String> reasonCol = new TableColumn<>("Reason for visit");
        reasonCol.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getPatient().getIllness()));
        reasonCol.setPrefWidth(200);

        TableColumn<Appointment, String> locationCol = new TableColumn<>("Location");
        locationCol.setCellValueFactory(new PropertyValueFactory<>("location"));
        locationCol.setPrefWidth(100);

        TableColumn<Appointment, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(cell -> new SimpleStringProperty(getStatus(cell.getValue())));
        statusCol.setPrefWidth(100);

        scheduleTable.getColumns().add(dateCol);
        scheduleTable.getColumns().add(patientCol);
        scheduleTable.getColumns().add(reasonCol);
        scheduleTable.getColumns().add(locationCol);
        scheduleTable.getColumns().add(statusCol);
        scheduleTable.setPlaceholder(new Label("No appointments for this period."));
        VBox.setVgrow(scheduleTable, Priority.ALWAYS);

        Button detailsButton = new Button("View Patient Details");
        Button refreshButton = new Button("Refresh");
        detailsButton.setOnAction(e -> showDetails());
        refreshButton.setOnAction(e -> loadSchedule());

        HBox viewRow = new HBox(10);
        viewRow.getChildren().addAll(new Label("Show:"), viewBox);

        HBox buttons = new HBox(10);
        buttons.getChildren().addAll(detailsButton, refreshButton);

        VBox box = makeTabBox();
        box.getChildren().addAll(viewRow, scheduleTable, buttons, scheduleMessage);
        return box;
    }

    private String getStatus(Appointment a) {
        if (a.getDate().isAfter(service.now())) {
            return "Upcoming";
        }
        return "Past";
    }

    private void loadSchedule() {
        String view = viewBox.getValue();

        new Thread(() -> {
            List<Appointment> list = service.appointmentsForDoctor(doctorId);
            Platform.runLater(() -> {
                scheduleTable.getItems().clear();

                LocalDate today = service.now().toLocalDate();

                // find the Monday of this week, then Friday is 4 days later
                LocalDate monday = today;
                while (monday.getDayOfWeek() != DayOfWeek.MONDAY) {
                    monday = monday.minusDays(1);
                }
                LocalDate friday = monday.plusDays(4);

                for (Appointment a : list) {
                    LocalDate day = a.getDate().toLocalDate();
                    if (view.equals("Today")) {
                        if (day.equals(today)) {
                            scheduleTable.getItems().add(a);
                        }
                    } else if (view.equals("This week")) {
                        if (!day.isBefore(monday) && !day.isAfter(friday)) {
                            scheduleTable.getItems().add(a);
                        }
                    } else {
                        scheduleTable.getItems().add(a);
                    }
                }
                Theme.showStatus(scheduleMessage, scheduleTable.getItems().size() + " appointment(s) shown.");
            });
        }).start();
    }

    /** A doctor can look at the patient's details for an upcoming appointment. */
    private void showDetails() {
        Appointment selected = scheduleTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            Theme.showMessage(scheduleMessage, "Please select an appointment first.", false);
            return;
        }
        if (getStatus(selected).equals("Past")) {
            Theme.showMessage(scheduleMessage, "Patient details are only shown for upcoming appointments.", false);
            return;
        }

        Patient p = selected.getPatient();
        String symptoms = p.getSymptoms();
        if (symptoms == null || symptoms.trim().isEmpty()) {
            symptoms = "-";
        }

        String details = "Name: " + p.getName() + "\n"
                + "Email: " + p.getEmail() + "\n"
                + "Phone: " + p.getPhone() + "\n"
                + "Reason for visit: " + p.getIllness() + "\n"
                + "Symptoms: " + symptoms + "\n\n"
                + "Appointment: " + Theme.format(selected.getDate()) + " (" + selected.getLocation() + ")";
        info("Patient Details", details);
    }

    // ===================== My Availability =====================

    private VBox makeAvailabilityTab() {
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
        slotTable.setPlaceholder(new Label("No time slots have been set for you yet."));
        VBox.setVgrow(slotTable, Priority.ALWAYS);

        Button refreshButton = new Button("Refresh");
        refreshButton.setOnAction(e -> loadAvailability());

        VBox box = makeTabBox();
        box.getChildren().addAll(Theme.sectionTitle("My time slots"),
                new Label("Time slots are set by the receptionist. Ask the front desk to change them."),
                slotTable, refreshButton);
        return box;
    }

    private void loadAvailability() {
        new Thread(() -> {
            List<TimeSlot> list = service.allSlots(doctorId);
            Platform.runLater(() -> slotTable.getItems().setAll(list));
        }).start();
    }
}
