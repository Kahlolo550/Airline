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

    // FXML Elements matching fx:id from MainView.fxml for role separation
    @FXML private Menu managerDirectoryMenu;
    @FXML private Menu managerCrudMenu;
    @FXML private Menu userMenu;

    private Node dashboardNode;
    private boolean isAdmin = false;

    // ------------------- INITIALIZATION -------------------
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

    // ------------------- ACCESS CONTROL LOGIC -------------------

    /**
     * Toggles the value of the isAdmin flag and updates the menu visibility (DEV tool).
     */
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


    /**
     * Sets the visibility of Menu items based on the user's role.
     */
    public void setAccessLevel(boolean isAdmin) {

        // 1. MANAGER MENUS: Visibility equals isAdmin state
        if (managerDirectoryMenu != null) {
            managerDirectoryMenu.setVisible(isAdmin);
        }
        if (managerCrudMenu != null) {
            managerCrudMenu.setVisible(isAdmin);
        }

        // 2. USER MENUS (Booking): Visibility is the INVERSE of isAdmin state
        if (userMenu != null) {
            userMenu.setVisible(!isAdmin);
        }
    }

    // ------------------- NAVIGATION HELPERS -------------------

    /**
     * Loads a specific FXML view file and returns the root Node of that view.
     */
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

    // ------------------- MENU ACTION HANDLERS -------------------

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

    // --- FLIGHT MANAGEMENT HANDLERS (Consolidated to use flight-view.fxml) ---

    // Handler for "View Flight Schedules" (Directory Menu Item)
    @FXML
    public void loadFlightView() {
        // Directs all flight-related menu items to the single CRUD view
        rootPane.setCenter(loadView("flight-view.fxml"));
    }

    // Handler for "Manage Schedules" (CRUD Menu Item)
    @FXML
    public void handleFlightManagement() {
        // Directs all flight-related menu items to the single CRUD view
        rootPane.setCenter(loadView("flight-view.fxml"));
    }

    // Handler for "Fleet Management"
    @FXML
    public void loadFleetView() {
        rootPane.setCenter(loadView("fleet-crud-view.fxml"));
    }
}