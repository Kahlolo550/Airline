package com.example.demo20;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class MainApp extends Application {

    @Override
    public void start(Stage primaryStage) throws IOException {

        // --- STEP 1: INITIALIZE DATABASE TABLES ---
        // Connects to PostgreSQL and ensures all tables are created.
        DatabaseInitializer.initializeDatabase();

        // --- STEP 2: LOAD THE MAIN DASHBOARD UI (main-view.fxml) ---
        // This loads the BorderPane containing the Menu Bar and the MainAppController.
        FXMLLoader fxmlLoader = new FXMLLoader(MainApp.class.getResource("main-view.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 1000, 750);

        // Load CSS (Assuming styles.css exists)
        String css = MainApp.class.getResource("styles.css").toExternalForm();
        scene.getStylesheets().add(css);

        primaryStage.setTitle("Airline Reservation System ");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public static void main(String[] args) {
        // Ensure Maven is running your MainApp class, not HelloApplication
        launch();
    }
}