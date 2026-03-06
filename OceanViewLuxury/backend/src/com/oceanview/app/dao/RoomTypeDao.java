package com.oceanview.app.dao;

import com.oceanview.app.model.RoomType;
import com.oceanview.app.util.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class RoomTypeDao {

    public RoomType findById(int id) throws Exception {

        // read room type including capacity
        String sql = "SELECT id, type_name, rate_per_night, capacity FROM room_types WHERE id = ?";

        try (Connection con = Db.get().open();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) return null;

                return new RoomType(
                        rs.getInt("id"),
                        rs.getString("type_name"),
                        rs.getDouble("rate_per_night"),
                        rs.getInt("capacity")
                );
            }
        }
    }
}