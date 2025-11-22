package com.example.demo20;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import java.sql.*;

public class CancellationController {
    @FXML private TextField txtPnr;
    @FXML private Label lblName, lblDate, lblStatus;
    @FXML private Button btnCancel;
    private int foundId = -1;

    @FXML protected void onSearch() {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM CUSTOMER_DETAILS WHERE CUST_ID=?::int")) {
            ps.setInt(1, Integer.parseInt(txtPnr.getText()));
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                foundId = rs.getInt("CUST_ID");
                lblName.setText(rs.getString("CUST_NAME"));
                lblDate.setText(rs.getDate("T_DATE").toString());
                btnCancel.setDisable(false);
                lblStatus.setText("Record Found");
            } else { lblStatus.setText("Not Found"); }
        } catch (Exception e) { lblStatus.setText("Error"); }
    }

    @FXML protected void onCancelTicket() {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM CUSTOMER_DETAILS WHERE CUST_ID=?")) {
            ps.setInt(1, foundId);
            ps.executeUpdate();
            new Alert(Alert.AlertType.INFORMATION, "Ticket Cancelled").show();
            lblName.setText(""); lblDate.setText(""); btnCancel.setDisable(true);
        } catch (Exception e) { e.printStackTrace(); }
    }
}