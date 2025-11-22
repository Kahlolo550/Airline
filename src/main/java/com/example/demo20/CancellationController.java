package com.example.demo20;

import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class CancellationController {

    // --- FXML ELEMENTS FOR TABLE LOOKUP ---
    @FXML private TextField txtSearchFilter;
    @FXML private TableView<ReservationRow> reservationTable;
    @FXML private TableColumn<ReservationRow, Integer> colReservationId;
    @FXML private TableColumn<ReservationRow, Integer> colCustomerId;
    @FXML private TableColumn<ReservationRow, String> colPassengerName;
    @FXML private TableColumn<ReservationRow, String> colTravelDate;
    @FXML private TableColumn<ReservationRow, Double> colFare;


    // --- FXML ELEMENTS FOR CANCELLATION DETAILS ---
    @FXML private DatePicker dpCurrentDate;
    @FXML private VBox detailsContainer;
    @FXML private VBox cancellationContainer;
    @FXML private Label lblPassengerName;
    @FXML private Label lblOriginalFare;
    @FXML private Label lblTravelDate;
    @FXML private Label lblDaysLeft;
    @FXML private Label lblCancellationPercent;
    @FXML private Label lblRefundAmount;
    @FXML private Label lblStatus;

    // --- PRIVATE FIELDS ---
    private ObservableList<ReservationRow> masterData = FXCollections.observableArrayList();
    private FilteredList<ReservationRow> filteredData;
    private double originalFare;
    private LocalDate travelDate;
    private int reservationIdToCancel;
    private int customerId;
    private String seatType; // Holds the seat type (e.g., "Economy Window")
    private int flightCode; // Stores Flight Code

    // --- INITIALIZATION ---
    @FXML
    public void initialize() {
        dpCurrentDate.setValue(LocalDate.now());
        detailsContainer.setVisible(false);
        cancellationContainer.setVisible(false);

        // 1. Setup Table Columns
        colReservationId.setCellValueFactory(new PropertyValueFactory<>("reservationId"));
        colCustomerId.setCellValueFactory(new PropertyValueFactory<>("customerId"));
        colPassengerName.setCellValueFactory(new PropertyValueFactory<>("passengerName"));
        colTravelDate.setCellValueFactory(new PropertyValueFactory<>("travelDate"));
        colFare.setCellValueFactory(new PropertyValueFactory<>("farePaid"));

        // 2. Load Data and Setup Filtering
        loadReservationData();
        setupSearchFilter();

        // 3. Prevent direct editing of TableView
        reservationTable.setEditable(false);
    }

    private void loadReservationData() {
        masterData.clear();
        lblStatus.setText("Loading data...");

        // NOTE: Assuming the Reservation ID (PNR) is cust_code.
        String sql = "SELECT cust_code, cust_code as CUST_ID_ALIAS, cust_name, t_date, fare_paid FROM customer_details WHERE status IS NULL OR status != 'Cancelled'";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            int count = 0;
            while (rs.next()) {
                masterData.add(new ReservationRow(
                        rs.getInt("cust_code"),
                        rs.getInt("CUST_ID_ALIAS"),
                        rs.getString("cust_name"),
                        rs.getDate("t_date").toLocalDate(),
                        rs.getDouble("fare_paid")
                ));
                count++;
            }

            if (count > 0) {
                lblStatus.setText("Successfully loaded " + count + " active reservations.");
            } else {
                lblStatus.setText("No active reservations found in the database.");
            }

        } catch (SQLException e) {
            lblStatus.setText("Database error: Could not load reservations. Check console for SQL details.");
            System.err.println("SQL Error during table load: " + e.getMessage());
        }
    }

    private void setupSearchFilter() {
        filteredData = new FilteredList<>(masterData, p -> true);

        txtSearchFilter.textProperty().addListener((observable, oldValue, newValue) -> {
            filteredData.setPredicate(reservation -> {
                if (newValue == null || newValue.isEmpty()) {
                    return true;
                }

                String lowerCaseFilter = newValue.toLowerCase();

                return String.valueOf(reservation.getReservationId()).contains(lowerCaseFilter) ||
                        String.valueOf(reservation.getCustomerId()).contains(lowerCaseFilter) ||
                        reservation.getPassengerName().toLowerCase().contains(lowerCaseFilter);
            });
        });

        SortedList<ReservationRow> sortedData = new SortedList<>(filteredData);
        sortedData.comparatorProperty().bind(reservationTable.comparatorProperty());
        reservationTable.setItems(sortedData);
    }

    // --- EVENT HANDLERS ---

    @FXML
    private void handleSelectReservation() {
        ReservationRow selected = reservationTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            lblStatus.setText("Error: Please select a reservation (PNR) from the table.");
            return;
        }

        reservationIdToCancel = selected.getReservationId();
        customerId = selected.getCustomerId();

        handleFetchDetails(reservationIdToCancel);
    }

    private void handleFetchDetails(int reservationId) {
        lblStatus.setText("");

        // Assuming F_CODE exists in the 'customer_details' table.
        String sql = "SELECT cust_name, fare_paid, t_date, seat_type, cust_code, f_code FROM customer_details WHERE cust_code = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, reservationId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                originalFare = rs.getDouble("fare_paid");
                travelDate = rs.getDate("t_date").toLocalDate();
                seatType = rs.getString("seat_type");
                customerId = rs.getInt("cust_code");
                flightCode = rs.getInt("f_code"); // Fetch Flight Code

                lblPassengerName.setText(rs.getString("cust_name"));
                lblOriginalFare.setText(String.format("M %.2f", originalFare));
                lblTravelDate.setText(travelDate.toString());

                detailsContainer.setVisible(true);
                cancellationContainer.setVisible(false);
                lblStatus.setText("Details fetched successfully. Proceed to calculate cancellation.");

            } else {
                lblStatus.setText("Error: Reservation details not found for ID: " + reservationId);
                detailsContainer.setVisible(false);
                cancellationContainer.setVisible(false);
            }

        } catch (SQLException e) {
            lblStatus.setText("Database error: Could not fetch reservation details.");
            System.err.println("SQL Error during fetch: " + e.getMessage());
        }
    }


    @FXML
    private void handleCalculateCancellation() {
        if (travelDate == null) {
            lblStatus.setText("Please select a reservation and fetch details first.");
            return;
        }

        LocalDate currentDate = dpCurrentDate.getValue();
        if (currentDate.isAfter(travelDate)) {
            lblStatus.setText("Cancellation is not possible. The flight date has passed.");
            return;
        }

        long daysLeft = ChronoUnit.DAYS.between(currentDate, travelDate);
        double cancellationFeePercent;

        // Cancellation Fee Logic
        if (daysLeft >= 7) {
            cancellationFeePercent = 0.10;
        } else if (daysLeft >= 3) {
            cancellationFeePercent = 0.25;
        } else if (daysLeft >= 1) {
            cancellationFeePercent = 0.50;
        } else { // Less than 1 day (0 days)
            cancellationFeePercent = 0.75;
        }

        double cancellationFee = originalFare * cancellationFeePercent;
        double refundAmount = originalFare - cancellationFee;

        lblDaysLeft.setText(String.valueOf(daysLeft));
        lblCancellationPercent.setText(String.format("%.0f%%", cancellationFeePercent * 100));
        lblRefundAmount.setText(String.format("M %.2f", refundAmount));

        cancellationContainer.setVisible(true);
        lblStatus.setText("Cancellation calculated. Confirm to proceed with refund.");
    }

    @FXML
    private void handleConfirmCancellation() {
        if (!cancellationContainer.isVisible() || originalFare == 0) {
            lblStatus.setText("Please calculate the cancellation amount first.");
            return;
        }
        if (reservationIdToCancel == 0) {
            lblStatus.setText("Internal error: No reservation selected for cancellation.");
            return;
        }
        if (flightCode == 0) {
            lblStatus.setText("Internal error: Flight Code is missing. Cannot free seat.");
            return;
        }

        double basicAmount = originalFare;

        double refundAmount;
        try {
            // Safely parse the refund amount from the label text
            refundAmount = Double.parseDouble(lblRefundAmount.getText().replace("M ", "").replace(",", ""));
        } catch (NumberFormatException e) {
            lblStatus.setText("Error parsing refund amount from label.");
            return;
        }

        double cancelAmount = basicAmount - refundAmount;
        long daysLeft = Long.parseLong(lblDaysLeft.getText());

        // Determine the class based on seatType (e.g., "Economy Window" -> "Economy")
        String reservedClass = seatType != null ? seatType.split(" ")[0] : "";
        boolean isBusiness = reservedClass.equalsIgnoreCase("Business");
        boolean isWaitlist = seatType != null && seatType.equalsIgnoreCase("WAITLIST");

        // SQL 1: Mark the reservation as cancelled.
        String updateSql = "UPDATE customer_details SET status = 'Cancelled' WHERE cust_code = ?";

        // SQL 2: Insert into CANCELATION log table.
        String insertSql = "INSERT INTO CANCELATION (CUST_CODE, CLASS, S_NO, DAYS_LEFT, HOURS_LEFT, BASIC_AMMOUNT, CANCEL_AMMOUNT) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";

        // FIX: Declare Connection outside the try block
        Connection conn = null;

        try {
            conn = DatabaseConnection.getConnection(); // Initialize connection
            conn.setAutoCommit(false); // Start transaction

            // 1. Insert cancellation record
            try (PreparedStatement pstmt = conn.prepareStatement(insertSql)) {

                pstmt.setInt(1, customerId);
                pstmt.setString(2, reservedClass);
                pstmt.setObject(3, null); // S_NO (assuming this is seat number, which might be complex to store)
                pstmt.setLong(4, daysLeft);
                pstmt.setObject(5, null);
                pstmt.setDouble(6, basicAmount);
                pstmt.setDouble(7, cancelAmount);

                pstmt.executeUpdate();
            }

            // 2. Free up the reserved seat (if not waitlisted)
            if (!isWaitlist) {
                updateReservedSeatCount(conn, flightCode, travelDate, isBusiness);
            }

            // 3. Update the original reservation status
            try (PreparedStatement updatePstmt = conn.prepareStatement(updateSql)) {
                updatePstmt.setInt(1, reservationIdToCancel);
                updatePstmt.executeUpdate();
            }

            conn.commit(); // Commit transaction

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Success");
            alert.setHeaderText("Cancellation Processed");
            alert.setContentText(String.format("Cancellation for Reservation ID %d recorded. Refund amount: %s", reservationIdToCancel, lblRefundAmount.getText()));
            alert.showAndWait();

            clearForm();
            loadReservationData();

        } catch (SQLException e) {
            // Transaction rollback if an error occurs
            try {
                if (conn != null) {
                    conn.rollback(); // Rollback call
                }
            } catch (SQLException ex) {
                System.err.println("Rollback failed: " + ex.getMessage());
            }
            lblStatus.setText("Database error: Failed to record cancellation and update status. Transaction rolled back.");
            System.err.println("SQL Error during cancellation save/update: " + e.getMessage());
            e.printStackTrace();
        } finally {
            // Ensure the connection is closed
            if (conn != null) {
                try {
                    conn.close();
                } catch (SQLException e) {
                    System.err.println("Error closing connection: " + e.getMessage());
                }
            }
        }
    }

    /**
     * Decrements the reserved seat count for the cancelled flight and class.
     */
    private void updateReservedSeatCount(Connection conn, int fCode, LocalDate tDate, boolean isBusiness) throws SQLException {
        // Decrement the appropriate reserved seat column
        String columnToDecrement = isBusiness ? "T_RES_EXE_SEAT" : "T_RES_ECO_SEAT";

        // Query to decrement the reserved seat count, ensuring it doesn't drop below zero
        String updateSeatSql = "UPDATE public.reserved_seat SET " + columnToDecrement + " = GREATEST(0, " + columnToDecrement + " - 1) "
                + "WHERE F_CODE = ? AND T_DATE = ?";

        try (PreparedStatement pstmt = conn.prepareStatement(updateSeatSql)) {
            pstmt.setInt(1, fCode);
            pstmt.setObject(2, tDate);
            pstmt.executeUpdate();
        }
    }

    private void clearForm() {
        txtSearchFilter.clear();
        reservationTable.getSelectionModel().clearSelection();
        lblStatus.setText("");
        detailsContainer.setVisible(false);
        cancellationContainer.setVisible(false);
        originalFare = 0;
        travelDate = null;
        seatType = null;
        reservationIdToCancel = 0;
        customerId = 0;
        flightCode = 0;
    }


    // --- INNER CLASS FOR TABLEVIEW DATA MODEL ---
    public static class ReservationRow {
        private final SimpleIntegerProperty reservationId;
        private final SimpleIntegerProperty customerId;
        private final SimpleStringProperty passengerName;
        private final SimpleStringProperty travelDate;
        private final SimpleDoubleProperty farePaid;

        public ReservationRow(int reservationId, int customerId, String passengerName, LocalDate travelDate, double farePaid) {
            this.reservationId = new SimpleIntegerProperty(reservationId);
            this.customerId = new SimpleIntegerProperty(customerId);
            this.passengerName = new SimpleStringProperty(passengerName);
            this.travelDate = new SimpleStringProperty(travelDate != null ? travelDate.toString() : "N/A");
            this.farePaid = new SimpleDoubleProperty(farePaid);
        }

        // --- Getters and Property Methods ---
        public int getReservationId() { return reservationId.get(); }
        public SimpleIntegerProperty reservationIdProperty() { return reservationId; }

        public int getCustomerId() { return customerId.get(); }
        public SimpleIntegerProperty customerIdProperty() { return customerId; }

        public String getPassengerName() { return passengerName.get(); }
        public SimpleStringProperty passengerNameProperty() { return passengerName; }

        public String getTravelDate() { return travelDate.get(); }
        public SimpleStringProperty travelDateProperty() { return travelDate; }

        public double getFarePaid() { return farePaid.get(); }
        public SimpleDoubleProperty farePaidProperty() { return farePaid; }
    }
}