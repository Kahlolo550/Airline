package com.example.demo20;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.paint.Color;
import javafx.util.Duration;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.Period;
import java.util.Optional;

public class ReservationController {

    // --- FXML Inputs (Customer Details) ---
    @FXML private TextField txtName, txtFather, txtPhone, txtProfession, txtSecurity;
    @FXML private TextArea txtAddress;
    @FXML private DatePicker dpDob;

    // --- FXML Inputs (Flight Selection) ---
    @FXML private DatePicker dpTravelDate;
    @FXML private RadioButton rbEconomy, rbBusiness;
    @FXML private RadioButton rbMale, rbFemale;
    @FXML private CheckBox chkWindow;
    @FXML private ComboBox<String> cmbConcession;
    @FXML private ComboBox<Integer> cmbFlightCode;

    // FXML ELEMENT: The pane to control visibility
    @FXML private TitledPane flightSelectionPane;

    // --- FXML Outputs and Controls ---
    @FXML private Button btnBook;
    @FXML private ProgressBar progressBar;
    @FXML private Label lblStatus, lblFare;

    private final double BASE_FARE = 5000.00;

    // --- Fields for Seat Allocation/Availability ---
    private Integer selectedFlightCode = null;
    private int totalAvailableEcoSeats = 0;
    private int totalAvailableBusSeats = 0;

