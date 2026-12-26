
CREATE TABLE rider (
    RiderID INT AUTO_INCREMENT PRIMARY KEY,
    FirstName VARCHAR(50) NOT NULL,
    LastName VARCHAR(50) NOT NULL,
    PhoneNo VARCHAR(20) NOT NULL UNIQUE,
    Email VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE driver (
    DriverID INT AUTO_INCREMENT PRIMARY KEY,
    FirstName VARCHAR(50) NOT NULL,
    LastName VARCHAR(50) NOT NULL,
    PhoneNo VARCHAR(20) NOT NULL UNIQUE,
    Email VARCHAR(100) NOT NULL UNIQUE,
    Availability VARCHAR(20) NOT NULL,
    LicenseNo VARCHAR(50) NOT NULL UNIQUE
);

CREATE TABLE vehicle (
    VehicleID INT AUTO_INCREMENT PRIMARY KEY,
    DriverID INT NOT NULL UNIQUE,
    PlateNo VARCHAR(20) NOT NULL UNIQUE,
    Color VARCHAR(30),
    Model VARCHAR(50) NOT NULL,
    VehicleType VARCHAR(30) NOT NULL,
    FOREIGN KEY (DriverID) REFERENCES driver(DriverID)
);

CREATE TABLE trip (
    TripID INT AUTO_INCREMENT PRIMARY KEY,
    RiderID INT NOT NULL,
    DriverID INT NULL,
    PickupLocation VARCHAR(255) NOT NULL,
    Destination VARCHAR(255) NOT NULL,
    TripDate DATETIME NOT NULL,
    TripType VARCHAR(20) NOT NULL,
    Fare DECIMAL(10,2) NOT NULL CHECK (Fare >= 0),
    TripStatus VARCHAR(20) NOT NULL,
    FOREIGN KEY (RiderID) REFERENCES rider(RiderID),
    FOREIGN KEY (DriverID) REFERENCES driver(DriverID)
);

CREATE TABLE payment (
    PaymentID INT AUTO_INCREMENT PRIMARY KEY,
    TripID INT NOT NULL UNIQUE,
    Amount DECIMAL(10,2) NOT NULL CHECK (Amount >= 0),
    Method VARCHAR(30) NOT NULL,
    PaymentDate DATETIME,
    PaymentStatus VARCHAR(20) NOT NULL,
    FOREIGN KEY (TripID) REFERENCES trip(TripID)
);

CREATE TABLE rating (
    RatingID INT AUTO_INCREMENT PRIMARY KEY,
    TripID INT NOT NULL UNIQUE,
    Score INT NOT NULL CHECK (Score BETWEEN 1 AND 5),
    Comment VARCHAR(500),
    RatingDate DATE NOT NULL,
    FOREIGN KEY (TripID) REFERENCES trip(TripID)
);
INSERT INTO rider (FirstName, LastName, PhoneNo, Email)
VALUES
('Ahmed', 'Hassan', '01011111111', 'ahmed@gmail.com'),
('Mona', 'Ali', '01022222222', 'mona@gmail.com'),
('Omar', 'Khaled', '01033333333', 'omar@gmail.com');

INSERT INTO driver
(FirstName, LastName, PhoneNo, Email, Availability, LicenseNo)
VALUES
('Mohamed', 'Ibrahim', '01111111111', 'mohamed@gmail.com', 'Online', 'LIC001'),
('Sara', 'Mahmoud', '01122222222', 'sara@gmail.com', 'Offline', 'LIC002'),
('Youssef', 'Adel', '01133333333', 'youssef@gmail.com', 'Online', 'LIC003');

INSERT INTO vehicle
(DriverID, PlateNo, Color, Model, VehicleType)
VALUES
(1, 'ABC123', 'Black', 'Toyota Corolla', 'Car'),
(2, 'DEF456', 'White', 'Hyundai Elantra', 'Car'),
(3, 'GHI789', 'Silver', 'Nissan Sunny', 'Car');

INSERT INTO trip
(RiderID, DriverID, PickupLocation, Destination,
 TripDate, TripType, Fare, TripStatus)
VALUES
(1, 1, 'Giza', 'Cairo', '2026-12-20 10:00:00', 'Ride', 150.00, 'Completed'),
(2, 2, 'Dokki', 'Maadi', '2026-12-20 12:00:00', 'Ride', 200.00, 'Completed'),
(3, 3, 'Nasr City', 'Heliopolis', '2026-12-21 09:00:00', 'Delivery', 100.00, 'Completed'),
(1, NULL, 'Giza', 'October', '2026-12-21 14:00:00', 'Ride', 120.00, 'Pending'),
(2, 1, 'Mohandessin', 'Zamalek', '2026-12-22 16:00:00', 'Ride', 90.00, 'Completed');

INSERT INTO payment
(TripID, Amount, Method, PaymentDate, PaymentStatus)
VALUES
(1, 150.00, 'Cash', '2026-12-20 10:30:00', 'Paid'),
(2, 200.00, 'Card', '2026-12-20 12:30:00', 'Paid'),
(3, 100.00, 'Cash', '2026-12-21 09:30:00', 'Paid'),
(5, 90.00, 'Card', '2026-12-22 16:30:00', 'Paid');

INSERT INTO rating
(TripID, Score, Comment, RatingDate)
VALUES
(1, 5, 'Excellent service', '2026-12-20'),
(2, 4, 'Good driver', '2026-12-20'),
(3, 5, 'Very good delivery', '2026-12-21'),
(5, 4, 'Good experience', '2026-12-22');

SELECT * FROM rider;
SELECT * FROM driver;
SELECT * FROM vehicle;
SELECT * FROM trip;
SELECT * FROM payment;
SELECT * FROM rating;

SELECT
    trip.TripID,
    rider.FirstName AS RiderName,
    driver.FirstName AS DriverName,
    trip.PickupLocation,
    trip.Destination,
    trip.Fare,
    trip.TripStatus
FROM trip
JOIN rider
    ON trip.RiderID = rider.RiderID
LEFT JOIN driver
    ON trip.DriverID = driver.DriverID;

    SELECT
    trip.TripID,
    trip.TripStatus,
    payment.Amount,
    payment.Method,
    payment.PaymentStatus,
    rating.Score,
    rating.Comment
FROM trip
LEFT JOIN payment
    ON trip.TripID = payment.TripID
LEFT JOIN rating
    ON trip.TripID = rating.TripID;

    SELECT
    driver.DriverID,
    driver.FirstName AS DriverName,
    driver.Availability,
    vehicle.Model,
    vehicle.Color,
    vehicle.PlateNo,
    vehicle.VehicleType
FROM driver
JOIN vehicle
    ON driver.DriverID = vehicle.DriverID;
