package com.example.demo20;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import java.sql.*;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Optional;

public class FlightController {

    // --- FXML ELEMENTS ---
    @FXML private TextField txtFlightCode;
    @FXML private TextField txtFlightName;
    @FXML private TextField txtRoute;
    @FXML private TextField txtDepartureTime;
    @FXML private TextField txtArrivalTime;
    @FXML private TextField txtEcoSeats;
    @FXML private TextField txtExeSeats;
    @FXML private Label lblStatus;

    // Command Buttons
    @FXML private Button btnNew;
    @FXML private Button btnAdd;
    @FXML private Button btnSave;
    @FXML private Button btnUpdate;
    @FXML private Button btnDelete;

    // Navigation Buttons
    @FXML private Button btnFirst;
    @FXML private Button btnPrevious;
    @FXML private Button btnNext;
    @FXML private Button btnLast;

    // --- PRIVATE FIELDS ---
    private Connection conn;
    private ResultSet rs;
    private PreparedStatement pstmt;
    private boolean isAddingNew = false;

    // Corrected Table Name
    private static final String TABLE_NAME = "flightinformation";

    // --- STATUS DISPLAY METHODS ---

    private void setStatus(String msg, String color) {
        lblStatus.setText(msg);
        if (color == null || color.isEmpty() || color.equalsIgnoreCase("black")) {
            // Default/Info style
            lblStatus.setStyle("-fx-text-fill: black; -fx-font-weight: normal;");
        } else {
            // Success or Error style (bold and colored)
            lblStatus.setStyle("-fx-text-fill: " + color + "; -fx-font-weight: bold;");
        }
    }

    private void showSuccess(String msg) {
        setStatus(msg, "#388e3c"); // Dark Green
    }

    private void showError(String msg) {
        setStatus(msg, "#d32f2f"); // Red
    }

    private void showInfo(String msg) {
        setStatus(msg, "black"); // Default info color
    }