    // --- INITIALIZATION ---
    @FXML
    public void initialize() {
        // 1. Initial Visibility Control: Hide the Flight Selection pane until a valid date is chosen.
        flightSelectionPane.setVisible(false);
        flightSelectionPane.setManaged(false);

        // 2. Group Radio Buttons (Class)
        ToggleGroup classGroup = new ToggleGroup();
        rbEconomy.setToggleGroup(classGroup);
        rbBusiness.setToggleGroup(classGroup);
        rbEconomy.setSelected(true);

        // Listeners for fare update and calling loadAvailableFlightCodes to filter flights
        rbEconomy.selectedProperty().addListener((obs, oldV, newV) -> {
            updateFare();
            if (newV) loadAvailableFlightCodes(); // Only reload if changing TO this class
        });
        rbBusiness.selectedProperty().addListener((obs, oldV, newV) -> {
            updateFare();
            if (newV) loadAvailableFlightCodes(); // Only reload if changing TO this class
        });

        // 3. Group Radio Buttons (Gender)
        ToggleGroup genderGroup = new ToggleGroup();
        rbMale.setToggleGroup(genderGroup);
        rbFemale.setToggleGroup(genderGroup);
        rbMale.setSelected(true);

        // 4. Setup Concession Types
        cmbConcession.setItems(FXCollections.observableArrayList(
                "None",
                "Student",
                "Senior Citizen",
                "Cancer Patient"
        ));
        cmbConcession.getSelectionModel().selectFirst();
        cmbConcession.valueProperty().addListener((obs, oldV, newV) -> updateFare());

        // 5. Set up DatePicker Listener: Enables Flight Pane and loads class-specific flights
        dpTravelDate.valueProperty().addListener((obs, oldV, newV) -> loadAvailableFlightCodes());
        chkWindow.selectedProperty().addListener((obs, oldV, newV) -> updateFare());

        // 6. Add listener to cmbFlightCode to store selection and show status
        cmbFlightCode.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            selectedFlightCode = newV;
            if (newV != null && dpTravelDate.getValue() != null) {
                updateFlightStatus(newV, dpTravelDate.getValue(), rbBusiness.isSelected());
            } else {
                showWarning("Select a Flight Code.");
            }
        });

        // 7. Visual Effects
        DropShadow shadow = new DropShadow();
        shadow.setColor(Color.GRAY);
        btnBook.setEffect(shadow);

        FadeTransition fade = new FadeTransition(Duration.seconds(2.0), btnBook);
        fade.setFromValue(1.0);
        fade.setToValue(0.8);
        fade.setCycleCount(FadeTransition.INDEFINITE);
        fade.setAutoReverse(true);
        fade.play();

        progressBar.setVisible(false);

        updateFare();
    }

    // --- FARE CALCULATION LOGIC ---

    private void updateFare() {
        double currentFare = calculateFare();
        lblFare.setText(String.format("Total Fare: M %.2f", currentFare));
    }

    private double calculateFare() {
        double fare = BASE_FARE;

        if (rbBusiness.isSelected()) {
            fare *= 1.5;
        }

        String category = cmbConcession.getValue();
        if (category != null) {
            if (category.contains("Student")) {
                fare = fare * 0.75;
            } else if (category.contains("Senior")) {
                fare = fare * 0.87;
            } else if (category.contains("Cancer")) {
                fare = fare * (1 - 0.569);
            }
        }

        // Window seat premium
        if (chkWindow.isSelected()) {
            fare += 50.0;
        }

        return fare;
    }

    // --- FLIGHT LOADING & AVAILABILITY LOGIC ---

    /**
     * Loads and filters Flight Codes based on selected date and chosen class (Economy/Business).
     */
    private void loadAvailableFlightCodes() {
        LocalDate travelDate = dpTravelDate.getValue();
        boolean isBusiness = rbBusiness.isSelected();

        // 1. Initial check: Control visibility based on date selection
        if (travelDate == null || travelDate.isBefore(LocalDate.now())) {
            flightSelectionPane.setVisible(false);
            flightSelectionPane.setManaged(false);
            cmbFlightCode.getSelectionModel().clearSelection();
            cmbFlightCode.setItems(FXCollections.observableArrayList());
            showError("Select a valid travel date (Future date required).");
            return;
        }

        // Date is valid, show the panel
        flightSelectionPane.setVisible(true);
        flightSelectionPane.setManaged(true);

        String totalSeatColumn = isBusiness ? "T_EXE_SEATNO" : "T_ECO_SEATNO";
        String reservedSeatColumn = isBusiness ? "T_RES_EXE_SEAT" : "T_RES_ECO_SEAT";

        // SQL query selects flights where Total Seats > Reserved Seats for the selected class
        String sql =
                "SELECT FI.F_CODE, FI." + totalSeatColumn + " AS TotalSeats, RS." + reservedSeatColumn + " AS ReservedSeats " +
                        "FROM public.flightinformation FI " +
                        "LEFT JOIN public.reserved_seat RS ON FI.F_CODE = RS.F_CODE AND RS.T_DATE = ? " +
                        "ORDER BY FI.F_CODE";

        ObservableList<Integer> availableFlightCodes = FXCollections.observableArrayList();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setObject(1, travelDate);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                int totalSeats = rs.getInt("TotalSeats");
                Integer reservedSeatsObj = (Integer) rs.getObject("ReservedSeats");
                int reservedSeats = reservedSeatsObj != null ? reservedSeatsObj.intValue() : 0;

                // Only add the flight code if there is at least one seat available in the selected class
                if (totalSeats > reservedSeats) {
                    availableFlightCodes.add(rs.getInt("F_CODE"));
                }
            }

            cmbFlightCode.setItems(availableFlightCodes);
            cmbFlightCode.getSelectionModel().clearSelection();
            selectedFlightCode = null;

            if (availableFlightCodes.isEmpty()) {
                showWarning("No seats available for " + (isBusiness ? "Business" : "Economy") + " on this date. Try changing the date or class.");
            } else {
                showSuccess(availableFlightCodes.size() + " flights available for " + (isBusiness ? "Business" : "Economy") + ". Select a Flight Code.");
            }

        } catch (SQLException e) {
            System.err.println("Error loading available flight codes: " + e.getMessage());
            showError("Database error loading flights.");
        }
    }

    /**
     * Provides immediate status feedback when a flight is selected.
     */
    private void updateFlightStatus(int fCode, LocalDate travelDate, boolean isBusiness) {
        String totalSeatColumn = isBusiness ? "T_EXE_SEATNO" : "T_ECO_SEATNO";
        String reservedSeatColumn = isBusiness ? "T_RES_EXE_SEAT" : "T_RES_ECO_SEAT";

        String sql =
                "SELECT FI." + totalSeatColumn + " AS TotalSeats, RS." + reservedSeatColumn + " AS ReservedSeats " +
                        "FROM public.flightinformation FI " +
                        "LEFT JOIN public.reserved_seat RS ON FI.F_CODE = RS.F_CODE AND RS.T_DATE = ? " +
                        "WHERE FI.F_CODE = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setObject(1, travelDate);
            pstmt.setInt(2, fCode);

            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                int totalSeats = rs.getInt("TotalSeats");
                Integer reservedSeatsObj = (Integer) rs.getObject("ReservedSeats");
                int reservedSeats = reservedSeatsObj != null ? reservedSeatsObj.intValue() : 0;

                int remainingSeats = totalSeats - reservedSeats;

                if (remainingSeats > 0) {
                    showSuccess(String.format("Flight %d has %d seats remaining in %s Class. Book now.",
                            fCode, remainingSeats, isBusiness ? "Business" : "Economy"));
                } else {
                    showWarning(String.format("Flight %d is full for %s Class. Booking will result in a waitlist.",
                            fCode, isBusiness ? "Business" : "Economy"));
                }

            }
        } catch (SQLException e) {
            System.err.println("Error updating flight status: " + e.getMessage());
        }
    }

    // --- SEAT ALLOCATION LOGIC ---

    private Optional<String> checkFlightAvailability(int fCode, LocalDate travelDate, boolean isBusiness, boolean wantsWindow) throws SQLException {

        String sql =
                "SELECT FI.T_EXE_SEATNO, FI.T_ECO_SEATNO, RS.T_RES_EXE_SEAT, RS.T_RES_ECO_SEAT, RS.WAITING_NO " +
                        "FROM public.flightinformation FI " +
                        "LEFT JOIN public.reserved_seat RS ON FI.F_CODE = RS.F_CODE AND RS.T_DATE = ? " +
                        "WHERE FI.F_CODE = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setObject(1, travelDate);
            pstmt.setInt(2, fCode);

            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                totalAvailableBusSeats = rs.getInt("T_EXE_SEATNO");
                totalAvailableEcoSeats = rs.getInt("T_ECO_SEATNO");

                Integer reservedBusSeatsObj = (Integer) rs.getObject("T_RES_EXE_SEAT");
                Integer reservedEcoSeatsObj = (Integer) rs.getObject("T_RES_ECO_SEAT");
                Integer waitingNoObj = (Integer) rs.getObject("WAITING_NO");

                int reservedBusSeats = reservedBusSeatsObj != null ? reservedBusSeatsObj.intValue() : 0;
                int reservedEcoSeats = reservedEcoSeatsObj != null ? reservedEcoSeatsObj.intValue() : 0;
                int waitingNo = waitingNoObj != null ? waitingNoObj.intValue() : 0;

                int totalSeats = isBusiness ? totalAvailableBusSeats : totalAvailableEcoSeats;
                int reservedSeats = isBusiness ? reservedBusSeats : reservedEcoSeats;

                if (reservedSeats < totalSeats) {
                    return isSeatAvailable(isBusiness, wantsWindow, reservedSeats, totalSeats);
                } else {
                    // All seats are occupied, issue waiting list number
                    int newWaitingNo = waitingNo + 1;
                    return Optional.of("WAITLIST:" + newWaitingNo);
                }
            }
        }
        return Optional.empty();
    }

    private Optional<String> isSeatAvailable(boolean isBusiness, boolean wantsWindow, int reservedSeats, int totalSeats) {
        String className = isBusiness ? "Business" : "Economy";

        // Calculate the maximum number of window and aisle seats (approximation)
        // Simple logic: Assume 50% window, 50% aisle
        int maxWindowSeats = totalSeats / 2;
        int maxAisleSeats = totalSeats - maxWindowSeats;

        // The number of window/aisle seats already reserved based on sequential allocation
        // Assuming seats are allocated in a sequence (Window, Aisle, Window, Aisle...)
        int reservedWindowSeats = (reservedSeats + 1) / 2; // +1 to account for the current reservation
        int reservedAisleSeats = (reservedSeats + 1) - reservedWindowSeats;

        // --- Priority 1: Window Seat Requested and Available ---
        if (wantsWindow) {
            if (reservedWindowSeats <= maxWindowSeats) {
                return Optional.of(className + " Window");
            }
            // --- Priority 2: Window Requested but not available, fallback to Aisle ---
            else if (reservedAisleSeats <= maxAisleSeats) {
                return Optional.of(className + " Aisle");
            }
        }

        // --- Priority 3: Window Seat NOT Requested (Allocate next available type) ---
        else {
            // Allocate based on which type is currently less reserved (to balance allocation)
            if (reservedWindowSeats < reservedAisleSeats && reservedWindowSeats <= maxWindowSeats) {
                return Optional.of(className + " Window");
            }
            else if (reservedAisleSeats <= maxAisleSeats) {
                return Optional.of(className + " Aisle");
            }
            else if (reservedWindowSeats <= maxWindowSeats) { // Final check for remaining window seats
                return Optional.of(className + " Window");
            }
        }

        // Should theoretically not be reached if the SQL check passed (reservedSeats < totalSeats)
        return Optional.empty();
    }

    // --- STATUS DISPLAY METHODS (Using new CSS classes) ---

    private void setStatus(String msg, String cssClass) {
        lblStatus.getStyleClass().removeAll("status-success", "status-error", "status-warning");
        lblStatus.setText(msg);
        if (cssClass != null) {
            lblStatus.getStyleClass().add(cssClass);
        }

        // Hide after a pause
        if (!msg.isEmpty()) {
            PauseTransition pause = new PauseTransition(Duration.seconds(4));
            pause.setOnFinished(event -> lblStatus.setText(""));
            pause.play();
        }
    }

    private void showSuccess(String msg) {
        setStatus(msg, "status-success");
    }

    private void showError(String msg) {
        setStatus(msg, "status-error");
    }

    private void showWarning(String msg) {
        setStatus(msg, "status-warning");
    }


    // --- BUTTON HANDLERS AND MAIN PROCESS ---

    @FXML
    protected void onBookTicket() {
        lblStatus.setText(""); // Clear previous status immediately

        if (!validateInputs()) {
            return;
        }

        selectedFlightCode = cmbFlightCode.getSelectionModel().getSelectedItem();

        if (selectedFlightCode == null) {
            showWarning("Please select an available Flight Code.");
            return;
        }

        double finalFare = calculateFare();
        lblFare.setText(String.format("Total Fare: M %.2f", finalFare));

        processReservation(finalFare);
    }

    private boolean validateInputs() {
        String name = txtName.getText().trim();
        String father = txtFather.getText().trim();
        String phone = txtPhone.getText().trim();
        String address = txtAddress.getText().trim();
        String profession = txtProfession.getText().trim();
        String security = txtSecurity.getText().trim();

        if (!name.matches("^[a-zA-Z\\s]+$")) { showError("Invalid Name. Only alphabets and spaces are allowed."); txtName.requestFocus(); return false; }
        if (!father.matches("^[a-zA-Z\\s]+$")) { showError("Invalid Father Name. Only alphabets and spaces are allowed."); txtFather.requestFocus(); return false; }
        // FIX: Adjusted phone validation to allow 8-10 digits for flexibility, but keeping it simple for now.
        if (!phone.matches("^\\d{8}$")) { showError("Invalid Phone Number. Must be exactly 8 digits."); txtPhone.requestFocus(); return false; }
        if (!rbMale.isSelected() && !rbFemale.isSelected()) { showError("Please select a Gender."); return false; }
        if (profession.isEmpty()) { showError("Profession cannot be empty."); txtProfession.requestFocus(); return false; }
        if (security.isEmpty()) { showError("Security question/answer cannot be empty."); txtSecurity.requestFocus(); return false; }
        if (address.isEmpty() || address.length() < 5) { showError("Address is too short or empty."); txtAddress.requestFocus(); return false; }
        if (dpDob.getValue() == null) { showError("Please select Date of Birth."); return false; }
        if (dpTravelDate.getValue() == null) { showError("Please select Travel Date."); return false; }
        if (dpDob.getValue().isAfter(LocalDate.now())) { showError("Date of Birth cannot be in the future."); return false; }
        if (dpTravelDate.getValue().isBefore(LocalDate.now())) { showError("Travel Date cannot be in the past."); return false; }
        if (Period.between(dpDob.getValue(), LocalDate.now()).getYears() < 2) { showError("Passenger must be at least 2 years old for travel."); return false; }

        return true; // All checks passed
    }

    private void processReservation(double finalFare) {
        // Gather data
        String name = txtName.getText().trim();
        String father = txtFather.getText().trim();
        String address = txtAddress.getText().trim();
        String phone = txtPhone.getText().trim();
        String profession = txtProfession.getText().trim();
        String security = txtSecurity.getText().trim();
        String gender = rbMale.isSelected() ? "Male" : "Female";
        String concession = cmbConcession.getValue().split(" ")[0];
        boolean isBusiness = rbBusiness.isSelected();
        boolean wantsWindow = chkWindow.isSelected();
        LocalDate dob = dpDob.getValue();
        LocalDate travelDate = dpTravelDate.getValue();

        final String[] statusMessage = new String[1];
        final String[] seatAllocation = new String[1];
        final int fCode = selectedFlightCode.intValue();

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                updateProgress(10, 100);
                updateMessage("Checking seat availability...");
                Thread.sleep(200);

                Optional<String> result = checkFlightAvailability(fCode, travelDate, isBusiness, wantsWindow);

                String finalStatus;
                if (result.isPresent()) {
                    String resultValue = result.get();
                    if (resultValue.startsWith("WAITLIST")) {
                        seatAllocation[0] = "WAITLIST";
                        finalStatus = "Waitlisted";
                        statusMessage[0] = "Ticket is Waitlisted. Waitlist No: " + resultValue.split(":")[1];
                        updateProgress(50, 100);
                        updateReservedSeats(fCode, travelDate, isBusiness, seatAllocation[0], finalStatus);
                    } else {
                        seatAllocation[0] = resultValue;
                        finalStatus = "Confirmed";
                        statusMessage[0] = "Ticket is Confirmed. Seat: " + resultValue;
                        updateProgress(50, 100);
                        updateReservedSeats(fCode, travelDate, isBusiness, seatAllocation[0], finalStatus);
                    }
                } else {
                    throw new SQLException("Flight could not be verified or is unexpectedly full.");
                }

                updateProgress(70, 100);
                updateMessage("Finalizing booking...");
                Thread.sleep(200);

                updateMessage("Saving customer data...");
                saveToDB(name, father, address, phone, profession, security, gender, concession, finalFare, seatAllocation[0], dob, travelDate, finalStatus);

                updateProgress(100, 100);
                updateMessage("Success!");
                return null;
            }
        };

        progressBar.setVisible(true);
        btnBook.setDisable(true);
        progressBar.progressProperty().bind(task.progressProperty());
        lblStatus.textProperty().bind(task.messageProperty());

        task.setOnSucceeded(e -> {
            progressBar.setVisible(false);
            btnBook.setDisable(false);
            lblStatus.textProperty().unbind();

            showSuccess("Booking complete! Details are confirmed.");

            String finalSeatType = seatAllocation[0];
            String confirmedClass;
            String seatOrWaitlist;

            if (finalSeatType.startsWith("Business") || finalSeatType.startsWith("Economy")) {
                confirmedClass = isBusiness ? "BUSINESS" : "ECONOMY";
                seatOrWaitlist = finalSeatType;
            } else if (finalSeatType.equals("WAITLIST")) {
                confirmedClass = isBusiness ? "BUSINESS (Request)" : "ECONOMY (Request)";
                seatOrWaitlist = "WAITLIST NO. " + statusMessage[0].split(":")[1].trim();
            } else {
                confirmedClass = "N/A";
                seatOrWaitlist = "N/A";
            }

            // --- TICKET SLIP GENERATION ---
            String ticketSlip = String.format(
                    "================================================\n" +
                            "         AIRLINE RESERVATION TICKET SLIP        \n" +
                            "================================================\n" +
                            "STATUS: %s\n" +
                            "------------------------------------------------\n" +
                            "PASSENGER: %s\n" +
                            "FATHER'S NAME: %s\n" +
                            "DOB / GENDER: %s / %s\n" +
                            "PHONE: %s\n" +
                            "------------------------------------------------\n" +
                            "FLIGHT CODE: %d\n" +
                            "TRAVEL DATE: %s\n" +
                            "CLASS: %s\n" +
                            "ALLOCATION: %s\n" +
                            "------------------------------------------------\n" +
                            "CONCESSION: %s\n" +
                            "TOTAL FARE PAID: M %.2f\n" +
                            "================================================\n",
                    statusMessage[0].split("\\.")[0].toUpperCase(), // Confirmed / Waitlisted
                    name.toUpperCase(),
                    father.toUpperCase(),
                    dob.toString(),
                    gender.toUpperCase(),
                    phone,
                    fCode,
                    travelDate.toString(),
                    confirmedClass.toUpperCase(),
                    seatOrWaitlist.toUpperCase(),
                    concession.toUpperCase(),
                    finalFare
            );

            // Display Ticket Slip
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Booking Confirmation");
            alert.setHeaderText("Your Reservation is Complete!");

            // Use a TextArea to display the formatted slip cleanly
            TextArea textArea = new TextArea(ticketSlip);
            textArea.setEditable(false);
            textArea.setWrapText(true);
            textArea.setFont(javafx.scene.text.Font.font("Monospaced", 12));

            alert.getDialogPane().setContent(textArea);
            alert.showAndWait();

            clearFields();
        });

        task.setOnFailed(e -> {
            progressBar.setVisible(false);
            btnBook.setDisable(false);
            lblStatus.textProperty().unbind();
            showError("Reservation Failed: " + e.getSource().getException().getMessage());
        });

        new Thread(task).start();
    }

    private void updateReservedSeats(int fCode, LocalDate tDate, boolean isBusiness, String seatType, String status) throws SQLException {

        if (status.equals("Waitlisted")) {
            // Waitlist: Increment WAITING_NO
            String waitlistUpdateSql =
                    "INSERT INTO public.reserved_seat (F_CODE, T_DATE, T_RES_ECO_SEAT, T_RES_EXE_SEAT, WAITING_NO) " +
                            "VALUES (?, ?, 0, 0, 1) " +
                            "ON CONFLICT (F_CODE, T_DATE) DO UPDATE SET " +
                            "WAITING_NO = public.reserved_seat.WAITING_NO + 1 " +
                            "WHERE public.reserved_seat.F_CODE = ? AND public.reserved_seat.T_DATE = ?";

            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(waitlistUpdateSql)) {

                ps.setInt(1, fCode);
                ps.setObject(2, tDate);
                ps.setInt(3, fCode);
                ps.setObject(4, tDate);
                ps.executeUpdate();
            }
        } else {
            // Confirmed: Increment T_RES_EXE_SEAT or T_RES_ECO_SEAT
            String updateSql =
                    "INSERT INTO public.reserved_seat (F_CODE, T_DATE, T_RES_ECO_SEAT, T_RES_EXE_SEAT, WAITING_NO) " +
                            "VALUES (?, ?, ?, ?, 0) " +
                            "ON CONFLICT (F_CODE, T_DATE) DO UPDATE SET " +
                            (isBusiness ? "T_RES_EXE_SEAT = public.reserved_seat.T_RES_EXE_SEAT + 1" : "T_RES_ECO_SEAT = public.reserved_seat.T_RES_ECO_SEAT + 1") +
                            " WHERE public.reserved_seat.F_CODE = ? AND public.reserved_seat.T_DATE = ?";

            int initialEco = isBusiness ? 0 : 1;
            int initialExe = isBusiness ? 1 : 0;

            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(updateSql)) {

                ps.setInt(1, fCode);
                ps.setObject(2, tDate);
                ps.setInt(3, initialEco);
                ps.setInt(4, initialExe);
                ps.setInt(5, fCode);
                ps.setObject(6, tDate);
                ps.executeUpdate();
            }
        }
    }

    private void saveToDB(String n, String f, String a, String p, String prof, String sec, String g, String c, double fare, String s, LocalDate d, LocalDate t, String status) throws SQLException {
        // NOTE: This SQL relies on the column names from your DatabaseInitializer
        String sql = "INSERT INTO CUSTOMER_DETAILS (CUST_NAME, FATHER_NAME, ADDRESS, TEL_NO, PROFESSION, SECURITY, GENDER, CONCESSION, FARE_PAID, SEAT_TYPE, D_O_B, T_DATE, STATUS) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, n);             // CUST_NAME
            ps.setString(2, f);             // FATHER_NAME
            ps.setString(3, a);             // ADDRESS
            ps.setString(4, p);             // TEL_NO
            ps.setString(5, prof);          // PROFESSION
            ps.setString(6, sec);           // SECURITY
            ps.setString(7, g);             // GENDER
            ps.setString(8, c);             // CONCESSION
            ps.setDouble(9, fare);          // FARE_PAID
            ps.setString(10, s);            // SEAT_TYPE (e.g., "Economy Window" or "WAITLIST")
            ps.setObject(11, d);            // D_O_B
            ps.setObject(12, t);            // T_DATE
            ps.setString(13, status);       // STATUS (e.g., "Confirmed" or "Waitlisted")

            ps.executeUpdate();

        }
    }

    private void clearFields() {
        txtName.clear();
        txtFather.clear();
        txtPhone.clear();
        txtAddress.clear();
        txtProfession.clear();
        txtSecurity.clear();
        dpDob.setValue(null);
        dpTravelDate.setValue(null);
        chkWindow.setSelected(false);
        cmbFlightCode.getSelectionModel().clearSelection();

        rbEconomy.setSelected(true);
        rbMale.setSelected(true);

        cmbConcession.getSelectionModel().selectFirst();

        progressBar.progressProperty().unbind();
        lblStatus.textProperty().unbind();
        progressBar.setProgress(0);
        setStatus("Ready.", null);
        lblFare.setText("");

        // Hide the flight selection panel again for a new reservation
        flightSelectionPane.setVisible(false);
        flightSelectionPane.setManaged(false);

        selectedFlightCode = null;
    }
}