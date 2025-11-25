package com.example.demo20;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import java.sql.*;
import java.util.Optional;

public class FleetController {

    // --- FXML ELEMENTS ---
    @FXML private TextField txtAircraftModel; // PK (NO_AIRCRAFT)
    @FXML private TextField txtClubCapacity;
    @FXML private TextField txtEcoCapacity;
    @FXML private TextField txtEngineType;
    @FXML private TextField txtCruiseSpeed;
    @FXML private TextField txtAirLength;
    @FXML private TextField txtWingSpan;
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

    // Table Name
    private static final String TABLE_NAME = "fleetinformation";

    // Primary Key Column Name
    private static final String PK_COLUMN = "NO_AIRCRAFT";

    // --- STATUS DISPLAY METHODS ---

    private void setStatus(String msg, String color) {
        lblStatus.setText(msg);
        if (color == null || color.isEmpty() || color.equalsIgnoreCase("black")) {
            lblStatus.setStyle("-fx-text-fill: black; -fx-font-weight: normal;");
        } else {
            lblStatus.setStyle("-fx-text-fill: " + color + "; -fx-font-weight: bold;");
        }
    }

    private void showSuccess(String msg) { setStatus(msg, "#388e3c"); }
    private void showError(String msg) { setStatus(msg, "#d32f2f"); }
    private void showInfo(String msg) { setStatus(msg, "black"); }

