-- Ocean View Resort - Online Room Reservation System (MySQL)
-- RESET + SCHEMA (run this if your DB columns don't match the backend)
DROP DATABASE IF EXISTS ocean_view_resort;
CREATE DATABASE ocean_view_resort;
USE ocean_view_resort;

CREATE TABLE users (
  id INT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(50) NOT NULL UNIQUE,
  email VARCHAR(120) NOT NULL UNIQUE,
  password VARCHAR(255) NOT NULL,
  role VARCHAR(20) NOT NULL DEFAULT 'GUEST',
  created_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE room_types (
  id INT AUTO_INCREMENT PRIMARY KEY,
  type_name VARCHAR(50) NOT NULL UNIQUE,
  rate_per_night DECIMAL(10,2) NOT NULL
);

CREATE TABLE reservations (
  reservation_no VARCHAR(20) PRIMARY KEY,
  guest_name VARCHAR(100) NOT NULL,
  address VARCHAR(255) NOT NULL,
  contact_no VARCHAR(30) NOT NULL,
  room_type_id INT NOT NULL,
  check_in DATE NOT NULL,
  check_out DATE NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_room_type FOREIGN KEY (room_type_id) REFERENCES room_types(id)
);


USE ocean_view_resort;

-- Staff/Admin account (UI expects STAFF)
INSERT INTO users (username, email, password, role)
VALUES ('admin', 'admin@oceanview.test', 'admin123', 'STAFF')
ON DUPLICATE KEY UPDATE username=username;

INSERT INTO room_types (type_name, rate_per_night)
VALUES ('Single', 12000.00), ('Double', 18000.00), ('Family', 25000.00)
ON DUPLICATE KEY UPDATE type_name=type_name;
