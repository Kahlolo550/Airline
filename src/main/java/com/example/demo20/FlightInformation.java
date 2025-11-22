package com.example.demo20;

public class FlightInformation {

    private final int fCode;
    private final String fName;
    private final String cCode;
    private final int tExeSeatNo;
    private final int tEcoSeatNo;

    // Constructor
    public FlightInformation(int fCode, String fName, String cCode, int tExeSeatNo, int tEcoSeatNo) {
        this.fCode = fCode;
        this.fName = fName;
        this.cCode = cCode;
        this.tExeSeatNo = tExeSeatNo;
        this.tEcoSeatNo = tEcoSeatNo;
    }

    // Getters (The methods FlightDirectoryController needs)
    public int getFCode() {
        return fCode;
    }
    public String getFName() {
        return fName;
    }
    public String getCCode() {
        return cCode;
    }
    public int getTExeSeatNo() {
        return tExeSeatNo;
    }
    public int getTEcoSeatNo() {
        return tEcoSeatNo;
    }
}