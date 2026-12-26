package com.ridelink.integration;

import com.ridelink.entity.Payment;
import com.ridelink.entity.Trip;

import com.ridelink.repository.PaymentRepository;
import com.ridelink.repository.TripRepository;

import com.ridelink.service.PaymentService;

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
class PaymentIntegrationTest {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private TripRepository tripRepository;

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

        assertEquals(4L, paymentRepository.count());
        assertEquals(5L, tripRepository.count());

        assertAmount("540.00",
                paymentService.getTotalRevenue());
    }

    // Compare monetary values
    private void assertAmount(
            String expected, BigDecimal actual) {

        assertEquals(0,
                new BigDecimal(expected).compareTo(actual));
    }

    // Create reusable test payment
    private Payment createTestPayment() {

        Payment payment = new Payment();

        payment.setTrip(tripRepository
                .findById(4).orElseThrow());

        payment.setAmount(new BigDecimal("120.00"));
        payment.setMethod("Cash");

        payment.setPaymentDate(
                LocalDateTime.of(2026, 12, 26, 10, 30));

        payment.setPaymentStatus("Paid");

        return payment;
    }

    // Execute SQL and clear cached entities
    private void flushAndClear() {

        paymentRepository.flush();
        entityManager.clear();
    }

    // Retrieve payment from the database
    private Payment reloadPayment(Integer id) {

        flushAndClear();

        return paymentRepository
                .findById(id).orElseThrow();
    }

    // Test 1: Retrieve all payments
    @Test
    void testGetAllPayments() {

        assertEquals(4,
                paymentService.getAllPayments().size());
    }

    // Test 2: Retrieve an existing payment
    @Test
    void testGetExistingPayment() {

        Payment payment = paymentService
                .getPaymentById(1).orElseThrow();

        assertAmount("150.00", payment.getAmount());

        assertEquals("Cash", payment.getMethod());
        assertEquals("Paid", payment.getPaymentStatus());
        assertEquals(1, payment.getTrip().getTripId());

        assertEquals(
                LocalDateTime.of(2026, 12, 20, 10, 30),
                payment.getPaymentDate());
    }

    // Test 3: Retrieve a nonexistent payment
    @Test
    void testGetNonexistentPayment() {

        assertTrue(paymentService
                .getPaymentById(-1).isEmpty());
    }

    // Test 4: Create a valid payment
    @Test
    void testCreatePayment() {

        Payment saved = paymentService
                .addPayment(createTestPayment());

        assertNotNull(saved.getPaymentId());

        Payment retrieved =
                reloadPayment(saved.getPaymentId());

        assertAmount("120.00", retrieved.getAmount());

        assertEquals("Cash", retrieved.getMethod());
        assertEquals("Paid", retrieved.getPaymentStatus());
        assertEquals(4, retrieved.getTrip().getTripId());

        assertEquals(
                LocalDateTime.of(2026, 12, 26, 10, 30),
                retrieved.getPaymentDate());

        assertEquals(5L, paymentRepository.count());
    }

    // Test 5: Automatic ID generation
    @Test
    void testAutomaticIdGeneration() {

        Payment payment = createTestPayment();

        payment.setPaymentId(-999);

        Payment saved =
                paymentService.addPayment(payment);

        flushAndClear();

        assertNotNull(saved.getPaymentId());
        assertNotEquals(-999, saved.getPaymentId());
        assertTrue(saved.getPaymentId() > 0);

        assertTrue(paymentRepository
                .existsById(saved.getPaymentId()));
    }

    // Test 6: Update an existing payment
    @Test
    void testUpdatePayment() {

        Payment saved = paymentService
                .addPayment(createTestPayment());

        Integer id = saved.getPaymentId();

        Payment updated = createTestPayment();

        updated.setAmount(new BigDecimal("130.00"));
        updated.setMethod("Card");

        updated.setPaymentDate(
                LocalDateTime.of(2026, 12, 26, 12, 30));

        updated.setPaymentStatus("Pending");

        assertTrue(paymentService
                .updatePayment(id, updated).isPresent());

        Payment retrieved = reloadPayment(id);

        assertEquals(id, retrieved.getPaymentId());
        assertAmount("130.00", retrieved.getAmount());

        assertEquals("Card", retrieved.getMethod());
        assertEquals("Pending", retrieved.getPaymentStatus());
        assertEquals(4, retrieved.getTrip().getTripId());

        assertEquals(
                LocalDateTime.of(2026, 12, 26, 12, 30),
                retrieved.getPaymentDate());

        assertEquals(5L, paymentRepository.count());
    }

    // Test 7: Update a nonexistent payment
    @Test
    void testUpdateNonexistentPayment() {

        assertTrue(paymentService
                .updatePayment(-1, createTestPayment())
                .isEmpty());

        assertEquals(4L, paymentRepository.count());
    }

    // Test 8: Delete an existing payment
    @Test
    void testDeletePayment() {

        Payment saved = paymentService
                .addPayment(createTestPayment());

        Integer id = saved.getPaymentId();

        flushAndClear();

        assertTrue(paymentService.deletePayment(id));

        flushAndClear();

        assertFalse(paymentRepository.existsById(id));
        assertEquals(4L, paymentRepository.count());

        // Deleting a payment must preserve its trip
        assertTrue(tripRepository.existsById(4));
        assertEquals(5L, tripRepository.count());
    }

    // Test 9: Delete a nonexistent payment
    @Test
    void testDeleteNonexistentPayment() {

        assertFalse(paymentService.deletePayment(-1));

        assertEquals(4L, paymentRepository.count());
    }

    // Test 10: Verify payment count
    @Test
    void testCountPayments() {

        assertEquals(4L, paymentService.countPayments());

        paymentService.addPayment(createTestPayment());

        flushAndClear();

        assertEquals(5L, paymentService.countPayments());
    }

    // Test 11: Accept zero payment amount
    @Test
    void testZeroAmountAccepted() {

        Payment payment = createTestPayment();

        payment.setAmount(BigDecimal.ZERO);

        Payment saved = paymentService.addPayment(payment);

        Payment retrieved =
                reloadPayment(saved.getPaymentId());

        assertAmount("0.00", retrieved.getAmount());

        assertEquals(5L, paymentRepository.count());
    }

    // Test 12: Reject negative amount
    @Test
    void testNegativeAmountRejected() {

        Payment payment = createTestPayment();

        payment.setAmount(new BigDecimal("-50.00"));

        IllegalArgumentException exception =
                assertThrows(IllegalArgumentException.class,
                        () -> paymentService.addPayment(payment));

        assertEquals("Payment amount must be non-negative",
                exception.getMessage());

        assertEquals(4L, paymentRepository.count());
    }

    // Test 13: Reject null amount
    @Test
    void testNullAmountRejected() {

        Payment payment = createTestPayment();

        payment.setAmount(null);

        IllegalArgumentException exception =
                assertThrows(IllegalArgumentException.class,
                        () -> paymentService.addPayment(payment));

        assertEquals("Payment amount must be non-negative",
                exception.getMessage());

        assertEquals(4L, paymentRepository.count());
    }

    // Test 14: Reject missing trip
    @Test
    void testMissingTripRejected() {

        Payment payment = createTestPayment();

        payment.setTrip(null);

        IllegalArgumentException exception =
                assertThrows(IllegalArgumentException.class,
                        () -> paymentService.addPayment(payment));

        assertEquals("Trip ID is required",
                exception.getMessage());

        assertEquals(4L, paymentRepository.count());
    }

    // Test 15: Reject missing trip ID
    @Test
    void testMissingTripIdRejected() {

        Payment payment = createTestPayment();

        payment.setTrip(new Trip());

        IllegalArgumentException exception =
                assertThrows(IllegalArgumentException.class,
                        () -> paymentService.addPayment(payment));

        assertEquals("Trip ID is required",
                exception.getMessage());

        assertEquals(4L, paymentRepository.count());
    }

    // Test 16: Reject nonexistent trip
    @Test
    void testNonexistentTripRejected() {

        Payment payment = createTestPayment();

        Trip trip = new Trip();

        trip.setTripId(-1);
        payment.setTrip(trip);

        IllegalArgumentException exception =
                assertThrows(IllegalArgumentException.class,
                        () -> paymentService.addPayment(payment));

        assertEquals("Trip not found",
                exception.getMessage());

        assertEquals(4L, paymentRepository.count());
    }

    // Test 17: Reject duplicate payment for a trip
    @Test
    void testDuplicateTripPaymentRejected() {

        Payment payment = createTestPayment();

        payment.setTrip(tripRepository
                .findById(1).orElseThrow());

        assertThrows(DataIntegrityViolationException.class,
                () -> {
                    paymentService.addPayment(payment);
                    paymentRepository.flush();
                });
    }

    // Test 18: Verify actual MySQL foreign key
    @Test
    void testInvalidForeignKeyRejected() {

        assertFalse(tripRepository.existsById(-1));

        DataIntegrityViolationException exception =
                assertThrows(DataIntegrityViolationException.class,
                        () -> jdbcTemplate.update(
                                "INSERT INTO payment " +
                                "(TripID, Amount, Method, " +
                                "PaymentDate, PaymentStatus) " +
                                "VALUES (?, ?, ?, ?, ?)",
                                -1,
                                new BigDecimal("120.00"),
                                "Cash",
                                java.sql.Timestamp.valueOf(
                                    "2026-12-26 10:30:00"),
                                "Paid"));

        assertInstanceOf(java.sql.SQLException.class,
                exception.getMostSpecificCause());

        java.sql.SQLException sqlException =
                (java.sql.SQLException)
                        exception.getMostSpecificCause();

        assertEquals(1452, sqlException.getErrorCode());
    }

    // Test 19: Verify database CHECK constraint
    @Test
    void testDatabaseNegativeAmountRejected() {

        org.springframework.jdbc.UncategorizedSQLException exception =
                assertThrows(org.springframework.jdbc.UncategorizedSQLException.class,
                        () -> jdbcTemplate.update(
                                "INSERT INTO payment " +
                                "(TripID, Amount, Method, " +
                                "PaymentDate, PaymentStatus) " +
                                "VALUES (?, ?, ?, ?, ?)",
                                4,
                                new BigDecimal("-50.00"),
                                "Cash",
                                java.sql.Timestamp.valueOf(
                                    "2026-12-26 10:30:00"),
                                "Paid"));

        assertInstanceOf(java.sql.SQLException.class,
                exception.getMostSpecificCause());

        java.sql.SQLException sqlException =
                (java.sql.SQLException)
                        exception.getMostSpecificCause();

        // MySQL CHECK constraint violation
        assertEquals(3819, sqlException.getErrorCode());
    }

    // Test 20: Verify baseline revenue
    @Test
    void testBaselineRevenue() {

        assertAmount("540.00",
                paymentService.getTotalRevenue());
    }

    // Test 21: Revenue increases after paid payment
    @Test
    void testRevenueAfterPaidPayment() {

        paymentService.addPayment(createTestPayment());

        flushAndClear();

        assertAmount("660.00",
                paymentService.getTotalRevenue());
    }

    // Test 22: Pending payment excluded from revenue
    @Test
    void testPendingPaymentExcluded() {

        Payment payment = createTestPayment();

        payment.setPaymentStatus("Pending");

        paymentService.addPayment(payment);

        flushAndClear();

        assertEquals(5L, paymentRepository.count());

        assertAmount("540.00",
                paymentService.getTotalRevenue());
    }

    // Test 23: Failed payment excluded from revenue
    @Test
    void testFailedPaymentExcluded() {

        Payment payment = createTestPayment();

        payment.setPaymentStatus("Failed");

        paymentService.addPayment(payment);

        flushAndClear();

        assertEquals(5L, paymentRepository.count());

        assertAmount("540.00",
                paymentService.getTotalRevenue());
    }

    // Test 24: Revenue changes after status update
    @Test
    void testRevenueAfterStatusUpdate() {

        Payment payment = createTestPayment();

        payment.setPaymentStatus("Pending");

        Payment saved = paymentService.addPayment(payment);

        flushAndClear();

        assertAmount("540.00",
                paymentService.getTotalRevenue());

        Payment updated = createTestPayment();

        updated.setPaymentStatus("Paid");

        assertTrue(paymentService
                .updatePayment(saved.getPaymentId(), updated)
                .isPresent());

        flushAndClear();

        assertAmount("660.00",
                paymentService.getTotalRevenue());
    }

    // Test 25: Revenue decreases after deletion
    @Test
    void testRevenueAfterDeletion() {

        Payment saved = paymentService
                .addPayment(createTestPayment());

        flushAndClear();

        assertAmount("660.00",
                paymentService.getTotalRevenue());

        assertTrue(paymentService
                .deletePayment(saved.getPaymentId()));

        flushAndClear();

        assertAmount("540.00",
                paymentService.getTotalRevenue());

        assertEquals(4L, paymentRepository.count());
    }
}
