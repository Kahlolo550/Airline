package com.example.demo20;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.Pagination;
import javafx.scene.layout.VBox;

public class FlightController {
    @FXML private Pagination pagination;
    @FXML private VBox flightListContainer;

    @FXML public void initialize() { pagination.setPageFactory(this::createPage); }

    private VBox createPage(int pageIndex) {
        flightListContainer.getChildren().clear();
        VBox box = new VBox(10);
        int start = (pageIndex * 10) + 1;
        for (int i = start; i < start + 10; i++) {
            Label l = new Label("Flight AI-" + (100+i) + " | New York -> London | Status: On Time");
            l.getStyleClass().add("flight-card");
            l.setMaxWidth(Double.MAX_VALUE);
            box.getChildren().add(l);
        }
        return box;
    }
}