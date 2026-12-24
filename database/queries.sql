```sql
-- 1. WHERE: Display completed trips
SELECT *
FROM TRIP
WHERE TripStatus = 'Completed';


-- 2. WHERE: Trips with fare greater than 100
SELECT *
FROM TRIP
WHERE Fare > 100;


-- 3. SUM: Total revenue from paid payments
SELECT SUM(Amount) AS TotalRevenue
FROM PAYMENT
WHERE PaymentStatus = 'Paid';


-- 4. AVG: Average trip fare
SELECT AVG(Fare) AS AverageFare
FROM TRIP;


-- 5. COUNT: Total number of trips
SELECT COUNT(*) AS TotalTrips
FROM TRIP;


-- 6. GROUP BY: Number of trips per driver
SELECT
    DriverID,
    COUNT(*) AS NumberOfTrips
FROM TRIP
WHERE DriverID IS NOT NULL
GROUP BY DriverID;


-- 7. HAVING: Drivers with more than one trip
SELECT
    DriverID,
    COUNT(*) AS NumberOfTrips
FROM TRIP
WHERE DriverID IS NOT NULL
GROUP BY DriverID
HAVING COUNT(*) > 1;


-- 8. INNER JOIN: Trips with rider information
SELECT
    TRIP.TripID,
    RIDER.FirstName AS RiderName,
    TRIP.PickupLocation,
    TRIP.Destination,
    TRIP.Fare
FROM TRIP
INNER JOIN RIDER
    ON TRIP.RiderID = RIDER.RiderID;


-- 9. LEFT JOIN: All trips and their payments
SELECT
    TRIP.TripID,
    TRIP.TripStatus,
    PAYMENT.Amount,
    PAYMENT.PaymentStatus
FROM TRIP
LEFT JOIN PAYMENT
    ON TRIP.TripID = PAYMENT.TripID;


-- 10. RIGHT JOIN: All drivers and their trips
SELECT
    DRIVER.DriverID,
    DRIVER.FirstName AS DriverName,
    TRIP.TripID,
    TRIP.TripStatus
FROM TRIP
RIGHT JOIN DRIVER
    ON TRIP.DriverID = DRIVER.DriverID;
```
