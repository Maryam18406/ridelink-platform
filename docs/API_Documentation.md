# RideLink API Documentation

## 1. Overview

The RideLink backend is developed using Java Spring Boot,
Spring Data JPA, Maven and MySQL.

The REST API supports the management of riders, drivers,
vehicles, trips, payments and ratings.

## 2. Base URL

http://localhost:8090

Content-Type: application/json

The frontend should use relative API URLs when served
through the same Spring Boot application.

## 3. API Modules

| Module | Base Endpoint |
|---|---|
| Riders | /api/riders |
| Drivers | /api/drivers |
| Vehicles | /api/vehicles |
| Trips | /api/trips |
| Payments | /api/payments |
| Ratings | /api/ratings |

## 4. CRUD Operations

All six modules support the following operations.
The Rider module is used as an example.

| Method | Endpoint | Description |
|---|---|---|
| GET | /api/riders | Retrieve all riders |
| GET | /api/riders/{id} | Retrieve a specific rider |
| POST | /api/riders | Create a rider |
| PUT | /api/riders/{id} | Update a rider |
| DELETE | /api/riders/{id} | Delete a rider |
| GET | /api/riders/count | Count riders |

Replace "riders" with the relevant module name
to access the other entities.

## 5. Dashboard Endpoints

| Method | Endpoint | Description |
|---|---|---|
| GET | /api/riders/count | Total riders |
| GET | /api/drivers/count | Total drivers |
| GET | /api/vehicles/count | Total vehicles |
| GET | /api/trips/count | Total trips |
| GET | /api/payments/count | Total payments |
| GET | /api/ratings/count | Total ratings |
| GET | /api/payments/revenue | Total revenue |
| GET | /api/ratings/average | Average rating |

## 6. JSON Request Examples

Use POST to create records and PUT with the record ID
in the URL to update existing records.

### 6.1 Rider

POST /api/riders

```json
{
  "firstName": "Test",
  "lastName": "Rider",
  "phoneNo": "01099999999",
  "email": "testrider@example.com"
}
```

### 6.2 Driver

POST /api/drivers

```json
{
  "firstName": "Test",
  "lastName": "Driver",
  "phoneNo": "01199999999",
  "email": "testdriver@example.com",
  "availability": "Online",
  "licenseNo": "TEST004"
}
```

### 6.3 Vehicle

POST /api/vehicles

```json
{
  "driver": {
    "driverId": 4
  },
  "plateNo": "TEST123",
  "color": "White",
  "model": "Toyota Yaris",
  "vehicleType": "Car"
}
```

The driver must exist and must not already have a vehicle.

### 6.4 Trip

POST /api/trips

```json
{
  "rider": {
    "riderId": 1
  },
  "driver": {
    "driverId": 1
  },
  "pickupLocation": "Giza",
  "destination": "Cairo",
  "tripDate": "2026-12-25T15:00:00",
  "tripType": "Ride",
  "fare": 150.00,
  "tripStatus": "Pending"
}
```

Supported trip types: Ride and Delivery.

Example trip statuses: Pending and Completed.

A trip can initially have an unassigned driver
by setting the driver field to null.

### 6.5 Payment

POST /api/payments

```json
{
  "trip": {
    "tripId": 4
  },
  "amount": 120.00,
  "method": "Cash",
  "paymentDate": "2026-12-25T15:30:00",
  "paymentStatus": "Paid"
}
```

### 6.6 Rating

POST /api/ratings

```json
{
  "trip": {
    "tripId": 4
  },
  "score": 5,
  "comment": "Excellent service",
  "ratingDate": "2026-12-25"
}
```

Rating scores must be between 1 and 5.

## 7. Database Relationships

- A rider can have multiple trips.
- A driver can have multiple trips.
- A driver can have at most one vehicle.
- A trip can have at most one payment.
- A trip can have at most one rating.

Use existing database IDs when creating related records.
The IDs in the examples are illustrative and must be
replaced with appropriate IDs from the database.

Primary keys are automatically generated.

## 8. HTTP Status Codes

| Status | Meaning |
|---|---|
| 200 OK | Successful retrieval or update |
| 201 Created | Record created successfully |
| 204 No Content | Record deleted successfully |
| 400 Bad Request | Invalid request or validation failure |
| 404 Not Found | Requested record does not exist |
| 409 Conflict | Duplicate record or database relationship conflict |

## 9. Validation and Error Handling

Example validation response:

```json
{
  "timestamp": "2026-12-25T17:31:12",
  "status": 400,
  "error": "Validation Failed",
  "errors": {
    "email": "Invalid email format"
  }
}
```

Example duplicate record response:

```json
{
  "status": 409,
  "error": "Conflict",
  "message": "A record with these unique details already exists"
}
```

The frontend should display appropriate validation
messages to users.

Some responses, including successful DELETE requests
and certain 404 responses, have an empty response body.

## 10. Frontend Integration

Example JavaScript request:

```javascript
async function loadRiders() {
    const response = await fetch('/api/riders');

    if (!response.ok) {
        throw new Error('Failed to load riders');
    }

    const riders = await response.json();
    console.log(riders);
    return riders;
}
```

Dashboard example:

```javascript
async function loadRevenue() {
    const response = await fetch('/api/payments/revenue');

    if (!response.ok) {
        throw new Error('Failed to load revenue');
    }

    return await response.json();
}
```

## 11. Frontend Project Structure

Place frontend files inside the backend project:

- backend/src/main/resources/templates/
- backend/src/main/resources/static/css/
- backend/src/main/resources/static/js/
- backend/src/main/resources/static/images/

Recommended pages:

- Dashboard
- Rider Management
- Driver Management
- Vehicle Management
- Trip Management
- Payment Management
- Rating Management
- AI Assistant

A page controller may be added to serve Thymeleaf templates.

## 12. Testing Status

- Initial manual CRUD testing completed.
- All 12 selected validation tests passed.
- All 8 database verification checks passed.
- All 8 Rider regression smoke checks passed.

## 13. Current Limitations

The backend is intended for local development and
frontend integration.

Authentication, authorization, comprehensive security
testing, automated testing, full regression testing,
GPT integration and production deployment are not
included in the completed backend handover checks.
