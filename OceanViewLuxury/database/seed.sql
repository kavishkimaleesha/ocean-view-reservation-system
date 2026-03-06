USE ocean_view_resort;

-- Staff/Admin account (UI expects STAFF)
INSERT INTO users (username, email, password, role)
VALUES ('admin', 'admin@oceanview.test', 'admin123', 'STAFF')
ON DUPLICATE KEY UPDATE username=username;

INSERT INTO room_types (type_name, rate_per_night)
VALUES ('Single', 12000.00), ('Double', 18000.00), ('Family', 25000.00)
ON DUPLICATE KEY UPDATE type_name=type_name;