    // --- INITIALIZATION ---
    @FXML
    public void initialize() {
        setEditingMode(false);
        setNavigationMode(true);
        btnAdd.setDisable(true);

        try {
            conn = DatabaseConnection.getConnection();
            showSuccess("Database connection successful.");
            loadInitialData();
        } catch (SQLException e) {
            showError("Database Connection Error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void loadInitialData() {
        String sql = "SELECT F_CODE, F_NAME, ROUTE, D_TIME, A_TIME, T_ECO_SEATNO, T_EXE_SEATNO FROM " + TABLE_NAME + " ORDER BY F_CODE ASC";
        try {
            // Use TYPE_SCROLL_INSENSITIVE for navigation
            pstmt = conn.prepareStatement(sql, ResultSet.TYPE_SCROLL_INSENSITIVE, ResultSet.CONCUR_UPDATABLE);
            rs = pstmt.executeQuery();
            if (rs.next()) {
                displayCurrentRecord();
                setNavigationMode(true);
            } else {
                showInfo("No flight records found.");
                setEditingMode(false);
                setNavigationMode(false);
                clearFields();
                btnNew.setDisable(false);
            }
        } catch (SQLException e) {
            showError("Error loading initial data: " + e.getMessage());
        }
    }

    // --- UI HELPER METHODS ---

    private void displayCurrentRecord() throws SQLException {
        txtFlightCode.setText(String.valueOf(rs.getInt("F_CODE")));
        txtFlightName.setText(rs.getString("F_NAME"));
        txtRoute.setText(rs.getString("ROUTE"));

        // Handle TIME objects from the database
        Time departureTime = rs.getTime("D_TIME");
        Time arrivalTime = rs.getTime("A_TIME");

        txtDepartureTime.setText(departureTime != null ? departureTime.toLocalTime().toString() : "");
        txtArrivalTime.setText(arrivalTime != null ? arrivalTime.toLocalTime().toString() : "");

        txtEcoSeats.setText(String.valueOf(rs.getInt("T_ECO_SEATNO")));
        txtExeSeats.setText(String.valueOf(rs.getInt("T_EXE_SEATNO")));
        showInfo("Displaying record F_CODE: " + rs.getInt("F_CODE"));
    }

    private void clearFields() {
        txtFlightCode.setText("");
        txtFlightName.setText("");
        txtRoute.setText("");
        txtDepartureTime.setText("");
        txtArrivalTime.setText("");
        txtEcoSeats.setText("");
        txtExeSeats.setText("");
    }

    private void setEditingMode(boolean isEditing) {
        txtFlightName.setEditable(isEditing);
        txtRoute.setEditable(isEditing);
        txtDepartureTime.setEditable(isEditing);
        txtArrivalTime.setEditable(isEditing);
        txtEcoSeats.setEditable(isEditing);
        txtExeSeats.setEditable(isEditing);

        btnNew.setDisable(isEditing);
        btnSave.setDisable(isAddingNew || isEditing);
        btnUpdate.setDisable(!isEditing && !isAddingNew);
        btnDelete.setDisable(isEditing);
        btnAdd.setDisable(!isAddingNew);

        // F_CODE is NOT manually entered, so it's always disabled.
        txtFlightCode.setEditable(false);
    }

    private void setNavigationMode(boolean enable) {
        btnFirst.setDisable(!enable);
        btnPrevious.setDisable(!enable);
        btnNext.setDisable(!enable);
        btnLast.setDisable(!enable);
    }

    // --- NAVIGATION HANDLERS ---

    @FXML
    private void handleFirst() {
        try { if (rs != null && rs.first()) { displayCurrentRecord(); } } catch (SQLException e) { showError("Error: " + e.getMessage()); }
    }

    @FXML
    private void handlePrevious() {
        try { if (rs != null && rs.previous()) { displayCurrentRecord(); } else if (rs != null && rs.isBeforeFirst()) { rs.first(); displayCurrentRecord(); } } catch (SQLException e) { showError("Error: " + e.getMessage()); }
    }

    @FXML
    private void handleNext() {
        try { if (rs != null && rs.next()) { displayCurrentRecord(); } else if (rs != null && rs.isAfterLast()) { rs.last(); displayCurrentRecord(); } } catch (SQLException e) { showError("Error: " + e.getMessage()); }
    }

    @FXML
    private void handleLast() {
        try { if (rs != null && rs.last()) { displayCurrentRecord(); } } catch (SQLException e) { showError("Error: " + e.getMessage()); }
    }

    // --- CRUD COMMAND HANDLERS ---

    @FXML
    private void handleNew() {
        clearFields();
        txtFlightCode.setText("New Record (Auto-Generated)");
        isAddingNew = true;
        setEditingMode(true);
        setNavigationMode(false);
        btnSave.setDisable(true);
        btnAdd.setDisable(false);
        showInfo("Enter new flight details. Code will be assigned automatically.");
    }

    @FXML
    private void handleAdd() {
        if (!isAddingNew) return;

        int ecoSeats, exeSeats;
        LocalTime departureTime;
        LocalTime arrivalTime;

        // --- NULL-SAFE INPUT RETRIEVAL ---
        String flightName = txtFlightName.getText() == null ? "" : txtFlightName.getText();
        String route = txtRoute.getText() == null ? "" : txtRoute.getText();
        String departureTimeText = txtDepartureTime.getText() == null ? "" : txtDepartureTime.getText();
        String arrivalTimeText = txtArrivalTime.getText() == null ? "" : txtArrivalTime.getText();
        String ecoSeatsText = txtEcoSeats.getText() == null ? "" : txtEcoSeats.getText();
        String exeSeatsText = txtExeSeats.getText() == null ? "" : txtExeSeats.getText();


        // Input Validation
        if (flightName.trim().isEmpty() || route.trim().isEmpty() ||
                departureTimeText.trim().isEmpty() || arrivalTimeText.trim().isEmpty() ||
                ecoSeatsText.trim().isEmpty() || exeSeatsText.trim().isEmpty()) {
            showError("Error: All fields must be filled.");
            return;
        }

        try {
            // Validate and parse inputs
            departureTime = LocalTime.parse(departureTimeText);
            arrivalTime = LocalTime.parse(arrivalTimeText);
            ecoSeats = Integer.parseInt(ecoSeatsText);
            exeSeats = Integer.parseInt(exeSeatsText);

            if (ecoSeats < 0 || exeSeats < 0) {
                showError("Error: Seat counts cannot be negative.");
                return;
            }

        } catch (DateTimeParseException e) {
            showError("Error: Departure/Arrival time must be in HH:MM:SS format (e.g., 08:30:00).");
            return;
        } catch (NumberFormatException e) {
            showError("Error: Seats must be valid numbers.");
            return;
        }

        // F_CODE is OMITTED from the column list, letting the database generate it.
        String insertSql = "INSERT INTO " + TABLE_NAME + " (F_NAME, ROUTE, D_TIME, A_TIME, T_ECO_SEATNO, T_EXE_SEATNO) VALUES (?, ?, ?, ?, ?, ?)";

        // IMPORTANT: Use Statement.RETURN_GENERATED_KEYS to retrieve the auto-generated F_CODE
        try (PreparedStatement insertPstmt = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {

            insertPstmt.setString(1, flightName);
            insertPstmt.setString(2, route);
            insertPstmt.setTime(3, Time.valueOf(departureTime));
            insertPstmt.setTime(4, Time.valueOf(arrivalTime));
            insertPstmt.setInt(5, ecoSeats);
            insertPstmt.setInt(6, exeSeats);

            int affectedRows = insertPstmt.executeUpdate();

            if (affectedRows > 0) {
                try (ResultSet generatedKeys = insertPstmt.getGeneratedKeys()) {
                    if (generatedKeys.next()) {
                        int newCode = generatedKeys.getInt(1); // Retrieve the auto-generated F_CODE
                        showSuccess("New flight added successfully! Code: " + newCode);

                        loadInitialData(); // Reloads all data

                        // Attempt to position to the new record
                        rs.last();
                        displayCurrentRecord();
                    }
                }
            } else {
                showError("Add failed: No rows were inserted.");
            }

            isAddingNew = false;
            setEditingMode(false);
            setNavigationMode(true);
            btnAdd.setDisable(true);
            btnSave.setDisable(false);

        } catch (SQLException e) {
            showError("Database error during Add: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void handleSave() {
        if (rs == null) {
            showError("No record loaded to save.");
            return;
        }
        setEditingMode(true);
        setNavigationMode(false);
        btnUpdate.setDisable(false);
        btnSave.setDisable(true);
        showInfo("Editing record F_CODE: " + txtFlightCode.getText() + ". Click 'Update' to confirm changes.");
    }

    @FXML
    private void handleUpdate() {
        int flightCode, ecoSeats, exeSeats;
        LocalTime departureTime;
        LocalTime arrivalTime;

        // --- NULL-SAFE INPUT RETRIEVAL ---
        String flightName = txtFlightName.getText() == null ? "" : txtFlightName.getText();
        String route = txtRoute.getText() == null ? "" : txtRoute.getText();
        String departureTimeText = txtDepartureTime.getText() == null ? "" : txtDepartureTime.getText();
        String arrivalTimeText = txtArrivalTime.getText() == null ? "" : txtArrivalTime.getText();
        String ecoSeatsText = txtEcoSeats.getText() == null ? "" : txtEcoSeats.getText();
        String exeSeatsText = txtExeSeats.getText() == null ? "" : txtExeSeats.getText();

        // Check 1: Valid Record
        if (txtFlightCode.getText().isEmpty() || txtFlightCode.getText().equals("New Record")) {
            showError("Error: Invalid flight record selected for update.");
            return;
        }

        // Check 2: All Fields Filled
        if (flightName.trim().isEmpty() || route.trim().isEmpty() ||
                departureTimeText.trim().isEmpty() || arrivalTimeText.trim().isEmpty() ||
                ecoSeatsText.trim().isEmpty() || exeSeatsText.trim().isEmpty()) {
            showError("Error: All fields must be filled for update.");
            return;
        }

        try {
            flightCode = Integer.parseInt(txtFlightCode.getText());

            // Validate and parse inputs
            departureTime = LocalTime.parse(departureTimeText);
            arrivalTime = LocalTime.parse(arrivalTimeText);

            ecoSeats = Integer.parseInt(ecoSeatsText);
            exeSeats = Integer.parseInt(exeSeatsText);

            if (ecoSeats < 0 || exeSeats < 0) {
                showError("Error: Seat counts cannot be negative.");
                return;
            }

        } catch (DateTimeParseException e) {
            showError("Error: Departure/Arrival time must be in HH:MM:SS format (e.g., 08:30:00).");
            return;
        } catch (NumberFormatException e) {
            showError("Error: Invalid ID or seats must be numbers.");
            return;
        }

        // Finalized UPDATE statement
        String updateSql = "UPDATE " + TABLE_NAME + " SET F_NAME=?, ROUTE=?, D_TIME=?, A_TIME=?, T_ECO_SEATNO=?, T_EXE_SEATNO=? WHERE F_CODE=?";
        try (PreparedStatement updatePstmt = conn.prepareStatement(updateSql)) {
            updatePstmt.setString(1, flightName);
            updatePstmt.setString(2, route);

            // Use setTime with converted LocalTime for SQL TIME columns
            updatePstmt.setTime(3, Time.valueOf(departureTime));
            updatePstmt.setTime(4, Time.valueOf(arrivalTime));

            updatePstmt.setInt(5, ecoSeats);
            updatePstmt.setInt(6, exeSeats);
            updatePstmt.setInt(7, flightCode);

            int affectedRows = updatePstmt.executeUpdate();

            if (affectedRows > 0) {
                showSuccess("Flight record F_CODE: " + flightCode + " updated successfully.");
                loadInitialData();
            } else {
                showError("Error: No record found or updated for F_CODE: " + flightCode);
            }
            setEditingMode(false);
            setNavigationMode(true);
            btnSave.setDisable(false);

        } catch (SQLException e) {
            showError("Database error during Update. Possible cause: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void handleDelete() {
        // --- NULL-SAFE CHECK ---
        String flightCodeText = txtFlightCode.getText() == null ? "" : txtFlightCode.getText();

        if (flightCodeText.isEmpty() || flightCodeText.equals("New Record")) {
            showError("No record selected for deletion.");
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Confirm Deletion");
        confirmation.setHeaderText("Delete Flight Record " + flightCodeText + "?");
        confirmation.setContentText("Are you sure you want to permanently delete this flight record?");

        Optional<ButtonType> result = confirmation.showAndWait();

        if (result.isPresent() && result.get() == ButtonType.OK) {
            String deleteSql = "DELETE FROM " + TABLE_NAME + " WHERE F_CODE=?";
            try (PreparedStatement deletePstmt = conn.prepareStatement(deleteSql)) {
                int flightCode = Integer.parseInt(flightCodeText);
                deletePstmt.setInt(1, flightCode);

                int affectedRows = deletePstmt.executeUpdate();

                if (affectedRows > 0) {
                    showSuccess("Flight record F_CODE: " + flightCode + " deleted successfully.");
                    loadInitialData();
                } else {
                    showError("Error: No record found or deleted for F_CODE: " + flightCode);
                }

            } catch (SQLException | NumberFormatException e) {
                showError("Error during Delete: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    @FXML
    private void goToFlightDirectory() {
        // NOTE: This method requires implementing the view switching logic in the MainController
        // or the application root, which is dependent on your overall project structure.
        System.out.println("Switching to Flight Directory View... (Navigation logic not fully implemented here)");
    }
}