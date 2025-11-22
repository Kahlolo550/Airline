package com.example.demo20;

import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;

/**
 * Data model for displaying reservation information in the Cancellation/Search TableView.
 */
public class ReservationRow {

    private final SimpleIntegerProperty reservationId;
    private final SimpleIntegerProperty customerId;
    private final SimpleStringProperty passengerName;

    public ReservationRow(int reservationId, int customerId, String passengerName) {
        this.reservationId = new SimpleIntegerProperty(reservationId);
        this.customerId = new SimpleIntegerProperty(customerId);
        this.passengerName = new SimpleStringProperty(passengerName);
    }

    // --- Getters and Property Methods ---

    public int getReservationId() {
        return reservationId.get();
    }

    public SimpleIntegerProperty reservationIdProperty() {
        return reservationId;
    }

    public int getCustomerId() {
        return customerId.get();
    }

    public SimpleIntegerProperty customerIdProperty() {
        return customerId;
    }

    public String getPassengerName() {
        return passengerName.get();
    }

    public SimpleStringProperty passengerNameProperty() {
        return passengerName;
    }
}