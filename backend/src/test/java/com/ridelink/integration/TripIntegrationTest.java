package com.ridelink.integration;

import com.ridelink.entity.Trip;
import com.ridelink.entity.Rider;
import com.ridelink.entity.Driver;

import com.ridelink.repository.TripRepository;
import com.ridelink.repository.RiderRepository;
import com.ridelink.repository.DriverRepository;

import com.ridelink.service.TripService;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TripIntegrationTest {

    @Autowired
    private TripService tripService;

    @Autowired
    private TripRepository tripRepository;

    @Autowired
    private RiderRepository riderRepository;

    @Autowired
    private DriverRepository driverRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    // Verify database isolation before every test
    @BeforeEach
    void verifyTestDatabase() {

        assertEquals("ridelink_test",
                jdbcTemplate.queryForObject(
                        "SELECT DATABASE()", String.class));

        assertEquals("ridelink_test_app@localhost",
                jdbcTemplate.queryForObject(
                        "SELECT CURRENT_USER()", String.class));

        assertEquals(5L, tripRepository.count());
        assertEquals(3L, riderRepository.count());
        assertEquals(3L, driverRepository.count());
    }

    // Create reusable test trip
    private Trip createTestTrip() {

        Trip trip = new Trip();

        trip.setRider(riderRepository
                .findById(1).orElseThrow());

        trip.setDriver(driverRepository
                .findById(1).orElseThrow());

        trip.setPickupLocation("Test Pickup");
        trip.setDestination("Test Destination");

        trip.setTripDate(
                LocalDateTime.of(2026, 12, 26, 10, 0));

        trip.setTripType("Ride");
        trip.setFare(new BigDecimal("125.00"));
        trip.setTripStatus("Pending");

        return trip;
    }

    // Execute SQL and clear cached entities
    private void flushAndClear() {

        tripRepository.flush();
        entityManager.clear();
    }

    // Retrieve a trip directly from the database
    private Trip reloadTrip(Integer id) {

        flushAndClear();

        return tripRepository.findById(id).orElseThrow();
    }

    // Test 1: Retrieve all trips
    @Test
    void testGetAllTrips() {

        assertEquals(5, tripService.getAllTrips().size());
    }

    // Test 2: Retrieve an existing trip
    @Test
    void testGetExistingTrip() {

        Trip trip = tripService
                .getTripById(1).orElseThrow();

        assertEquals("Giza", trip.getPickupLocation());
        assertEquals("Cairo", trip.getDestination());
        assertEquals("Ride", trip.getTripType());
        assertEquals("Completed", trip.getTripStatus());

        assertEquals(0,
                new BigDecimal("150.00")
                        .compareTo(trip.getFare()));

        assertEquals(1, trip.getRider().getRiderId());
        assertEquals(1, trip.getDriver().getDriverId());
    }

    // Test 3: Retrieve a nonexistent trip
    @Test
    void testGetNonexistentTrip() {

        assertTrue(tripService
                .getTripById(-1).isEmpty());
    }

    // Test 4: Create a valid trip
    @Test
    void testCreateTrip() {

        Trip saved = tripService.addTrip(createTestTrip());

        assertNotNull(saved.getTripId());

        Trip retrieved = reloadTrip(saved.getTripId());

        assertEquals("Test Pickup",
                retrieved.getPickupLocation());

        assertEquals("Test Destination",
                retrieved.getDestination());

        assertEquals("Ride", retrieved.getTripType());
        assertEquals("Pending", retrieved.getTripStatus());

        assertEquals(0,
                new BigDecimal("125.00")
                        .compareTo(retrieved.getFare()));

        assertEquals(LocalDateTime.of(2026, 12, 26, 10, 0),
                retrieved.getTripDate());

        assertEquals(1, retrieved.getRider().getRiderId());
        assertEquals(1, retrieved.getDriver().getDriverId());

        assertEquals(6L, tripRepository.count());
    }

    // Test 5: Automatic ID generation
    @Test
    void testAutomaticIdGeneration() {

        Trip trip = createTestTrip();

        trip.setTripId(-999);

        Trip saved = tripService.addTrip(trip);

        flushAndClear();

        assertNotNull(saved.getTripId());
        assertNotEquals(-999, saved.getTripId());
        assertTrue(saved.getTripId() > 0);

        assertTrue(tripRepository
                .existsById(saved.getTripId()));
    }

    // Test 6: Create a trip without a driver
    @Test
    void testCreateTripWithoutDriver() {

        Trip trip = createTestTrip();

        trip.setDriver(null);

        Trip saved = tripService.addTrip(trip);

        Trip retrieved = reloadTrip(saved.getTripId());

        assertNull(retrieved.getDriver());
        assertEquals(1, retrieved.getRider().getRiderId());
        assertEquals(6L, tripRepository.count());
    }

    // Test 7: Verify default trip date
    @Test
    void testDefaultTripDate() {

        Trip trip = createTestTrip();

        trip.setTripDate(null);

        LocalDateTime before =
                LocalDateTime.now().minusSeconds(1);

        Trip saved = tripService.addTrip(trip);

        Trip retrieved = reloadTrip(saved.getTripId());

        LocalDateTime after =
                LocalDateTime.now().plusSeconds(1);

        assertNotNull(retrieved.getTripDate());

        assertFalse(retrieved.getTripDate().isBefore(before));
        assertFalse(retrieved.getTripDate().isAfter(after));
    }

    // Test 8: Verify default Pending status
    @Test
    void testDefaultTripStatus() {

        Trip trip = createTestTrip();

        trip.setTripStatus(null);

        Trip saved = tripService.addTrip(trip);

        Trip retrieved = reloadTrip(saved.getTripId());

        assertEquals("Pending", retrieved.getTripStatus());
    }

    // Test 9: Update trip details
    @Test
    void testUpdateTrip() {

        Trip saved = tripService.addTrip(createTestTrip());

        Integer id = saved.getTripId();

        Trip updated = createTestTrip();

        updated.setPickupLocation("Updated Pickup");
        updated.setDestination("Updated Destination");

        updated.setTripDate(
                LocalDateTime.of(2026, 12, 26, 12, 0));

        updated.setTripType("Delivery");
        updated.setFare(new BigDecimal("175.00"));
        updated.setTripStatus("Completed");

        assertTrue(tripService
                .updateTrip(id, updated).isPresent());

        Trip retrieved = reloadTrip(id);

        assertEquals(id, retrieved.getTripId());

        assertEquals("Updated Pickup",
                retrieved.getPickupLocation());

        assertEquals("Updated Destination",
                retrieved.getDestination());

        assertEquals("Delivery", retrieved.getTripType());
        assertEquals("Completed", retrieved.getTripStatus());

        assertEquals(0,
                new BigDecimal("175.00")
                        .compareTo(retrieved.getFare()));

        assertEquals(LocalDateTime.of(2026, 12, 26, 12, 0),
                retrieved.getTripDate());

        assertEquals(6L, tripRepository.count());
    }

    // Test 10: Change the assigned rider
    @Test
    void testChangeRider() {

        Trip saved = tripService.addTrip(createTestTrip());

        Trip updated = createTestTrip();

        updated.setRider(riderRepository
                .findById(2).orElseThrow());

        assertTrue(tripService
                .updateTrip(saved.getTripId(), updated)
                .isPresent());

        Trip retrieved = reloadTrip(saved.getTripId());

        assertEquals(2, retrieved.getRider().getRiderId());
    }

    // Test 11: Change the assigned driver
    @Test
    void testChangeDriver() {

        Trip saved = tripService.addTrip(createTestTrip());

        Trip updated = createTestTrip();

        updated.setDriver(driverRepository
                .findById(2).orElseThrow());

        assertTrue(tripService
                .updateTrip(saved.getTripId(), updated)
                .isPresent());

        Trip retrieved = reloadTrip(saved.getTripId());

        assertEquals(2, retrieved.getDriver().getDriverId());
    }

    // Test 12: Remove driver assignment
    @Test
    void testRemoveDriver() {

        Trip saved = tripService.addTrip(createTestTrip());

        Trip updated = createTestTrip();

        updated.setDriver(null);

        assertTrue(tripService
                .updateTrip(saved.getTripId(), updated)
                .isPresent());

        Trip retrieved = reloadTrip(saved.getTripId());

        assertNull(retrieved.getDriver());
    }

    // Test 13: Update a nonexistent trip
    @Test
    void testUpdateNonexistentTrip() {

        assertTrue(tripService
                .updateTrip(-1, createTestTrip())
                .isEmpty());

        assertEquals(5L, tripRepository.count());
    }

    // Test 14: Delete an existing trip
    @Test
    void testDeleteTrip() {

        Trip saved = tripService.addTrip(createTestTrip());

        Integer id = saved.getTripId();

        flushAndClear();

        assertTrue(tripService.deleteTrip(id));

        flushAndClear();

        assertFalse(tripRepository.existsById(id));

        assertEquals(5L, tripRepository.count());

        // Deleting a trip must preserve its rider and driver
        assertEquals(3L, riderRepository.count());
        assertEquals(3L, driverRepository.count());
    }

    // Test 15: Delete a nonexistent trip
    @Test
    void testDeleteNonexistentTrip() {

        assertFalse(tripService.deleteTrip(-1));

        assertEquals(5L, tripRepository.count());
    }

    // Test 16: Verify trip count
    @Test
    void testCountTrips() {

        assertEquals(5L, tripService.countTrips());

        tripService.addTrip(createTestTrip());

        flushAndClear();

        assertEquals(6L, tripService.countTrips());
    }

    // Test 17: Reject missing rider
    @Test
    void testMissingRiderRejected() {

        Trip trip = createTestTrip();

        trip.setRider(null);

        IllegalArgumentException exception =
                assertThrows(IllegalArgumentException.class,
                        () -> tripService.addTrip(trip));

        assertEquals("Rider ID is required",
                exception.getMessage());

        assertEquals(5L, tripRepository.count());
    }

    // Test 18: Reject missing rider ID
    @Test
    void testMissingRiderIdRejected() {

        Trip trip = createTestTrip();

        trip.setRider(new Rider());

        IllegalArgumentException exception =
                assertThrows(IllegalArgumentException.class,
                        () -> tripService.addTrip(trip));

        assertEquals("Rider ID is required",
                exception.getMessage());

        assertEquals(5L, tripRepository.count());
    }

    // Test 19: Reject nonexistent rider
    @Test
    void testNonexistentRiderRejected() {

        Trip trip = createTestTrip();

        Rider rider = new Rider();

        rider.setRiderId(-1);
        trip.setRider(rider);

        IllegalArgumentException exception =
                assertThrows(IllegalArgumentException.class,
                        () -> tripService.addTrip(trip));

        assertEquals("Rider not found",
                exception.getMessage());

        assertEquals(5L, tripRepository.count());
    }

    // Test 20: Reject missing driver ID
    @Test
    void testMissingDriverIdRejected() {

        Trip trip = createTestTrip();

        trip.setDriver(new Driver());

        IllegalArgumentException exception =
                assertThrows(IllegalArgumentException.class,
                        () -> tripService.addTrip(trip));

        assertEquals("Driver ID is required",
                exception.getMessage());

        assertEquals(5L, tripRepository.count());
    }

    // Test 21: Reject nonexistent driver
    @Test
    void testNonexistentDriverRejected() {

        Trip trip = createTestTrip();

        Driver driver = new Driver();

        driver.setDriverId(-1);
        trip.setDriver(driver);

        IllegalArgumentException exception =
                assertThrows(IllegalArgumentException.class,
                        () -> tripService.addTrip(trip));

        assertEquals("Driver not found",
                exception.getMessage());

        assertEquals(5L, tripRepository.count());
    }

    // Helper: Verify MySQL foreign key error
    private void verifyForeignKeyViolation(
            int riderId, int driverId) {

        DataIntegrityViolationException exception =
                assertThrows(DataIntegrityViolationException.class,
                        () -> jdbcTemplate.update(
                                "INSERT INTO trip " +
                                "(RiderID, DriverID, PickupLocation, " +
                                "Destination, TripDate, TripType, " +
                                "Fare, TripStatus) " +
                                "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                                riderId,
                                driverId,
                                "Test Pickup",
                                "Test Destination",
                                java.sql.Timestamp.valueOf(
                                    "2026-12-26 10:00:00"),
                                "Ride",
                                new BigDecimal("125.00"),
                                "Pending"));

        assertInstanceOf(java.sql.SQLException.class,
                exception.getMostSpecificCause());

        java.sql.SQLException sqlException =
                (java.sql.SQLException)
                        exception.getMostSpecificCause();

        assertEquals(1452, sqlException.getErrorCode());
    }

    // Test 22: Verify Rider foreign key enforcement
    @Test
    void testInvalidRiderForeignKey() {

        assertFalse(riderRepository.existsById(-1));

        verifyForeignKeyViolation(-1, 1);
    }

    // Test 23: Verify Driver foreign key enforcement
    @Test
    void testInvalidDriverForeignKey() {

        assertFalse(driverRepository.existsById(-1));

        verifyForeignKeyViolation(1, -1);
    }

    // Test 24: Reject deletion of a referenced trip
    @Test
    void testReferencedTripDeletionRejected() {

        assertThrows(DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(
                        "DELETE FROM trip WHERE TripID = ?", 1));
    }
}