    // --- INITIALIZATION ---
    @FXML
    public void initialize() {
        setEditingMode(false);
        setNavigationMode(true);
        btnAdd.setDisable(true);

        try {
            // NOTE: You must ensure DatabaseInitializer has created the FLEETINFORMATION table!
            conn = DatabaseConnection.getConnection();
            showSuccess("Database connection successful.");
            loadInitialData();
        } catch (SQLException e) {
            showError("Database Connection Error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void loadInitialData() {
        String sql = "SELECT * FROM " + TABLE_NAME + " ORDER BY " + PK_COLUMN + " ASC";
        try {
            pstmt = conn.prepareStatement(sql, ResultSet.TYPE_SCROLL_INSENSITIVE, ResultSet.CONCUR_UPDATABLE);
            rs = pstmt.executeQuery();
            if (rs.next()) {
                displayCurrentRecord();
                setNavigationMode(true);
            } else {
                showInfo("No fleet records found. Click 'New' to add one.");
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
        txtAircraftModel.setText(rs.getString(PK_COLUMN));
        txtClubCapacity.setText(String.valueOf(rs.getInt("CLUB_PRE_CAPACITY")));
        txtEcoCapacity.setText(String.valueOf(rs.getInt("ECO_CAPACITY")));
        txtEngineType.setText(rs.getString("ENGINE_TYPE"));
        txtCruiseSpeed.setText(rs.getString("CRUISESPEED"));
        txtAirLength.setText(rs.getString("AIR_LENGTH"));
        txtWingSpan.setText(rs.getString("WING_SPAM"));
        showInfo("Displaying record: " + rs.getString(PK_COLUMN));
    }

    private void clearFields() {
        txtAircraftModel.setText("");
        txtClubCapacity.setText("");
        txtEcoCapacity.setText("");
        txtEngineType.setText("");
        txtCruiseSpeed.setText("");
        txtAirLength.setText("");
        txtWingSpan.setText("");
    }

    private void setEditingMode(boolean isEditing) {
        // PK (Aircraft Model) is editable only when adding a NEW record
        txtAircraftModel.setEditable(isAddingNew);

        txtClubCapacity.setEditable(isEditing || isAddingNew);
        txtEcoCapacity.setEditable(isEditing || isAddingNew);
        txtEngineType.setEditable(isEditing || isAddingNew);
        txtCruiseSpeed.setEditable(isEditing || isAddingNew);
        txtAirLength.setEditable(isEditing || isAddingNew);
        txtWingSpan.setEditable(isEditing || isAddingNew);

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
        isAddingNew = true;
        setEditingMode(true);
        setNavigationMode(false);
        btnSave.setDisable(true);
        btnAdd.setDisable(false);
        txtAircraftModel.requestFocus();
        showInfo("Enter new aircraft details. Click 'Add' when finished.");
    }

    @FXML
    private void handleAdd() {
        if (!isAddingNew) return;

        int clubCapacity, ecoCapacity;

        // --- INPUT RETRIEVAL ---
        String model = txtAircraftModel.getText() == null ? "" : txtAircraftModel.getText().trim();
        String clubCapText = txtClubCapacity.getText() == null ? "" : txtClubCapacity.getText().trim();
        String ecoCapText = txtEcoCapacity.getText() == null ? "" : txtEcoCapacity.getText().trim();
        String engineType = txtEngineType.getText() == null ? "" : txtEngineType.getText().trim();
        String cruiseSpeed = txtCruiseSpeed.getText() == null ? "" : txtCruiseSpeed.getText().trim();
        String airLength = txtAirLength.getText() == null ? "" : txtAirLength.getText().trim();
        String wingSpan = txtWingSpan.getText() == null ? "" : txtWingSpan.getText().trim();


        // Input Validation (All fields must be filled for this table)
        if (model.isEmpty() || clubCapText.isEmpty() || ecoCapText.isEmpty() || engineType.isEmpty() ||
                cruiseSpeed.isEmpty() || airLength.isEmpty() || wingSpan.isEmpty()) {
            showError("Error: All fields must be filled.");
            return;
        }

        try {
            // Validate and parse numerical inputs
            clubCapacity = Integer.parseInt(clubCapText);
            ecoCapacity = Integer.parseInt(ecoCapText);

            if (clubCapacity < 0 || ecoCapacity < 0) {
                showError("Error: Capacities cannot be negative.");
                return;
            }

        } catch (NumberFormatException e) {
            showError("Error: Capacities must be valid numbers.");
            return;
        }

        // Finalized INSERT statement (7 columns)
        String insertSql = "INSERT INTO " + TABLE_NAME + " (" + PK_COLUMN + ", CLUB_PRE_CAPACITY, ECO_CAPACITY, ENGINE_TYPE, CRUISESPEED, AIR_LENGTH, WING_SPAM) VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement insertPstmt = conn.prepareStatement(insertSql)) {

            insertPstmt.setString(1, model);
            insertPstmt.setInt(2, clubCapacity);
            insertPstmt.setInt(3, ecoCapacity);
            insertPstmt.setString(4, engineType);
            insertPstmt.setString(5, cruiseSpeed);
            insertPstmt.setString(6, airLength);
            insertPstmt.setString(7, wingSpan);

            int affectedRows = insertPstmt.executeUpdate();

            if (affectedRows > 0) {
                showSuccess("New fleet record (" + model + ") added successfully!");
                loadInitialData();
                // Re-positioning is tricky without auto-generated key, but loadInitialData sets to the first record.
            } else {
                showError("Add failed: No rows were inserted.");
            }

            isAddingNew = false;
            setEditingMode(false);
            setNavigationMode(true);
            btnAdd.setDisable(true);
            btnSave.setDisable(false);

        } catch (SQLException e) {
            if (e.getSQLState().equals("23505")) { // PostgreSQL unique violation code
                showError("Error: Aircraft Model " + model + " already exists.");
            } else {
                showError("Database error during Add: " + e.getMessage());
            }
            e.printStackTrace();
        }
    }

    @FXML
    private void handleSave() {
        if (rs == null) {
            showError("No record loaded to save.");
            return;
        }
        isAddingNew = false; // Ensure this is false for editing
        setEditingMode(true);
        setNavigationMode(false);
        btnUpdate.setDisable(false);
        btnSave.setDisable(true);
        showInfo("Editing record: " + txtAircraftModel.getText() + ". Click 'Update' to confirm changes.");
    }

    @FXML
    private void handleUpdate() {

        // --- INPUT RETRIEVAL ---
        String model = txtAircraftModel.getText() == null ? "" : txtAircraftModel.getText().trim();
        String clubCapText = txtClubCapacity.getText() == null ? "" : txtClubCapacity.getText().trim();
        String ecoCapText = txtEcoCapacity.getText() == null ? "" : txtEcoCapacity.getText().trim();
        String engineType = txtEngineType.getText() == null ? "" : txtEngineType.getText().trim();
        String cruiseSpeed = txtCruiseSpeed.getText() == null ? "" : txtCruiseSpeed.getText().trim();
        String airLength = txtAirLength.getText() == null ? "" : txtAirLength.getText().trim();
        String wingSpan = txtWingSpan.getText() == null ? "" : txtWingSpan.getText().trim();

        int clubCapacity, ecoCapacity;

        if (model.isEmpty()) {
            showError("Error: Invalid fleet record selected for update.");
            return;
        }

        // Check 2: All Fields Filled
        if (clubCapText.isEmpty() || ecoCapText.isEmpty() || engineType.isEmpty() ||
                cruiseSpeed.isEmpty() || airLength.isEmpty() || wingSpan.isEmpty()) {
            showError("Error: All fields must be filled for update.");
            return;
        }

        try {
            clubCapacity = Integer.parseInt(clubCapText);
            ecoCapacity = Integer.parseInt(ecoCapText);

            if (clubCapacity < 0 || ecoCapacity < 0) {
                showError("Error: Capacities cannot be negative.");
                return;
            }

        } catch (NumberFormatException e) {
            showError("Error: Capacities must be valid numbers.");
            return;
        }

        // Finalized UPDATE statement
        String updateSql = "UPDATE " + TABLE_NAME + " SET CLUB_PRE_CAPACITY=?, ECO_CAPACITY=?, ENGINE_TYPE=?, CRUISESPEED=?, AIR_LENGTH=?, WING_SPAM=? WHERE " + PK_COLUMN + "=?";
        try (PreparedStatement updatePstmt = conn.prepareStatement(updateSql)) {

            updatePstmt.setInt(1, clubCapacity);
            updatePstmt.setInt(2, ecoCapacity);
            updatePstmt.setString(3, engineType);
            updatePstmt.setString(4, cruiseSpeed);
            updatePstmt.setString(5, airLength);
            updatePstmt.setString(6, wingSpan);
            updatePstmt.setString(7, model);

            int affectedRows = updatePstmt.executeUpdate();

            if (affectedRows > 0) {
                showSuccess("Fleet record (" + model + ") updated successfully.");
                loadInitialData();
            } else {
                showError("Error: No record found or updated for Model: " + model);
            }
            setEditingMode(false);
            setNavigationMode(true);
            btnSave.setDisable(false);

        } catch (SQLException e) {
            showError("Database error during Update: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void handleDelete() {
        String model = txtAircraftModel.getText() == null ? "" : txtAircraftModel.getText().trim();

        if (model.isEmpty()) {
            showError("No record selected for deletion.");
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Confirm Deletion");
        confirmation.setHeaderText("Delete Fleet Record: " + model + "?");
        confirmation.setContentText("Are you sure you want to permanently delete this aircraft model?");

        Optional<ButtonType> result = confirmation.showAndWait();

        if (result.isPresent() && result.get() == ButtonType.OK) {
            String deleteSql = "DELETE FROM " + TABLE_NAME + " WHERE " + PK_COLUMN + "=?";
            try (PreparedStatement deletePstmt = conn.prepareStatement(deleteSql)) {
                deletePstmt.setString(1, model);

                int affectedRows = deletePstmt.executeUpdate();

                if (affectedRows > 0) {
                    showSuccess("Fleet record (" + model + ") deleted successfully.");
                    loadInitialData(); // Reload data
                } else {
                    showError("Error: No record found or deleted for Model: " + model);
                }

            } catch (SQLException e) {
                showError("Error during Delete: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
}