-- =========================================================
-- SwiftRide - MySQL Database Drop & Create Schema Script
-- Database Name: swiftride_db
-- Connection Password: root
-- Run this script step-by-step or as a whole to reset DB
-- =========================================================

-- STEP 1: Create and select the database
CREATE DATABASE IF NOT EXISTS swiftride_db;
USE swiftride_db;

-- STEP 2: Drop existing tables in correct dependency order (to prevent Foreign Key constraint errors)
DROP TABLE IF EXISTS tickets;
DROP TABLE IF EXISTS bookings;
DROP TABLE IF EXISTS schedules;
DROP TABLE IF EXISTS routes;
DROP TABLE IF EXISTS buses;
DROP TABLE IF EXISTS users;
DROP TABLE IF EXISTS audit_logs;

-- STEP 3: Create Users Table
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    phone_number VARCHAR(15) NOT NULL,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL DEFAULT 'USER',
    profile_image VARCHAR(255) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- STEP 4: Create Buses Table
CREATE TABLE buses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    bus_name VARCHAR(255) NOT NULL,
    bus_number VARCHAR(50) NOT NULL UNIQUE,
    operator_name VARCHAR(255) NOT NULL,
    bus_type VARCHAR(50) NOT NULL,
    total_seats INT NOT NULL,
    amenities TEXT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- STEP 5: Create Routes Table
CREATE TABLE routes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    source_city VARCHAR(255) NOT NULL,
    destination_city VARCHAR(255) NOT NULL,
    distance DOUBLE NOT NULL,
    duration VARCHAR(50) NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE'
);

-- STEP 6: Create Schedules Table
CREATE TABLE schedules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    bus_id BIGINT NOT NULL,
    route_id BIGINT NOT NULL,
    travel_date DATE NOT NULL,
    departure_time TIME NOT NULL,
    arrival_time TIME NOT NULL,
    ticket_price DOUBLE NOT NULL,
    available_seats INT NOT NULL,
    boarding_point VARCHAR(255) NULL,
    dropping_point VARCHAR(255) NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    FOREIGN KEY (bus_id) REFERENCES buses(id) ON DELETE CASCADE,
    FOREIGN KEY (route_id) REFERENCES routes(id) ON DELETE CASCADE
);

-- STEP 7: Create Bookings Table
CREATE TABLE bookings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_reference VARCHAR(100) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    schedule_id BIGINT NOT NULL,
    seat_numbers VARCHAR(255) NOT NULL,
    passenger_names TEXT NOT NULL,
    passenger_ages VARCHAR(255) NOT NULL,
    passenger_genders VARCHAR(255) NOT NULL,
    booking_status VARCHAR(50) NOT NULL DEFAULT 'BOOKED',
    total_amount DOUBLE NOT NULL,
    booking_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (schedule_id) REFERENCES schedules(id) ON DELETE CASCADE
);

-- STEP 8: Create Tickets Table
CREATE TABLE tickets (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_id BIGINT NOT NULL UNIQUE,
    ticket_path VARCHAR(255) NOT NULL,
    generated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE CASCADE
);

-- STEP 9: Create Audit Logs Table
CREATE TABLE audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    action VARCHAR(100) NOT NULL,
    performed_by VARCHAR(255) NOT NULL,
    timestamp DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    description TEXT NULL
);

-- STEP 10: Create Performance Indexes
CREATE INDEX idx_schedules_search ON schedules (travel_date, status);
CREATE INDEX idx_bookings_user ON bookings (user_id);
CREATE INDEX idx_bookings_ref ON bookings (booking_reference);
