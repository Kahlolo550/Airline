package com.example.demo20;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class FareCalculator {

    // Define the concession rates as constants
    private static final BigDecimal STUDENT_DISCOUNT = new BigDecimal("0.25"); // 25%
    private static final BigDecimal SENIOR_CITIZEN_DISCOUNT = new BigDecimal("0.13"); // 13%
    private static final BigDecimal CANCER_PATIENT_DISCOUNT = new BigDecimal("0.569"); // 56.9%
    private static final BigDecimal NO_DISCOUNT = new BigDecimal("0.00");

    /**
     * Calculates the final discounted fare based on the concession category.
     * * @param baseFare The original fare amount.
     * @param concessionType The selected customer category (e.g., "Student").
     * @return The final discounted fare amount.
     */
    public static BigDecimal calculateFinalFare(BigDecimal baseFare, String concessionType) {
        BigDecimal discountRate;

        // Determine the applicable discount rate
        switch (concessionType.toUpperCase()) {
            case "STUDENT":
                discountRate = STUDENT_DISCOUNT;
                break;
            case "SENIOR CITIZEN":
                discountRate = SENIOR_CITIZEN_DISCOUNT;
                break;
            case "CANCER PATIENT":
                discountRate = CANCER_PATIENT_DISCOUNT;
                break;
            default:
                discountRate = NO_DISCOUNT;
                break;
        }

        // 1. Calculate the discount amount: Base Fare * Discount Rate
        BigDecimal discountAmount = baseFare.multiply(discountRate);

        // 2. Calculate the final fare: Base Fare - Discount Amount
        BigDecimal finalFare = baseFare.subtract(discountAmount);

        // Round the result to two decimal places (standard currency format)
        return finalFare.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Retrieves a dummy base fare based on class for demonstration.
     * In a real system, this would query the FARE table based on ROUTE_CODE and C_CODE.
     */
    public static BigDecimal getBaseFare(String classCode) {
        if (classCode.toUpperCase().contains("EXECUTIVE") || classCode.toUpperCase().contains("BUSINESS")) {
            return new BigDecimal("5500.00");
        } else {
            return new BigDecimal("3200.00");
        }
    }
}