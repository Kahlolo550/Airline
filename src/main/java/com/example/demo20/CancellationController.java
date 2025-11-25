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
    private int customerId; // Matches reservationIdToCancel in this schema
    private String seatType;
    private int flightCode = 0; // Flight code must be managed separately in this schema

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
        setStatus("Loading data...", null);

        // QUERY FIX: Query the correct columns from the customer_details table (PNR is cust_code in this schema).
        String sql = "SELECT cust_code, cust_name, t_date, fare_paid FROM public.customer_details WHERE status IS NULL OR status != 'Cancelled'";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            int count = 0;
            while (rs.next()) {
                // cust_code serves as both Reservation ID (PNR) and Customer ID in this schema
                masterData.add(new ReservationRow(
                        rs.getInt("cust_code"),
                        rs.getInt("cust_code"),
                        rs.getString("cust_name"),
                        rs.getDate("t_date").toLocalDate(),
                        rs.getDouble("fare_paid")
                ));
                count++;
            }

            if (count > 0) {
                setStatus("Successfully loaded " + count + " active reservations.", "status-success");
            } else {
                setStatus("No active reservations found in the database.", "status-warning");
            }

        } catch (SQLException e) {
            setStatus("Database error: Could not load reservations.", "status-error");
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
            setStatus("Error: Please select a reservation (PNR) from the table.", "status-warning");
            return;
        }

        reservationIdToCancel = selected.getReservationId();
        customerId = selected.getCustomerId();

        handleFetchDetails(reservationIdToCancel);
    }

    private void handleFetchDetails(int reservationId) {
        setStatus("", null);

        // QUERY FIX: Use correct columns from customer_details. F_CODE must be hardcoded/defaulted or obtained via a complex join
        // since it is not present in customer_details. Using placeholder F_CODE 101 for seat freeing logic.
        String sql = "SELECT cust_name, fare_paid, t_date, seat_type, cust_code FROM public.customer_details WHERE cust_code = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, reservationId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                originalFare = rs.getDouble("fare_paid");
                travelDate = rs.getDate("t_date").toLocalDate();
                seatType = rs.getString("seat_type");
                customerId = rs.getInt("cust_code");
                flightCode = 101; // PLACEHOLDER: Assuming F_CODE 101 for the seat freeing logic later

                lblPassengerName.setText(rs.getString("cust_name"));
                lblOriginalFare.setText(String.format("M %.2f", originalFare));
                lblTravelDate.setText(travelDate.toString());

                detailsContainer.setVisible(true);
                cancellationContainer.setVisible(false);
                setStatus("Details fetched successfully. Proceed to calculate cancellation.", "status-success");

            } else {
                setStatus("Error: Reservation details not found for ID: " + reservationId, "status-error");
                detailsContainer.setVisible(false);
                cancellationContainer.setVisible(false);
            }

        } catch (SQLException e) {
            setStatus("Database error: Could not fetch reservation details.", "status-error");
            System.err.println("SQL Error during fetch: " + e.getMessage());
        }
    }


    @FXML
    private void handleCalculateCancellation() {
        if (travelDate == null) {
            setStatus("Please select a reservation and fetch details first.", "status-warning");
            return;
        }

        LocalDate currentDate = dpCurrentDate.getValue();
        if (currentDate.isAfter(travelDate)) {
            setStatus("Cancellation is not possible. The flight date has passed.", "status-warning");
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
        setStatus("Cancellation calculated. Confirm to proceed with refund.", "status-success");
    }

    @FXML
    private void handleConfirmCancellation() {
        if (!cancellationContainer.isVisible() || originalFare == 0) {
            setStatus("Please calculate the cancellation amount first.", "status-warning");
            return;
        }
        if (reservationIdToCancel == 0) {
            setStatus("Internal error: No reservation selected for cancellation.", "status-error");
            return;
        }
        if (flightCode == 0) {
            setStatus("Internal error: Flight Code is missing. Cannot free seat.", "status-error");
            return;
        }

        double basicAmount = originalFare;

        double refundAmount;
        try {
            // Safely parse the refund amount from the label text
            refundAmount = Double.parseDouble(lblRefundAmount.getText().replace("M ", "").replace(",", ""));
        } catch (NumberFormatException e) {
            setStatus("Error parsing refund amount from label.", "status-error");
            return;
        }

        double cancelAmount = basicAmount - refundAmount;
        long daysLeft = Long.parseLong(lblDaysLeft.getText());

        // Determine the class based on seatType (Schema only has seat_type)
        String reservedClass = seatType;
        boolean isBusiness = reservedClass.toLowerCase().contains("executive") || reservedClass.toLowerCase().contains("business");
        boolean isWaitlist = reservedClass.equalsIgnoreCase("WAITLIST");

        // SQL 1: Mark the reservation as cancelled in the customer_details table.
        String updateSql = "UPDATE public.customer_details SET status = 'Cancelled' WHERE cust_code = ?";

        // SQL 2: Insert into CANCELATION log table.
        String insertSql = "INSERT INTO public.CANCELATION (CUST_CODE, CLASS, S_NO, DAYS_LEFT, HOURS_LEFT, BASIC_AMMOUNT, CANCEL_AMMOUNT) "
                + "VALUES (?, ?, NULL, ?, NULL, ?, ?)";

        Connection conn = null;

        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            // 1. Insert cancellation record
            try (PreparedStatement pstmt = conn.prepareStatement(insertSql)) {

                pstmt.setInt(1, customerId);
                pstmt.setString(2, reservedClass);
                pstmt.setLong(3, daysLeft);
                pstmt.setDouble(4, basicAmount);
                pstmt.setDouble(5, cancelAmount);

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

            conn.commit();

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Success");
            alert.setHeaderText("Cancellation Processed");
            alert.setContentText(String.format("Cancellation for PNR %d recorded. Refund amount: %s", reservationIdToCancel, lblRefundAmount.getText()));
            alert.showAndWait();

            clearForm();
            loadReservationData();

        } catch (SQLException e) {
            try {
                if (conn != null) {
                    conn.rollback();
                }
            } catch (SQLException ex) {
                System.err.println("Rollback failed: " + ex.getMessage());
            }
            setStatus("Database error: Failed to record cancellation and update status. Transaction rolled back.", "status-error");
            System.err.println("SQL Error during cancellation save/update: " + e.getMessage());
            e.printStackTrace();
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException e) {
                    System.err.println("Error closing connection: " + e.getMessage());
                }
            }
        }
    }

    /**
     * Decrements the reserved seat count for the cancelled flight and class in the RESERVED_SEAT table.
     */
    private void updateReservedSeatCount(Connection conn, int fCode, LocalDate tDate, boolean isBusiness) throws SQLException {
        // Decrement the appropriate reserved seat column
        String columnToDecrement = isBusiness ? "T_RES_EXE_SEAT" : "T_RES_ECO_SEAT";

        // Query targets the RESERVED_SEAT table as defined in your initializer.
        String updateSeatSql = "UPDATE public.RESERVED_SEAT SET " + columnToDecrement + " = GREATEST(0, " + columnToDecrement + " - 1) "
                + "WHERE F_CODE = ? AND T_DATE = ?";

        try (PreparedStatement pstmt = conn.prepareStatement(updateSeatSql)) {
            pstmt.setInt(1, fCode);
            pstmt.setObject(2, tDate);
            pstmt.executeUpdate();
        }
    }

    /**
     * Helper method to set status message and apply CSS styling.
     * @param message The text to display.
     * @param type The CSS class to apply ("status-success", "status-error", "status-warning" or null).
     */
    private void setStatus(String message, String type) {
        lblStatus.setText(message);

        // Clear previous classes
        lblStatus.getStyleClass().removeAll("status-success", "status-error", "status-warning");

        // Apply the new class based on the 'type'
        if (type != null && !type.isEmpty()) {
            lblStatus.getStyleClass().add(type);
        }
    }


    private void clearForm() {
        txtSearchFilter.clear();
        reservationTable.getSelectionModel().clearSelection();
        setStatus("Ready.", null);
        detailsContainer.setVisible(false);
        cancellationContainer.setVisible(false);
        originalFare = 0;
        travelDate = null;
        seatType = null;
        reservationIdToCancel = 0;
        customerId = 0;
        flightCode = 0;

        lblPassengerName.setText("N/A");
        lblOriginalFare.setText("M 0.00");
        lblTravelDate.setText("N/A");
        lblDaysLeft.setText("0");
        lblCancellationPercent.setText("0%");
        lblRefundAmount.setText("M 0.00");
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