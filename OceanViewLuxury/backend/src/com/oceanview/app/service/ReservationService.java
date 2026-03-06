package com.oceanview.app.service;

import com.oceanview.app.dao.ReservationDao;
import com.oceanview.app.dao.RoomTypeDao;
import com.oceanview.app.model.Reservation;
import com.oceanview.app.model.RoomType;

// ✅ NEW
import java.util.List;

public class ReservationService {
    private final ReservationDao dao = new ReservationDao();

    // ✅ NEW: needed for capacity
    private final RoomTypeDao roomTypeDao = new RoomTypeDao();

    public void add(Reservation r) throws Exception {
        // keep your existing check
        if (dao.exists(r.getReservationNo())) {
            throw new IllegalArgumentException("Reservation number already exists.");
        }

        // ✅ NEW: capacity validation
        RoomType rt = roomTypeDao.findById(r.getRoomTypeId());
        if (rt == null) {
            throw new IllegalArgumentException("Invalid room type.");
        }

        int booked = dao.countOverlapping(r.getRoomTypeId(), r.getCheckIn(), r.getCheckOut());
        int capacity = rt.getCapacity();

        if (booked >= capacity) {
            throw new IllegalArgumentException(
                rt.getTypeName() + " is fully booked for the selected dates. Please choose another date or room type."
            );
        }

        dao.insert(r);
    }

    public Reservation get(String reservationNo) throws Exception {
        return dao.findByReservationNo(reservationNo);
    }

    // ==============================
    // ✅ NEW FOR REPORTS + GUEST CHECK
    // ==============================

    public List<Reservation> listAll() throws Exception {
        return dao.listAll();
    }

    public Reservation guestLookup(String reservationNo, String contactNo) throws Exception {
        return dao.findByReservationNoAndContact(reservationNo, contactNo);
    }
}