# RideLink – Relational Schema Design

## 1. Introduction

The relational schema represents the database structure of the RideLink system. It converts the Entity Relationship Diagram (ERD) into relational tables. Each table stores specific information about riders, drivers, vehicles, trips, payments, and ratings.

The database consists of six main tables:

1. RIDER
2. DRIVER
3. VEHICLE
4. TRIP
5. PAYMENT
6. RATING

## 2. Database Tables

### Table 1 – RIDER

**Description:** Stores information about people requesting rides and deliveries.

| Attribute | Data Type | Key / Constraint |
|---|---|---|
| RiderID | INT | PK, AUTO_INCREMENT |
| FirstName | VARCHAR(50) | NOT NULL |
| LastName | VARCHAR(50) | NOT NULL |
| PhoneNo | VARCHAR(20) | UNIQUE, NOT NULL |
| Email | VARCHAR(100) | UNIQUE, NOT NULL |

### Table 2 – DRIVER

**Description:** Stores information about drivers providing ride and delivery services.

| Attribute | Data Type | Key / Constraint |
|---|---|---|
| DriverID | INT | PK, AUTO_INCREMENT |
| FirstName | VARCHAR(50) | NOT NULL |
| LastName | VARCHAR(50) | NOT NULL |
| PhoneNo | VARCHAR(20) | UNIQUE, NOT NULL |
| Email | VARCHAR(100) | UNIQUE, NOT NULL |
| Availability | VARCHAR(20) | NOT NULL |
| LicenseNo | VARCHAR(50) | UNIQUE, NOT NULL |

### Table 3 – VEHICLE

**Description:** Stores information about the vehicles used by drivers.

| Attribute | Data Type | Key / Constraint |
|---|---|---|
| VehicleID | INT | PK, AUTO_INCREMENT |
| DriverID | INT | FK, UNIQUE, NOT NULL |
| PlateNo | VARCHAR(20) | UNIQUE, NOT NULL |
| Color | VARCHAR(30) | |
| Model | VARCHAR(50) | NOT NULL |
| VehicleType | VARCHAR(30) | NOT NULL |

**Foreign Key:**
- DriverID references DRIVER(DriverID).

**Relationship:** Each driver has one vehicle, and each vehicle belongs to one driver. The UNIQUE constraint on DriverID ensures that a driver cannot have multiple vehicle records.

### Table 4 – TRIP

**Description:** Stores information about ride and delivery requests, including their locations, dates, fares, and statuses.

| Attribute | Data Type | Key / Constraint |
|---|---|---|
| TripID | INT | PK, AUTO_INCREMENT |
| RiderID | INT | FK, NOT NULL |
| DriverID | INT | FK, NULL |
| PickupLocation | VARCHAR(255) | NOT NULL |
| Destination | VARCHAR(255) | NOT NULL |
| TripDate | DATETIME | NOT NULL |
| TripType | VARCHAR(20) | NOT NULL |
| Fare | DECIMAL(10,2) | NOT NULL, CHECK (Fare >= 0) |
| TripStatus | VARCHAR(20) | NOT NULL |

**Foreign Keys:**
- RiderID references RIDER(RiderID).
- DriverID references DRIVER(DriverID).

**Explanation:**
- RiderID identifies the rider who requested the trip.
- DriverID identifies the driver assigned to the trip.
- DriverID is allowed to be NULL because a trip can be requested before a driver accepts it.
- Fare must be zero or a positive value.

### Table 5 – PAYMENT

**Description:** Stores payment information associated with trips.

| Attribute | Data Type | Key / Constraint |
|---|---|---|
| PaymentID | INT | PK, AUTO_INCREMENT |
| TripID | INT | FK, UNIQUE, NOT NULL |
| Amount | DECIMAL(10,2) | NOT NULL, CHECK (Amount >= 0) |
| Method | VARCHAR(30) | NOT NULL |
| PaymentDate | DATETIME | NULL |
| PaymentStatus | VARCHAR(20) | NOT NULL |

**Foreign Key:**
- TripID references TRIP(TripID).

**Explanation:**
The UNIQUE constraint on TripID ensures that each trip can have at most one payment record.

### Table 6 – RATING

**Description:** Stores feedback and ratings submitted by riders after completing trips.

| Attribute | Data Type | Key / Constraint |
|---|---|---|
| RatingID | INT | PK, AUTO_INCREMENT |
| TripID | INT | FK, UNIQUE, NOT NULL |
| Score | INT | NOT NULL, CHECK (Score BETWEEN 1 AND 5) |
| Comment | VARCHAR(500) | NULL |
| RatingDate | DATE | NOT NULL |

**Foreign Key:**
- TripID references TRIP(TripID).

**Explanation:**
- The Score must be between 1 and 5.
- The UNIQUE constraint on TripID ensures that each trip can receive at most one rating.

## 3. Primary Keys

Each table has a primary key that uniquely identifies every record.

| Table | Primary Key |
|---|---|
| RIDER | RiderID |
| DRIVER | DriverID |
| VEHICLE | VehicleID |
| TRIP | TripID |
| PAYMENT | PaymentID |
| RATING | RatingID |

All primary keys use INT with AUTO_INCREMENT to generate unique identifiers automatically.

## 4. Foreign Keys and Relationships

The following foreign keys connect the database tables:

| Table | Foreign Key | References |
|---|---|---|
| VEHICLE | DriverID | DRIVER(DriverID) |
| TRIP | RiderID | RIDER(RiderID) |
| TRIP | DriverID | DRIVER(DriverID) |
| PAYMENT | TripID | TRIP(TripID) |
| RATING | TripID | TRIP(TripID) |

## 5. Relationship Summary

| Relationship | Cardinality | Description |
|---|---|---|
| RIDER – TRIP | 1:M | One rider can request multiple trips, while each trip belongs to one rider. |
| DRIVER – TRIP | 1:M | One driver can accept multiple trips over time, while a trip can have zero or one assigned driver. |
| DRIVER – VEHICLE | 1:1 | Each driver has one vehicle, and each vehicle belongs to one driver. |
| TRIP – PAYMENT | 1:0..1 | A trip can have zero or one payment record. |
| TRIP – RATING | 1:0..1 | A trip can have zero or one rating. |

## 6. Constraints and Business Rules

The following constraints are applied to maintain data accuracy and consistency:

1. All primary keys must be unique and cannot contain NULL values.
2. Rider and driver email addresses must be unique.
3. Rider and driver phone numbers must be unique.
4. Driver license numbers must be unique.
5. Vehicle plate numbers must be unique.
6. Each driver can have only one vehicle.
7. Every trip must belong to an existing rider.
8. A trip can initially have no assigned driver.
9. Each trip can have at most one payment record.
10. Each trip can have at most one rating.
11. Rating scores must be between 1 and 5.
12. Trip fares and payment amounts cannot be negative.
13. Ratings can only be submitted for completed trips.
14. Trip types are limited to Ride and Delivery.
15. Driver availability can be Online or Offline.

## 7. Conclusion

The RideLink relational schema provides an organized database structure for managing riders, drivers, vehicles, trips, payments, and ratings. Primary keys, foreign keys, unique constraints, and validation rules help maintain data integrity and establish the relationships between the six tables.
