package com.example.demo20;

import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Pagination;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class FlightDirectoryController {

    @FXML private Pagination flightPagination;

    // Constants for pagination
    private static final int ITEMS_PER_PAGE = 5;
    private List<FlightInformation> flightList = new ArrayList<>();

    @FXML
    public void initialize() {
        // We now check if the count is < 3 (the desired size) instead of < 20
        insertDummyDataIfEmpty();
        loadFlightData();

        int pageCount = (int) Math.ceil((double) flightList.size() / ITEMS_PER_PAGE);
        flightPagination.setPageCount(pageCount > 0 ? pageCount : 1);

        flightPagination.setPageFactory(this::createPage);
    }

    /**
     * Reads all flight records from the FLIGHTINFORMATION table.
     */
    private void loadFlightData() {
        String sql = "SELECT F_CODE, F_NAME, C_CODE, T_EXE_SEATNO, T_ECO_SEATNO FROM FLIGHTINFORMATION ORDER BY F_CODE ASC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            flightList.clear();

            while (rs.next()) {
                // Requires the FlightInformation class with the correct constructor
                flightList.add(new FlightInformation(
                        rs.getInt("F_CODE"),
                        rs.getString("F_NAME"),
                        rs.getString("C_CODE"),
                        rs.getInt("T_EXE_SEATNO"),
                        rs.getInt("T_ECO_SEATNO")
                ));
            }

        } catch (SQLException e) {
            System.err.println("SQL Exception during flight data retrieval: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Creates the content (a ScrollPane of flight cards) for the current pagination page.
     */
    private Node createPage(int pageIndex) {
        VBox pageContent = new VBox(15);
        pageContent.setAlignment(Pos.TOP_LEFT);
        pageContent.setPadding(new Insets(10));

        int fromIndex = pageIndex * ITEMS_PER_PAGE;
        int toIndex = Math.min(fromIndex + ITEMS_PER_PAGE, flightList.size());

        for (int i = fromIndex; i < toIndex; i++) {
            FlightInformation flight = flightList.get(i);
            pageContent.getChildren().add(createFlightCard(flight));
        }

        // Wrap the VBox content in a ScrollPane
        ScrollPane scrollPane = new ScrollPane(pageContent);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: transparent;");

        return scrollPane;
    }

    /**
     * Generates a styled VBox 'card' for a single flight record.
     */
    private Node createFlightCard(FlightInformation flight) {
        VBox card = new VBox(5);
        card.setPadding(new Insets(15));
        card.setStyle("-fx-border-color: #007bff; -fx-border-width: 1; -fx-border-radius: 5; -fx-background-color: #f0f8ff;");

        Label title = new Label(flight.getFName() + " (Code: " + flight.getFCode() + ")");
        title.setStyle("-fx-font-weight: bold; -fx-font-size: 14pt; -fx-text-fill: #333;");

        GridPane details = new GridPane();
        details.setHgap(10);
        details.setVgap(5);

        details.addRow(0, new Label("Class Code:"), new Label(flight.getCCode()));
        details.addRow(1, new Label("Executive Seats:"), new Label(String.valueOf(flight.getTExeSeatNo())));
        details.addRow(2, new Label("Economic Seats:"), new Label(String.valueOf(flight.getTEcoSeatNo())));

        card.getChildren().addAll(title, details);
        return card;
    }

    /**
     * Inserts exactly 3 dummy flights, each with a total seat capacity of 3 or less.
     */
    private void insertDummyDataIfEmpty() {
        String checkSql = "SELECT COUNT(*) FROM FLIGHTINFORMATION";
        String insertSql = "INSERT INTO FLIGHTINFORMATION (F_CODE, F_NAME, C_CODE, T_EXE_SEATNO, T_ECO_SEATNO) VALUES (?, ?, ?, ?, ?)";

        // Define the three specific dummy records to insert
        // Total Seats (EXE + ECO) = 3 for all records
        Object[][] dummyFlights = {
                // F_CODE, F_NAME,        C_CODE, EXE_SEATS, ECO_SEATS
                {1001, "Flight Gamma 1", "Y", 1, 2}, // Total seats: 3
                {1002, "Flight Gamma 2", "J", 2, 1}, // Total seats: 3
                {1003, "Flight Gamma 3", "Y", 0, 3}  // Total seats: 3
        };

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(checkSql)) {

            rs.next();
            // Check if the current count is less than the desired 3
            if (rs.getInt(1) < 3) {
                System.out.println("Inserting 3 specific dummy flight records with capacity <= 3...");

                // Optional: Delete existing data if we want exactly these 3 records fresh every time
                // stmt.execute("DELETE FROM FLIGHTINFORMATION");

                try (PreparedStatement pstmt = conn.prepareStatement(insertSql)) {
                    for (Object[] flight : dummyFlights) {
                        pstmt.setInt(1, (int) flight[0]);      // F_CODE
                        pstmt.setString(2, (String) flight[1]); // F_NAME
                        pstmt.setString(3, (String) flight[2]); // C_CODE
                        pstmt.setInt(4, (int) flight[3]);      // T_EXE_SEATNO
                        pstmt.setInt(5, (int) flight[4]);      // T_ECO_SEATNO
                        pstmt.addBatch();
                    }
                    pstmt.executeBatch();
                    System.out.println("Dummy data insertion complete (3 records inserted).");
                }
            } else {
                System.out.println("Sufficient flight records already exist (" + rs.getInt(1) + "). Skipping dummy data insertion.");
            }
        } catch (SQLException e) {
            System.err.println("Error inserting dummy data: " + e.getMessage());
            // This error can occur if the FlightInformation table doesn't exist yet!
        }
    }
}