package com.ridelink.integration;

import com.ridelink.entity.Vehicle;
import com.ridelink.entity.Driver;
import com.ridelink.repository.VehicleRepository;
import com.ridelink.repository.DriverRepository;
import com.ridelink.service.VehicleService;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DataIntegrityViolationException;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class VehicleIntegrationTest {

    @Autowired
    private VehicleService vehicleService;

    @Autowired
    private VehicleRepository vehicleRepository;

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

        assertEquals(3L, vehicleRepository.count());
        assertEquals(3L, driverRepository.count());
    }

    // Create a temporary driver without a vehicle
    private Driver createTestDriver(int number) {

        Driver driver = new Driver();

        driver.setFirstName("Integration");
        driver.setLastName("Driver");
        driver.setPhoneNo("0119999999" + number);
        driver.setEmail("vehicle.driver" + number + "@example.com");
        driver.setAvailability("Online");
        driver.setLicenseNo("VEHICLELIC" + number);

        return driverRepository.saveAndFlush(driver);
    }

    // Create reusable vehicle data
    private Vehicle createTestVehicle(Driver driver) {

        Vehicle vehicle = new Vehicle();

        vehicle.setDriver(driver);
        vehicle.setPlateNo("TESTV001");
        vehicle.setColor("Blue");
        vehicle.setModel("Toyota Yaris");
        vehicle.setVehicleType("Car");

        return vehicle;
    }

    // Execute SQL and clear cached entities
    private void flushAndClear() {

        vehicleRepository.flush();
        entityManager.clear();
    }

    // Test 1: Retrieve all vehicles
    @Test
    void testGetAllVehicles() {

        assertEquals(3,
                vehicleService.getAllVehicles().size());
    }

    // Test 2: Retrieve an existing vehicle
    @Test
    void testGetExistingVehicle() {

        Vehicle vehicle = vehicleService
                .getVehicleById(1).orElseThrow();

        assertEquals("ABC123", vehicle.getPlateNo());
        assertEquals("Black", vehicle.getColor());
        assertEquals("Toyota Corolla", vehicle.getModel());
        assertEquals("Car", vehicle.getVehicleType());

        assertEquals(1, vehicle.getDriver().getDriverId());
        assertEquals("Mohamed",
                vehicle.getDriver().getFirstName());
    }

    // Test 3: Retrieve a nonexistent vehicle
    @Test
    void testGetNonexistentVehicle() {

        assertTrue(vehicleService
                .getVehicleById(-1).isEmpty());
    }

    // Test 4: Create a vehicle with a valid driver
    @Test
    void testCreateVehicle() {

        Driver driver = createTestDriver(1);

        Vehicle saved = vehicleService
                .addVehicle(createTestVehicle(driver));

        assertNotNull(saved.getVehicleId());

        flushAndClear();

        Vehicle retrieved = vehicleRepository
                .findById(saved.getVehicleId())
                .orElseThrow();

        assertEquals("TESTV001", retrieved.getPlateNo());
        assertEquals("Blue", retrieved.getColor());
        assertEquals("Toyota Yaris", retrieved.getModel());
        assertEquals("Car", retrieved.getVehicleType());

        assertEquals(driver.getDriverId(),
                retrieved.getDriver().getDriverId());

        assertEquals(4L, vehicleRepository.count());
        assertEquals(4L, driverRepository.count());
    }

    // Test 5: Verify automatic ID generation
    @Test
    void testAutomaticIdGeneration() {

        Driver driver = createTestDriver(1);

        Vehicle vehicle = createTestVehicle(driver);

        vehicle.setVehicleId(-999);

        Vehicle saved = vehicleService.addVehicle(vehicle);

        flushAndClear();

        assertNotNull(saved.getVehicleId());
        assertNotEquals(-999, saved.getVehicleId());
        assertTrue(saved.getVehicleId() > 0);

        assertTrue(vehicleRepository
                .existsById(saved.getVehicleId()));
    }

    // Test 6: Update vehicle details
    @Test
    void testUpdateVehicle() {

        Driver driver = createTestDriver(1);

        Vehicle saved = vehicleService
                .addVehicle(createTestVehicle(driver));

        Integer id = saved.getVehicleId();

        Vehicle updated = new Vehicle();

        updated.setDriver(driver);
        updated.setPlateNo("TESTV002");
        updated.setColor("Red");
        updated.setModel("Honda Civic");
        updated.setVehicleType("Car");

        assertTrue(vehicleService
                .updateVehicle(id, updated).isPresent());

        flushAndClear();

        Vehicle retrieved = vehicleRepository
                .findById(id).orElseThrow();

        assertEquals(id, retrieved.getVehicleId());
        assertEquals("TESTV002", retrieved.getPlateNo());
        assertEquals("Red", retrieved.getColor());
        assertEquals("Honda Civic", retrieved.getModel());
        assertEquals("Car", retrieved.getVehicleType());

        assertEquals(driver.getDriverId(),
                retrieved.getDriver().getDriverId());

        assertEquals(4L, vehicleRepository.count());
    }

    // Test 7: Change the assigned driver
    @Test
    void testChangeAssignedDriver() {

        Driver firstDriver = createTestDriver(1);
        Driver secondDriver = createTestDriver(2);

        Vehicle saved = vehicleService
                .addVehicle(createTestVehicle(firstDriver));

        Integer id = saved.getVehicleId();

        Vehicle updated = createTestVehicle(secondDriver);

        assertTrue(vehicleService
                .updateVehicle(id, updated).isPresent());

        flushAndClear();

        Vehicle retrieved = vehicleRepository
                .findById(id).orElseThrow();

        assertEquals(secondDriver.getDriverId(),
                retrieved.getDriver().getDriverId());

        assertNotEquals(firstDriver.getDriverId(),
                retrieved.getDriver().getDriverId());

        assertEquals(4L, vehicleRepository.count());
        assertEquals(5L, driverRepository.count());
    }

    // Test 8: Update a nonexistent vehicle
    @Test
    void testUpdateNonexistentVehicle() {

        Driver driver = driverRepository
                .findById(1).orElseThrow();

        assertTrue(vehicleService
                .updateVehicle(-1, createTestVehicle(driver))
                .isEmpty());

        assertEquals(3L, vehicleRepository.count());
    }

    // Test 9: Delete an existing vehicle
    @Test
    void testDeleteVehicle() {

        Driver driver = createTestDriver(1);

        Vehicle saved = vehicleService
                .addVehicle(createTestVehicle(driver));

        Integer id = saved.getVehicleId();

        flushAndClear();

        assertTrue(vehicleService.deleteVehicle(id));

        flushAndClear();

        assertFalse(vehicleRepository.existsById(id));
        assertEquals(3L, vehicleRepository.count());

        // Deleting a vehicle must not delete its driver
        assertTrue(driverRepository
                .existsById(driver.getDriverId()));

        assertEquals(4L, driverRepository.count());
    }

    // Test 10: Delete a nonexistent vehicle
    @Test
    void testDeleteNonexistentVehicle() {

        assertFalse(vehicleService.deleteVehicle(-1));

        assertEquals(3L, vehicleRepository.count());
    }

    // Test 11: Verify vehicle count after insertion
    @Test
    void testCountVehicles() {

        assertEquals(3L, vehicleService.countVehicles());

        Driver driver = createTestDriver(1);

        vehicleService.addVehicle(createTestVehicle(driver));

        flushAndClear();

        assertEquals(4L, vehicleService.countVehicles());
    }

    // Test 12: Reject a missing driver
    @Test
    void testMissingDriverRejected() {

        Vehicle vehicle = createTestVehicle(null);

        IllegalArgumentException exception =
                assertThrows(IllegalArgumentException.class,
                        () -> vehicleService.addVehicle(vehicle));

        assertEquals("Driver ID is required",
                exception.getMessage());

        assertEquals(3L, vehicleRepository.count());
    }

    // Test 13: Reject a missing driver ID
    @Test
    void testMissingDriverIdRejected() {

        Driver driver = new Driver();

        Vehicle vehicle = createTestVehicle(driver);

        IllegalArgumentException exception =
                assertThrows(IllegalArgumentException.class,
                        () -> vehicleService.addVehicle(vehicle));

        assertEquals("Driver ID is required",
                exception.getMessage());

        assertEquals(3L, vehicleRepository.count());
    }

    // Test 14: Reject a nonexistent driver
    @Test
    void testNonexistentDriverRejected() {

        Driver driver = new Driver();

        driver.setDriverId(-1);

        Vehicle vehicle = createTestVehicle(driver);

        IllegalArgumentException exception =
                assertThrows(IllegalArgumentException.class,
                        () -> vehicleService.addVehicle(vehicle));

        assertEquals("Driver not found",
                exception.getMessage());

        assertEquals(3L, vehicleRepository.count());
    }

    // Test 15: Reject a duplicate plate number
    @Test
    void testDuplicatePlateRejected() {

        Driver driver = createTestDriver(1);

        Vehicle vehicle = createTestVehicle(driver);

        vehicle.setPlateNo("ABC123");

        assertThrows(DataIntegrityViolationException.class,
                () -> {
                    vehicleService.addVehicle(vehicle);
                    vehicleRepository.flush();
                });
    }

    // Test 16: Reject two vehicles for the same driver
    @Test
    void testDuplicateDriverRejected() {

        Driver driver = driverRepository
                .findById(1).orElseThrow();

        Vehicle vehicle = createTestVehicle(driver);

        assertThrows(DataIntegrityViolationException.class,
                () -> {
                    vehicleService.addVehicle(vehicle);
                    vehicleRepository.flush();
                });
    }

    // Test 17: Verify actual MySQL foreign key enforcement
    @Test
    void testInvalidForeignKeyRejected() {

        assertFalse(driverRepository.existsById(-1));

        DataIntegrityViolationException exception =
                assertThrows(DataIntegrityViolationException.class,
                        () -> jdbcTemplate.update(
                                "INSERT INTO vehicle " +
                                "(DriverID, PlateNo, Color, Model, VehicleType) " +
                                "VALUES (?, ?, ?, ?, ?)",
                                -1,
                                "TESTFK001",
                                "Blue",
                                "Toyota Yaris",
                                "Car"));

        assertInstanceOf(java.sql.SQLException.class,
                exception.getMostSpecificCause());

        java.sql.SQLException sqlException =
                (java.sql.SQLException)
                        exception.getMostSpecificCause();

        // MySQL error 1452: foreign key violation
        assertEquals(1452, sqlException.getErrorCode());
    }
}
