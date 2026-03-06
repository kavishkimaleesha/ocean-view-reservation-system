package com.oceanview.app.model;

import java.time.LocalDate;

public class Reservation {
    private final String reservationNo;
    private final String guestName;
    private final String address;
    private final String contactNo;
    private final int roomTypeId;
    private final LocalDate checkIn;
    private final LocalDate checkOut;

    public Reservation(String reservationNo, String guestName, String address, String contactNo,
                       int roomTypeId, LocalDate checkIn, LocalDate checkOut) {
        this.reservationNo = reservationNo;
        this.guestName = guestName;
        this.address = address;
        this.contactNo = contactNo;
        this.roomTypeId = roomTypeId;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
    }

    public String getReservationNo() { return reservationNo; }
    public String getGuestName() { return guestName; }
    public String getAddress() { return address; }
    public String getContactNo() { return contactNo; }
    public int getRoomTypeId() { return roomTypeId; }
    public LocalDate getCheckIn() { return checkIn; }
    public LocalDate getCheckOut() { return checkOut; }
}
