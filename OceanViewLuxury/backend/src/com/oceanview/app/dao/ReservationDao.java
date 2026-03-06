package com.oceanview.app.dao;

import com.oceanview.app.model.Reservation;
import com.oceanview.app.util.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;

// ✅ NEW
import java.util.ArrayList;
import java.util.List;

public class ReservationDao {

    public boolean exists(String reservationNo) throws Exception {
        String sql = "SELECT reservation_no FROM reservations WHERE reservation_no = ?";
        try (Connection con = Db.get().open(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, reservationNo);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    public void insert(Reservation r) throws Exception {
        String sql = """
            INSERT INTO reservations (reservation_no, guest_name, address, contact_no, room_type_id, check_in, check_out)
            VALUES (?, ?, ?, ?, ?, ?, ?)
        """;
        try (Connection con = Db.get().open(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, r.getReservationNo());
            ps.setString(2, r.getGuestName());
            ps.setString(3, r.getAddress());
            ps.setString(4, r.getContactNo());
            ps.setInt(5, r.getRoomTypeId());
            ps.setDate(6, java.sql.Date.valueOf(r.getCheckIn()));
            ps.setDate(7, java.sql.Date.valueOf(r.getCheckOut()));
            ps.executeUpdate();
        }
    }

    public Reservation findByReservationNo(String reservationNo) throws Exception {
        String sql = """
            SELECT reservation_no, guest_name, address, contact_no, room_type_id, check_in, check_out
            FROM reservations WHERE reservation_no = ?
        """;
        try (Connection con = Db.get().open(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, reservationNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                return new Reservation(
                    rs.getString("reservation_no"),
                    rs.getString("guest_name"),
                    rs.getString("address"),
                    rs.getString("contact_no"),
                    rs.getInt("room_type_id"),
                    rs.getDate("check_in").toLocalDate(),
                    rs.getDate("check_out").toLocalDate()
                );
            }
        }
    }

    // ✅ NEW: Count how many reservations overlap for same room type
    public int countOverlapping(int roomTypeId, LocalDate checkIn, LocalDate checkOut) throws Exception {
        // overlap rule: existing.check_in < new.check_out AND existing.check_out > new.check_in
        String sql = """
            SELECT COUNT(*) AS cnt
            FROM reservations
            WHERE room_type_id = ?
              AND check_in < ?
              AND check_out > ?
        """;

        try (Connection con = Db.get().open(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, roomTypeId);
            ps.setDate(2, java.sql.Date.valueOf(checkOut));
            ps.setDate(3, java.sql.Date.valueOf(checkIn));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt("cnt");
            }
        }
    }

    // =========================================================
    // ✅ NEW FEATURES FOR "REPORTS" + "GUEST BOOKING CHECK"
    // =========================================================

    /** Staff report: list all reservations (for admin table + calendar). */
    public List<Reservation> listAll() throws Exception {
        String sql = """
            SELECT reservation_no, guest_name, address, contact_no, room_type_id, check_in, check_out
            FROM reservations
            ORDER BY check_in DESC
        """;

        List<Reservation> list = new ArrayList<>();
        try (Connection con = Db.get().open(); PreparedStatement ps = con.prepareStatement(sql)) {
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Reservation(
                            rs.getString("reservation_no"),
                            rs.getString("guest_name"),
                            rs.getString("address"),
                            rs.getString("contact_no"),
                            rs.getInt("room_type_id"),
                            rs.getDate("check_in").toLocalDate(),
                            rs.getDate("check_out").toLocalDate()
                    ));
                }
            }
        }
        return list;
    }

    /** Guest lookup: verify reservationNo + contactNo matches, then return reservation. */
    public Reservation findByReservationNoAndContact(String reservationNo, String contactNo) throws Exception {
        String sql = """
            SELECT reservation_no, guest_name, address, contact_no, room_type_id, check_in, check_out
            FROM reservations
            WHERE reservation_no = ? AND contact_no = ?
        """;

        try (Connection con = Db.get().open(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, reservationNo);
            ps.setString(2, contactNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                return new Reservation(
                        rs.getString("reservation_no"),
                        rs.getString("guest_name"),
                        rs.getString("address"),
                        rs.getString("contact_no"),
                        rs.getInt("room_type_id"),
                        rs.getDate("check_in").toLocalDate(),
                        rs.getDate("check_out").toLocalDate()
                );
            }
        }
    }
}