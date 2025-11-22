package com.example.demo20;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox; // Import VBox or whatever container holds the dashboard
import java.io.IOException;

public class MainController {

    @FXML private BorderPane rootPane;

    // This variable stores the Dashboard view so we can go back to it
    @FXML private VBox dashboardView;

    @FXML
    public void handleExit() {
        System.exit(0);
    }

    // NEW: Home Button Logic
    @FXML
    public void goToHome() {
        // Put the dashboard back in the center
        rootPane.setCenter(dashboardView);
    }

    @FXML
    public void loadReservationView() {
        loadView("reservation-view.fxml");
    }

    @FXML
    public void loadFlightView() {
        loadView("flight-view.fxml");
    }

    @FXML
    public void loadCancellationView() {
        loadView("cancellation-view.fxml");
    }

    private void loadView(String fxmlFileName) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlFileName));
            Node view = loader.load();
            rootPane.setCenter(view);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}