package com.example.demo20;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Menu;
import javafx.scene.layout.BorderPane;
import java.io.IOException;
import java.util.Optional;

public class MainController {

    @FXML private BorderPane rootPane;

    @FXML private Menu managerDirectoryMenu;
    @FXML private Menu managerCrudMenu;
    @FXML private Menu userMenu;

    private Node dashboardNode;
    private boolean isAdmin = false;

    @FXML
    public void initialize() {
        dashboardNode = loadView("welcome-view.fxml");
        if (dashboardNode != null) {
            rootPane.setCenter(dashboardNode);
        } else {
            System.err.println("FATAL: Could not load initial welcome-view.fxml");
        }

        setAccessLevel(false);
    }

    @FXML
    public void toggleAdminAccess() {
        isAdmin = !isAdmin;
        setAccessLevel(isAdmin);

        String accessStatus = isAdmin ? "Administrator Access ENABLED." : "Standard User Access ENABLED.";
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Access Toggle");
        alert.setHeaderText(accessStatus);
        alert.setContentText("Manager links are now " + (isAdmin ? "VISIBLE" : "HIDDEN") +
                " and User links are now " + (isAdmin ? "HIDDEN" : "VISIBLE") + ".");
        alert.showAndWait();
    }

    public void setAccessLevel(boolean isAdmin) {
        if (managerDirectoryMenu != null) {
            managerDirectoryMenu.setVisible(isAdmin);
        }
        if (managerCrudMenu != null) {
            managerCrudMenu.setVisible(isAdmin);
        }

        if (userMenu != null) {
            userMenu.setVisible(!isAdmin);
        }
    }

    private Node loadView(String fxmlFileName) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlFileName));
            return loader.load();
        } catch (IOException e) {
            System.err.println("Error loading FXML view: " + fxmlFileName);

            Alert errorAlert = new Alert(Alert.AlertType.ERROR);
            errorAlert.setTitle("Navigation Error");
            errorAlert.setHeaderText("Failed to load view: " + fxmlFileName);
            errorAlert.setContentText("The required FXML file could not be found or loaded. Check your resources folder.");
            errorAlert.showAndWait();
            return null;
        }
    }

    @FXML
    public void handleExit() {
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Confirm Exit");
        confirmation.setHeaderText("Application Exit");
        confirmation.setContentText("Are you sure you want to exit the application?");

        Optional<ButtonType> result = confirmation.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            Platform.exit();
        }
    }

    @FXML
    public void goToHome() {
        if (dashboardNode != null) {
            rootPane.setCenter(dashboardNode);
        } else {
            rootPane.setCenter(loadView("welcome-view.fxml"));
        }
    }

    @FXML
    public void loadReservationView() {
        rootPane.setCenter(loadView("reservation-view.fxml"));
    }

    @FXML
    public void loadCancellationView() {
        rootPane.setCenter(loadView("cancellation-view.fxml"));
    }

    @FXML
    public void loadFlightDirectoryView() {
        rootPane.setCenter(loadView("flight-directory-view.fxml"));
    }

    @FXML
    public void loadFlightView() {
        rootPane.setCenter(loadView("flight-view.fxml"));
    }

    @FXML
    public void handleFlightManagement() {
        rootPane.setCenter(loadView("flight-view.fxml"));
    }

    @FXML
    public void handleFleetManagement() {
        rootPane.setCenter(loadView("fleet-view.fxml"));
    }
}