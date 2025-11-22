package com.example.demo20;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import java.sql.*;
import java.util.Optional;

public class FleetController {

    // --- FXML ELEMENTS ---
    @FXML private TextField txtAircraftNo;
    @FXML private TextField txtClubPreCapacity;
    @FXML private TextField txtEcoCapacity;
    @FXML private TextField txtEngineType;
    @FXML private TextField txtCruiseSpeed;
    @FXML private TextField txtAirLength;
    @FXML private TextField txtWingSpam;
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

    private static final String TABLE_NAME = "FLEETINFORMATION";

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
        String sql = "SELECT * FROM " + TABLE_NAME + " ORDER BY NO_AIRCRAFT ASC";
        try {
            pstmt = conn.prepareStatement(sql, ResultSet.TYPE_SCROLL_INSENSITIVE, ResultSet.CONCUR_UPDATABLE);
            rs = pstmt.executeQuery();
            if (rs.next()) {
                displayCurrentRecord();
            } else {
                lblStatus.setText("No fleet records found. Click 'New' to add one.");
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
        txtAircraftNo.setText(rs.getString("NO_AIRCRAFT"));
        txtClubPreCapacity.setText(String.valueOf(rs.getInt("CLUB_PRE_CAPACITY")));
        txtEcoCapacity.setText(String.valueOf(rs.getInt("ECO_CAPACITY")));
        txtEngineType.setText(rs.getString("ENGINE_TYPE"));
        txtCruiseSpeed.setText(rs.getString("CRUISESPEED"));
        txtAirLength.setText(rs.getString("AIR_LENGTH"));
        txtWingSpam.setText(rs.getString("WING_SPAM"));
        lblStatus.setText("Displaying aircraft: " + rs.getString("NO_AIRCRAFT"));
    }

    private void clearFields() {
        txtAircraftNo.setText("");
        txtClubPreCapacity.setText("");
        txtEcoCapacity.setText("");
        txtEngineType.setText("");
        txtCruiseSpeed.setText("");
        txtAirLength.setText("");
        txtWingSpam.setText("");
    }

    private void setEditingMode(boolean isEditing) {
        // Only AircraftNo is disabled in edit mode because it's the primary key
        txtAircraftNo.setEditable(isAddingNew);

        txtClubPreCapacity.setEditable(isEditing);
        txtEcoCapacity.setEditable(isEditing);
        txtEngineType.setEditable(isEditing);
        txtCruiseSpeed.setEditable(isEditing);
        txtAirLength.setEditable(isEditing);
        txtWingSpam.setEditable(isEditing);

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
        isAddingNew = true;
        setEditingMode(true);
        setNavigationMode(false);
        btnSave.setDisable(true);
        btnAdd.setDisable(false);
        lblStatus.setText("Enter new aircraft details. Click 'Add' when finished. Aircraft No must be unique.");
        txtAircraftNo.requestFocus();
    }

    @FXML
    private void handleAdd() {
        if (!isAddingNew) return;

        int clubCapacity, ecoCapacity;

        if (txtAircraftNo.getText().trim().isEmpty()) {
            lblStatus.setText("Error: Aircraft Number cannot be empty.");
            return;
        }

        try {
            clubCapacity = Integer.parseInt(txtClubPreCapacity.getText());
            ecoCapacity = Integer.parseInt(txtEcoCapacity.getText());
        } catch (NumberFormatException e) {
            lblStatus.setText("Error: Capacities must be valid numbers.");
            return;
        }

        String insertSql = "INSERT INTO " + TABLE_NAME + " (NO_AIRCRAFT, CLUB_PRE_CAPACITY, ECO_CAPACITY, ENGINE_TYPE, CRUISESPEED, AIR_LENGTH, WING_SPAM) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement insertPstmt = conn.prepareStatement(insertSql)) {
            insertPstmt.setString(1, txtAircraftNo.getText().trim());
            insertPstmt.setInt(2, clubCapacity);
            insertPstmt.setInt(3, ecoCapacity);
            insertPstmt.setString(4, txtEngineType.getText());
            insertPstmt.setString(5, txtCruiseSpeed.getText());
            insertPstmt.setString(6, txtAirLength.getText());
            insertPstmt.setString(7, txtWingSpam.getText());

            insertPstmt.executeUpdate();

            lblStatus.setText("New aircraft added successfully! No: " + txtAircraftNo.getText());

            // Reload data and move to the new record
            loadInitialData();

            isAddingNew = false;
            setEditingMode(false);
            setNavigationMode(true);
            btnAdd.setDisable(true);
            btnSave.setDisable(false);

        } catch (SQLException e) {
            if (e.getSQLState().equals("23505")) { // Unique violation error code
                lblStatus.setText("Error: Aircraft Number already exists.");
            } else {
                lblStatus.setText("Database error during Add: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    @FXML
    private void handleSave() {
        setEditingMode(true);
        setNavigationMode(false);
        btnUpdate.setDisable(false);
        btnSave.setDisable(true);
        lblStatus.setText("Editing aircraft: " + txtAircraftNo.getText() + ". Click 'Update' to confirm changes.");
    }

    @FXML
    private void handleUpdate() {
        String aircraftNo = txtAircraftNo.getText();
        int clubCapacity, ecoCapacity;

        try {
            clubCapacity = Integer.parseInt(txtClubPreCapacity.getText());
            ecoCapacity = Integer.parseInt(txtEcoCapacity.getText());
        } catch (NumberFormatException e) {
            lblStatus.setText("Error: Capacities must be valid numbers.");
            return;
        }

        // UPDATE statement
        String updateSql = "UPDATE " + TABLE_NAME + " SET CLUB_PRE_CAPACITY=?, ECO_CAPACITY=?, ENGINE_TYPE=?, CRUISESPEED=?, AIR_LENGTH=?, WING_SPAM=? WHERE NO_AIRCRAFT=?";
        try (PreparedStatement updatePstmt = conn.prepareStatement(updateSql)) {
            updatePstmt.setInt(1, clubCapacity);
            updatePstmt.setInt(2, ecoCapacity);
            updatePstmt.setString(3, txtEngineType.getText());
            updatePstmt.setString(4, txtCruiseSpeed.getText());
            updatePstmt.setString(5, txtAirLength.getText());
            updatePstmt.setString(6, txtWingSpam.getText());
            updatePstmt.setString(7, aircraftNo);

            int affectedRows = updatePstmt.executeUpdate();

            if (affectedRows > 0) {
                lblStatus.setText("Aircraft record " + aircraftNo + " updated successfully.");
                loadInitialData();
            } else {
                lblStatus.setText("Error: No record found or updated for aircraft " + aircraftNo);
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
        String aircraftNo = txtAircraftNo.getText();
        if (aircraftNo.isEmpty()) {
            lblStatus.setText("No record selected for deletion.");
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Confirm Deletion");
        confirmation.setHeaderText("Delete Aircraft Record " + aircraftNo + "?");
        confirmation.setContentText("Are you sure you want to permanently delete this aircraft from the fleet?");

        Optional<ButtonType> result = confirmation.showAndWait();

        if (result.isPresent() && result.get() == ButtonType.OK) {
            String deleteSql = "DELETE FROM " + TABLE_NAME + " WHERE NO_AIRCRAFT=?";
            try (PreparedStatement deletePstmt = conn.prepareStatement(deleteSql)) {
                deletePstmt.setString(1, aircraftNo);

                int affectedRows = deletePstmt.executeUpdate();

                if (affectedRows > 0) {
                    lblStatus.setText("Aircraft record " + aircraftNo + " deleted successfully.");
                    loadInitialData();
                } else {
                    lblStatus.setText("Error: No record found or deleted for aircraft " + aircraftNo);
                }

            } catch (SQLException e) {
                lblStatus.setText("Error during Delete: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
}