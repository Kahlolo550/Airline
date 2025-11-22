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

    // --- INITIALIZATION ---
    @FXML
    public void initialize() {
        setEditingMode(false);
        setNavigationMode(true);
        btnAdd.setDisable(true);

        try {
            conn = DatabaseConnection.getConnection();
            lblStatus.setText("Database connection successful.");
            loadInitialData();
        } catch (SQLException e) {
            lblStatus.setText("Database Connection Error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void loadInitialData() {
        String sql = "SELECT * FROM " + TABLE_NAME + " ORDER BY F_CODE ASC";
        try {
            pstmt = conn.prepareStatement(sql, ResultSet.TYPE_SCROLL_INSENSITIVE, ResultSet.CONCUR_UPDATABLE);
            rs = pstmt.executeQuery();
            if (rs.next()) {
                displayCurrentRecord();
            } else {
                lblStatus.setText("No flight records found.");
                setEditingMode(false);
                setNavigationMode(false);
                clearFields();
                btnNew.setDisable(false);
            }
        } catch (SQLException e) {
            lblStatus.setText("Error loading initial data: " + e.getMessage());
        }
    }

    // --- UI HELPER METHODS ---

    private void displayCurrentRecord() throws SQLException {
        // Reads all columns, including migrated ROUTE, D_TIME, A_TIME
        txtFlightCode.setText(String.valueOf(rs.getInt("F_CODE")));
        txtFlightName.setText(rs.getString("F_NAME"));
        txtRoute.setText(rs.getString("ROUTE"));
        txtDepartureTime.setText(rs.getString("D_TIME"));
        txtArrivalTime.setText(rs.getString("A_TIME"));
        txtEcoSeats.setText(String.valueOf(rs.getInt("T_ECO_SEATNO")));
        txtExeSeats.setText(String.valueOf(rs.getInt("T_EXE_SEATNO")));
        lblStatus.setText("Displaying record F_CODE: " + rs.getInt("F_CODE"));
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
        try { if (rs != null && rs.first()) { displayCurrentRecord(); } } catch (SQLException e) { lblStatus.setText("Error: " + e.getMessage()); }
    }

    @FXML
    private void handlePrevious() {
        try { if (rs != null && rs.previous()) { displayCurrentRecord(); } else if (rs != null && rs.isBeforeFirst()) { rs.first(); } } catch (SQLException e) { lblStatus.setText("Error: " + e.getMessage()); }
    }

    @FXML
    private void handleNext() {
        try { if (rs != null && rs.next()) { displayCurrentRecord(); } else if (rs != null && rs.isAfterLast()) { rs.last(); } } catch (SQLException e) { lblStatus.setText("Error: " + e.getMessage()); }
    }

    @FXML
    private void handleLast() {
        try { if (rs != null && rs.last()) { displayCurrentRecord(); } } catch (SQLException e) { lblStatus.setText("Error: " + e.getMessage()); }
    }

    // --- CRUD COMMAND HANDLERS ---

    @FXML
    private void handleNew() {
        clearFields();
        txtFlightCode.setText("New Record");
        isAddingNew = true;
        setEditingMode(true);
        setNavigationMode(false);
        btnSave.setDisable(true);
        btnAdd.setDisable(false);
        lblStatus.setText("Enter new flight details. Click 'Add' when finished.");
    }

    @FXML
    private void handleAdd() {
        if (!isAddingNew) return;

        int ecoSeats, exeSeats;
        LocalTime departureTime;
        LocalTime arrivalTime;

        try {
            // Validate and parse inputs
            departureTime = LocalTime.parse(txtDepartureTime.getText());
            arrivalTime = LocalTime.parse(txtArrivalTime.getText());
            ecoSeats = Integer.parseInt(txtEcoSeats.getText());
            exeSeats = Integer.parseInt(txtExeSeats.getText());
        } catch (DateTimeParseException e) {
            lblStatus.setText("Error: Departure/Arrival time must be in HH:MM:SS format.");
            return;
        } catch (NumberFormatException e) {
            lblStatus.setText("Error: Seats must be valid numbers.");
            return;
        }

        // Finalized INSERT statement (6 columns: F_NAME, ROUTE, D_TIME, A_TIME, T_ECO_SEATNO, T_EXE_SEATNO)
        String insertSql = "INSERT INTO " + TABLE_NAME + " (F_NAME, ROUTE, D_TIME, A_TIME, T_ECO_SEATNO, T_EXE_SEATNO) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement insertPstmt = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
            insertPstmt.setString(1, txtFlightName.getText());
            insertPstmt.setString(2, txtRoute.getText());

            // FIX: Use setObject with LocalTime for TIME columns
            insertPstmt.setObject(3, departureTime);
            insertPstmt.setObject(4, arrivalTime);

            insertPstmt.setInt(5, ecoSeats);
            insertPstmt.setInt(6, exeSeats);

            int affectedRows = insertPstmt.executeUpdate();

            if (affectedRows > 0) {
                try (ResultSet generatedKeys = insertPstmt.getGeneratedKeys()) {
                    if (generatedKeys.next()) {
                        int newCode = generatedKeys.getInt(1);
                        lblStatus.setText("New flight added successfully! Code: " + newCode);
                        loadInitialData();
                        rs.last();
                        displayCurrentRecord();
                    }
                }
            }

            isAddingNew = false;
            setEditingMode(false);
            setNavigationMode(true);
            btnAdd.setDisable(true);
            btnSave.setDisable(false);

        } catch (SQLException e) {
            lblStatus.setText("Database error during Add: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void handleSave() {
        setEditingMode(true);
        setNavigationMode(false);
        btnUpdate.setDisable(false);
        btnSave.setDisable(true);
        lblStatus.setText("Editing record F_CODE: " + txtFlightCode.getText() + ". Click 'Update' to confirm changes.");
    }

    @FXML
    private void handleUpdate() {
        int flightCode, ecoSeats, exeSeats;
        LocalTime departureTime;
        LocalTime arrivalTime;

        try {
            flightCode = Integer.parseInt(txtFlightCode.getText());

            // Validate and parse inputs
            departureTime = LocalTime.parse(txtDepartureTime.getText());
            arrivalTime = LocalTime.parse(txtArrivalTime.getText());

            ecoSeats = Integer.parseInt(txtEcoSeats.getText());
            exeSeats = Integer.parseInt(txtExeSeats.getText());
        } catch (DateTimeParseException e) {
            lblStatus.setText("Error: Departure/Arrival time must be in HH:MM:SS format.");
            return;
        } catch (NumberFormatException e) {
            lblStatus.setText("Error: Invalid ID or seats must be numbers.");
            return;
        }

        // Finalized UPDATE statement (6 columns in SET clause, 1 in WHERE clause)
        String updateSql = "UPDATE " + TABLE_NAME + " SET F_NAME=?, ROUTE=?, D_TIME=?, A_TIME=?, T_ECO_SEATNO=?, T_EXE_SEATNO=? WHERE F_CODE=?";
        try (PreparedStatement updatePstmt = conn.prepareStatement(updateSql)) {
            updatePstmt.setString(1, txtFlightName.getText());
            updatePstmt.setString(2, txtRoute.getText());

            // FIX: Use setObject with LocalTime for TIME columns
            updatePstmt.setObject(3, departureTime);
            updatePstmt.setObject(4, arrivalTime);

            updatePstmt.setInt(5, ecoSeats);
            updatePstmt.setInt(6, exeSeats);
            updatePstmt.setInt(7, flightCode);

            int affectedRows = updatePstmt.executeUpdate();

            if (affectedRows > 0) {
                lblStatus.setText("Flight record F_CODE: " + flightCode + " updated successfully.");
                loadInitialData();
            } else {
                lblStatus.setText("Error: No record found or updated for F_CODE: " + flightCode);
            }
            setEditingMode(false);
            setNavigationMode(true);
            btnSave.setDisable(false);

        } catch (SQLException e) {
            lblStatus.setText("Database error during Update: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void handleDelete() {
        if (txtFlightCode.getText().isEmpty() || txtFlightCode.getText().equals("New Record")) {
            lblStatus.setText("No record selected for deletion.");
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Confirm Deletion");
        confirmation.setHeaderText("Delete Flight Record " + txtFlightCode.getText() + "?");
        confirmation.setContentText("Are you sure you want to permanently delete this flight record?");

        Optional<ButtonType> result = confirmation.showAndWait();

        if (result.isPresent() && result.get() == ButtonType.OK) {
            String deleteSql = "DELETE FROM " + TABLE_NAME + " WHERE F_CODE=?";
            try (PreparedStatement deletePstmt = conn.prepareStatement(deleteSql)) {
                int flightCode = Integer.parseInt(txtFlightCode.getText());
                deletePstmt.setInt(1, flightCode);

                int affectedRows = deletePstmt.executeUpdate();

                if (affectedRows > 0) {
                    lblStatus.setText("Flight record F_CODE: " + flightCode + " deleted successfully.");
                    loadInitialData();
                } else {
                    lblStatus.setText("Error: No record found or deleted for F_CODE: " + flightCode);
                }

            } catch (SQLException | NumberFormatException e) {
                lblStatus.setText("Error during Delete: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
}