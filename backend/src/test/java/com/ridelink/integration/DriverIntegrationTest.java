package com.ridelink.integration;

import com.ridelink.entity.Driver;
import com.ridelink.repository.DriverRepository;
import com.ridelink.service.DriverService;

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
class DriverIntegrationTest {

    @Autowired
    private DriverService driverService;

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

        assertEquals(3L, driverRepository.count());
    }

    // Create reusable test driver
    private Driver createTestDriver() {

        Driver driver = new Driver();

        driver.setFirstName("Integration");
        driver.setLastName("Driver");
        driver.setPhoneNo("01199999991");
        driver.setEmail("integration.driver@example.com");
        driver.setAvailability("Online");
        driver.setLicenseNo("TESTLIC001");

        return driver;
    }

    // Execute SQL and clear cached entities
    private void flushAndClear() {

        driverRepository.flush();
        entityManager.clear();
    }

    // Test 1: Retrieve all drivers
    @Test
    void testGetAllDrivers() {

        assertEquals(3,
                driverService.getAllDrivers().size());
    }

    // Test 2: Retrieve an existing driver
    @Test
    void testGetExistingDriver() {

        Driver driver = driverService
                .getDriverById(1).orElseThrow();

        assertEquals("Mohamed", driver.getFirstName());
        assertEquals("Ibrahim", driver.getLastName());
        assertEquals("01111111111", driver.getPhoneNo());
        assertEquals("mohamed@gmail.com", driver.getEmail());
        assertEquals("Online", driver.getAvailability());
        assertEquals("LIC001", driver.getLicenseNo());
    }

    // Test 3: Retrieve a nonexistent driver
    @Test
    void testGetNonexistentDriver() {

        assertTrue(driverService
                .getDriverById(-1).isEmpty());
    }

    // Test 4: Create a valid driver
    @Test
    void testCreateDriver() {

        Driver saved = driverService
                .addDriver(createTestDriver());

        assertNotNull(saved.getDriverId());

        flushAndClear();

        Driver retrieved = driverRepository
                .findById(saved.getDriverId())
                .orElseThrow();

        assertEquals("Integration",
                retrieved.getFirstName());

        assertEquals("Driver",
                retrieved.getLastName());

        assertEquals("01199999991",
                retrieved.getPhoneNo());

        assertEquals("integration.driver@example.com",
                retrieved.getEmail());

        assertEquals("Online",
                retrieved.getAvailability());

        assertEquals("TESTLIC001",
                retrieved.getLicenseNo());

        assertEquals(4L, driverRepository.count());
    }

    // Test 5: Verify automatic ID generation
    @Test
    void testAutomaticIdGeneration() {

        Driver driver = createTestDriver();

        driver.setDriverId(-999);

        Driver saved = driverService.addDriver(driver);

        flushAndClear();

        assertNotNull(saved.getDriverId());
        assertNotEquals(-999, saved.getDriverId());
        assertTrue(saved.getDriverId() > 0);

        assertTrue(driverRepository
                .existsById(saved.getDriverId()));
    }

    // Test 6: Update an existing driver
    @Test
    void testUpdateDriver() {

        Driver saved = driverService
                .addDriver(createTestDriver());

        Integer id = saved.getDriverId();

        Driver updated = new Driver();

        updated.setFirstName("Updated");
        updated.setLastName("Driver");
        updated.setPhoneNo("01199999992");
        updated.setEmail("updated.driver@example.com");
        updated.setAvailability("Offline");
        updated.setLicenseNo("TESTLIC002");

        assertTrue(driverService
                .updateDriver(id, updated).isPresent());

        flushAndClear();

        Driver retrieved = driverRepository
                .findById(id).orElseThrow();

        assertEquals(id, retrieved.getDriverId());
        assertEquals("Updated", retrieved.getFirstName());
        assertEquals("Driver", retrieved.getLastName());
        assertEquals("01199999992", retrieved.getPhoneNo());

        assertEquals("updated.driver@example.com",
                retrieved.getEmail());

        assertEquals("Offline",
                retrieved.getAvailability());

        assertEquals("TESTLIC002",
                retrieved.getLicenseNo());

        assertEquals(4L, driverRepository.count());
    }

    // Test 7: Update a nonexistent driver
    @Test
    void testUpdateNonexistentDriver() {

        assertTrue(driverService
                .updateDriver(-1, createTestDriver())
                .isEmpty());

        assertEquals(3L, driverRepository.count());
    }

    // Test 8: Delete an existing driver
    @Test
    void testDeleteDriver() {

        Driver saved = driverService
                .addDriver(createTestDriver());

        Integer id = saved.getDriverId();

        flushAndClear();

        assertTrue(driverService.deleteDriver(id));

        flushAndClear();

        assertFalse(driverRepository.existsById(id));
        assertEquals(3L, driverRepository.count());
    }

    // Test 9: Delete a nonexistent driver
    @Test
    void testDeleteNonexistentDriver() {

        assertFalse(driverService.deleteDriver(-1));

        assertEquals(3L, driverRepository.count());
    }

    // Test 10: Verify driver count after insertion
    @Test
    void testCountDrivers() {

        assertEquals(3L, driverService.countDrivers());

        driverService.addDriver(createTestDriver());

        flushAndClear();

        assertEquals(4L, driverService.countDrivers());
    }

    // Test 11: Reject duplicate email
    @Test
    void testDuplicateEmailRejected() {

        Driver driver = createTestDriver();

        driver.setEmail("mohamed@gmail.com");

        assertThrows(DataIntegrityViolationException.class,
                () -> {
                    driverService.addDriver(driver);
                    driverRepository.flush();
                });
    }

    // Test 12: Reject duplicate phone number
    @Test
    void testDuplicatePhoneRejected() {

        Driver driver = createTestDriver();

        driver.setPhoneNo("01111111111");

        assertThrows(DataIntegrityViolationException.class,
                () -> {
                    driverService.addDriver(driver);
                    driverRepository.flush();
                });
    }

    // Test 13: Reject duplicate driving license
    @Test
    void testDuplicateLicenseRejected() {

        Driver driver = createTestDriver();

        driver.setLicenseNo("LIC001");

        assertThrows(DataIntegrityViolationException.class,
                () -> {
                    driverService.addDriver(driver);
                    driverRepository.flush();
                });
    }
}
