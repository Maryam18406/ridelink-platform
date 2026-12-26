package com.ridelink.integration;

import com.ridelink.repository.RiderRepository;
import com.ridelink.repository.DriverRepository;
import com.ridelink.repository.VehicleRepository;
import com.ridelink.repository.TripRepository;
import com.ridelink.repository.PaymentRepository;
import com.ridelink.repository.RatingRepository;

import com.ridelink.service.PaymentService;
import com.ridelink.service.RatingService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class DatabaseIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private RiderRepository riderRepository;

    @Autowired
    private DriverRepository driverRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private TripRepository tripRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private RatingRepository ratingRepository;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private RatingService ratingService;

    // Safety check before every test
    @BeforeEach
    void verifyTestDatabase() {

        String database = jdbcTemplate.queryForObject(
                "SELECT DATABASE()", String.class);

        assertEquals("ridelink_test", database,
                "Tests must use the isolated test database");
    }

    // Test 1: Verify database connectivity
    @Test
    void testDatabaseConnection() {

        Integer result = jdbcTemplate.queryForObject(
                "SELECT 1", Integer.class);

        assertEquals(1, result);
    }

    // Test 2: Verify correct database
    @Test
    void testCorrectDatabase() {

        String database = jdbcTemplate.queryForObject(
                "SELECT DATABASE()", String.class);

        assertEquals("ridelink_test", database);
    }

    // Test 3: Verify correct database account
    @Test
    void testCorrectDatabaseUser() {

        String user = jdbcTemplate.queryForObject(
                "SELECT CURRENT_USER()", String.class);

        assertEquals("ridelink_test_app@localhost", user);
    }

    // Test 4: Verify rider repository
    @Test
    void testRiderRepositoryCount() {

        assertEquals(3L, riderRepository.count());
    }

    // Test 5: Verify driver repository
    @Test
    void testDriverRepositoryCount() {

        assertEquals(3L, driverRepository.count());
    }

    // Test 6: Verify vehicle repository
    @Test
    void testVehicleRepositoryCount() {

        assertEquals(3L, vehicleRepository.count());
    }

    // Test 7: Verify trip repository
    @Test
    void testTripRepositoryCount() {

        assertEquals(5L, tripRepository.count());
    }

    // Test 8: Verify payment repository
    @Test
    void testPaymentRepositoryCount() {

        assertEquals(4L, paymentRepository.count());
    }

    // Test 9: Verify rating repository
    @Test
    void testRatingRepositoryCount() {

        assertEquals(4L, ratingRepository.count());
    }

    // Test 10: Verify actual paid revenue
    @Test
    void testTotalRevenueFromDatabase() {

        BigDecimal revenue =
                paymentService.getTotalRevenue();

        assertEquals(0,
                new BigDecimal("540.00")
                        .compareTo(revenue));
    }

    // Test 11: Verify actual average rating
    @Test
    void testAverageRatingFromDatabase() {

        double average =
                ratingService.getAverageRating();

        assertEquals(4.5, average, 0.0001);
    }
}
