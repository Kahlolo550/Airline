package com.example.demo20;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.paint.Color;
import javafx.util.Duration;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.time.Period;

public class ReservationController {

    // --- FXML Inputs ---
    @FXML private TextField txtName, txtFather, txtPhone;
    @FXML private TextArea txtAddress;
    @FXML private DatePicker dpDob, dpTravelDate;
    @FXML private RadioButton rbEconomy, rbBusiness;
    @FXML private CheckBox chkWindow;
    @FXML private ComboBox<String> cmbConcession;
    @FXML private Button btnBook;
    @FXML private ProgressBar progressBar;
    @FXML private Label lblStatus, lblFare;

    private final double BASE_FARE = 5000.00;

    @FXML
    public void initialize() {
        // 1. Group Radio Buttons
        ToggleGroup classGroup = new ToggleGroup();
        rbEconomy.setToggleGroup(classGroup);
        rbBusiness.setToggleGroup(classGroup);

        // 2. Setup Concession Types
        cmbConcession.setItems(FXCollections.observableArrayList(
                "None",
                "Student (25%)",
                "Senior Citizen (13%)",
                "Cancer Patient (56.9%)"
        ));
        cmbConcession.getSelectionModel().selectFirst();

        // 3. Visual Effects
        DropShadow shadow = new DropShadow();
        shadow.setColor(Color.GRAY);
        btnBook.setEffect(shadow);

        FadeTransition fade = new FadeTransition(Duration.seconds(2.0), btnBook);
        fade.setFromValue(1.0);
        fade.setToValue(0.8);
        fade.setCycleCount(FadeTransition.INDEFINITE);
        fade.setAutoReverse(true);
        fade.play();
    }

    @FXML
    protected void onBookTicket() {
        // --- STEP 1: STRICT VALIDATION ---
        if (!validateInputs()) {
            return; // Stop execution if validation fails
        }

        // --- STEP 2: FARE CALCULATION ---
        double finalFare = calculateFare();
        lblFare.setText(String.format("Total Fare: $%.2f", finalFare));

        // --- STEP 3: DATABASE PROCESS (Background Thread) ---
        processReservation(finalFare);
    }

    /**
     * Strict Validation Logic without examples or emojis
     */
    private boolean validateInputs() {
        String name = txtName.getText().trim();
        String father = txtFather.getText().trim();
        String phone = txtPhone.getText().trim();
        String address = txtAddress.getText().trim();

        // 1. Validate Name (Letters and spaces only)
        if (!name.matches("^[a-zA-Z\\s]+$")) {
            showError("Invalid Name. Only alphabets and spaces are allowed.");
            txtName.requestFocus();
            return false;
        }

        // 2. Validate Father's Name
        if (!father.matches("^[a-zA-Z\\s]+$")) {
            showError("Invalid Father Name. Only alphabets and spaces are allowed.");
            txtFather.requestFocus();
            return false;
        }

        // 3. Validate Phone (Exactly 10 digits)
        if (!phone.matches("^\\d{10}$")) {
            showError("Invalid Phone Number. Must be exactly 10 digits.");
            txtPhone.requestFocus();
            return false;
        }

        // 4. Validate Address (Not Empty)
        if (address.isEmpty() || address.length() < 5) {
            showError("Address is too short or empty.");
            txtAddress.requestFocus();
            return false;
        }

        // 5. Validate Dates
        if (dpDob.getValue() == null) {
            showError("Please select Date of Birth.");
            return false;
        }
        if (dpTravelDate.getValue() == null) {
            showError("Please select Travel Date.");
            return false;
        }

        // 6. Logic: Travel Date cannot be in the past
        if (dpTravelDate.getValue().isBefore(LocalDate.now())) {
            showError("Travel Date cannot be in the past.");
            return false;
        }

        // 7. Logic: DOB (Must be at least 2 years old)
        if (Period.between(dpDob.getValue(), LocalDate.now()).getYears() < 2) {
            showError("Passenger must be at least 2 years old.");
            return false;
        }

        return true; // All checks passed
    }

    /**
     * Displays error message and hides it after 3 seconds.
     */
    private void showError(String msg) {
        lblStatus.setText(msg);
        lblStatus.setStyle("-fx-text-fill: #d32f2f; -fx-font-weight: bold;"); // Standard Red

        // Create a pause to clear the message after 3 seconds
        PauseTransition pause = new PauseTransition(Duration.seconds(3));
        pause.setOnFinished(event -> lblStatus.setText(""));
        pause.play();
    }

    private double calculateFare() {
        double fare = BASE_FARE;

        // Business Class Surcharge (50%)
        if (rbBusiness.isSelected()) {
            fare *= 1.5;
        }

        // Concession Logic
        String category = cmbConcession.getValue();
        if (category.contains("Student")) {
            fare = fare * 0.75; // 25% Discount
        } else if (category.contains("Senior")) {
            fare = fare * 0.87; // 13% Discount
        } else if (category.contains("Cancer")) {
            fare = fare * (1 - 0.569); // 56.9% Discount
        }

        return fare;
    }

    private void processReservation(double finalFare) {
        // Gather data
        String name = txtName.getText().trim();
        String father = txtFather.getText().trim();
        String address = txtAddress.getText().trim();
        String phone = txtPhone.getText().trim();
        String concession = cmbConcession.getValue();
        String seatType = chkWindow.isSelected() ? "Window" : "Aisle";
        LocalDate dob = dpDob.getValue();
        LocalDate travelDate = dpTravelDate.getValue();

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                // Simulate loading
                for (int i = 0; i <= 100; i += 10) {
                    Thread.sleep(50);
                    updateProgress(i, 100);
                }
                // Save
                saveToDB(name, father, address, phone, concession, finalFare, seatType, dob, travelDate);
                return null;
            }
        };

        progressBar.progressProperty().bind(task.progressProperty());

        task.setOnSucceeded(e -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Success");
            alert.setHeaderText("Booking Confirmed");
            alert.setContentText("Passenger: " + name + "\nFare: $" + String.format("%.2f", finalFare));
            alert.showAndWait();
            clearFields();
        });

        task.setOnFailed(e -> {
            lblStatus.setText("Database Error: " + e.getSource().getException().getMessage());
            // Keep error visible longer for DB issues
            PauseTransition pause = new PauseTransition(Duration.seconds(5));
            pause.setOnFinished(event -> lblStatus.setText(""));
            pause.play();
        });

        new Thread(task).start();
    }

    private void saveToDB(String n, String f, String a, String p, String c, double fare, String s, LocalDate d, LocalDate t) throws Exception {
        String sql = "INSERT INTO CUSTOMER_DETAILS (CUST_NAME, FATHER_NAME, ADDRESS, TEL_NO, CONCESSION, FARE_PAID, SEAT_TYPE, D_O_B, T_DATE) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, n);
            ps.setString(2, f);
            ps.setString(3, a);
            ps.setString(4, p);
            ps.setString(5, c);
            ps.setDouble(6, fare);
            ps.setString(7, s);
            ps.setObject(8, d);
            ps.setObject(9, t);
            ps.executeUpdate();
        }
    }

    private void clearFields() {
        txtName.clear();
        txtFather.clear();
        txtPhone.clear();
        txtAddress.clear();
        dpDob.setValue(null);
        dpTravelDate.setValue(null);
        chkWindow.setSelected(false);
        rbEconomy.setSelected(true);
        cmbConcession.getSelectionModel().selectFirst();
        progressBar.progressProperty().unbind();
        progressBar.setProgress(0);
        lblStatus.setText("");
        lblFare.setText("");
    }
}