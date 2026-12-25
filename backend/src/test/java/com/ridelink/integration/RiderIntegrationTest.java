package com.ridelink.integration;

import com.ridelink.entity.Rider;
import com.ridelink.repository.RiderRepository;
import com.ridelink.service.RiderService;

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
class RiderIntegrationTest {

    @Autowired
    private RiderService riderService;

    @Autowired
    private RiderRepository riderRepository;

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

        assertEquals(3L, riderRepository.count());
    }

    // Create reusable valid test data
    private Rider createTestRider() {

        Rider rider = new Rider();

        rider.setFirstName("Integration");
        rider.setLastName("Tester");
        rider.setPhoneNo("01099999991");
        rider.setEmail("integration.rider@example.com");

        return rider;
    }

    // Force changes to reach the database
    // and clear cached entities
    private void flushAndClear() {

        riderRepository.flush();
        entityManager.clear();
    }

    // Test 1: Retrieve all riders
    @Test
    void testGetAllRiders() {

        assertEquals(3,
                riderService.getAllRiders().size());
    }

    // Test 2: Retrieve an existing rider
    @Test
    void testGetExistingRider() {

        Rider rider = riderService
                .getRiderById(1).orElseThrow();

        assertEquals("Ahmed", rider.getFirstName());
        assertEquals("Hassan", rider.getLastName());
        assertEquals("ahmed@gmail.com", rider.getEmail());
    }

    // Test 3: Retrieve a nonexistent rider
    @Test
    void testGetNonexistentRider() {

        assertTrue(riderService
                .getRiderById(-1).isEmpty());
    }

    // Test 4: Insert a valid rider
    @Test
    void testCreateRider() {

        Rider saved = riderService
                .addRider(createTestRider());

        assertNotNull(saved.getRiderId());

        flushAndClear();

        Rider retrieved = riderRepository
                .findById(saved.getRiderId())
                .orElseThrow();

        assertEquals("Integration",
                retrieved.getFirstName());

        assertEquals("Tester",
                retrieved.getLastName());

        assertEquals("01099999991",
                retrieved.getPhoneNo());

        assertEquals("integration.rider@example.com",
                retrieved.getEmail());

        assertEquals(4L, riderRepository.count());
    }

    // Test 5: Verify automatic ID generation
    @Test
    void testAutomaticIdGeneration() {

        Rider rider = createTestRider();

        rider.setRiderId(-999);

        Rider saved = riderService.addRider(rider);

        flushAndClear();

        assertNotNull(saved.getRiderId());
        assertNotEquals(-999, saved.getRiderId());
        assertTrue(saved.getRiderId() > 0);

        assertTrue(riderRepository
                .existsById(saved.getRiderId()));
    }

    // Test 6: Update an existing rider
    @Test
    void testUpdateRider() {

        Rider saved = riderService
                .addRider(createTestRider());

        Integer id = saved.getRiderId();

        Rider updated = new Rider();

        updated.setFirstName("Updated");
        updated.setLastName("Integration");
        updated.setPhoneNo("01099999992");
        updated.setEmail("updated.rider@example.com");

        assertTrue(riderService
                .updateRider(id, updated).isPresent());

        flushAndClear();

        Rider retrieved = riderRepository
                .findById(id).orElseThrow();

        assertEquals(id, retrieved.getRiderId());
        assertEquals("Updated", retrieved.getFirstName());
        assertEquals("Integration", retrieved.getLastName());
        assertEquals("01099999992", retrieved.getPhoneNo());

        assertEquals("updated.rider@example.com",
                retrieved.getEmail());

        assertEquals(4L, riderRepository.count());
    }

    // Test 7: Update a nonexistent rider
    @Test
    void testUpdateNonexistentRider() {

        assertTrue(riderService
                .updateRider(-1, createTestRider())
                .isEmpty());

        assertEquals(3L, riderRepository.count());
    }

    // Test 8: Delete an existing rider
    @Test
    void testDeleteRider() {

        Rider saved = riderService
                .addRider(createTestRider());

        Integer id = saved.getRiderId();

        flushAndClear();

        assertTrue(riderService.deleteRider(id));

        flushAndClear();

        assertFalse(riderRepository.existsById(id));
        assertEquals(3L, riderRepository.count());
    }

    // Test 9: Delete a nonexistent rider
    @Test
    void testDeleteNonexistentRider() {

        assertFalse(riderService.deleteRider(-1));

        assertEquals(3L, riderRepository.count());
    }

    // Test 10: Verify rider count after insertion
    @Test
    void testCountRiders() {

        assertEquals(3L, riderService.countRiders());

        riderService.addRider(createTestRider());

        flushAndClear();

        assertEquals(4L, riderService.countRiders());
    }

    // Test 11: Reject duplicate email
    @Test
    void testDuplicateEmailRejected() {

        Rider rider = createTestRider();

        rider.setEmail("ahmed@gmail.com");

        assertThrows(DataIntegrityViolationException.class,
                () -> {
                    riderService.addRider(rider);
                    riderRepository.flush();
                });
    }

    // Test 12: Reject duplicate phone number
    @Test
    void testDuplicatePhoneRejected() {

        Rider rider = createTestRider();

        rider.setPhoneNo("01011111111");

        assertThrows(DataIntegrityViolationException.class,
                () -> {
                    riderService.addRider(rider);
                    riderRepository.flush();
                });
    }
}
