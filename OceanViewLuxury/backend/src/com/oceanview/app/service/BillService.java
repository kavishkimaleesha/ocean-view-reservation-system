package com.oceanview.app.service;

import com.oceanview.app.dao.RoomTypeDao;
import com.oceanview.app.model.RoomType;

public class BillService {
    private final RoomTypeDao roomDao = new RoomTypeDao();

    public RoomType getRoomType(int roomTypeId) throws Exception {
        RoomType rt = roomDao.findById(roomTypeId);
        if (rt == null) throw new IllegalArgumentException("Invalid roomTypeId.");
        return rt;
    }

    public double calculateTotal(int roomTypeId, long nights) throws Exception {
        RoomType rt = getRoomType(roomTypeId);
        return rt.getRatePerNight() * nights;
    }
}
