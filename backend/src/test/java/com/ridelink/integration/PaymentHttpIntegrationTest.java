package com.ridelink.integration;

import com.ridelink.repository.PaymentRepository;
import com.ridelink.repository.TripRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PaymentHttpIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private TripRepository tripRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    private static final String BASE_URL = "/api/payments";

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
    }

    private String validPaymentJson() {

        return """
                {
                    "trip": {"tripId": 4},
                    "amount": 120.00,
                    "method": "Cash",
                    "paymentDate": "2026-12-26T10:30:00",
                    "paymentStatus": "Paid"
                }
                """;
    }

    private void flushAndClear() {

        paymentRepository.flush();
        entityManager.clear();
    }

    private Integer createTemporaryPayment() throws Exception {

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPaymentJson()))
                .andExpect(status().isCreated());

        flushAndClear();

        return paymentRepository.findAll()
                .stream()
                .filter(payment ->
                        payment.getTrip().getTripId().equals(4))
                .findFirst()
                .orElseThrow()
                .getPaymentId();
    }

    private void expectInvalidField(
            String json, String field) throws Exception {

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors." + field).exists());

        assertEquals(4L, paymentRepository.count());
    }

    private void expectRevenue(String expected) throws Exception {

        String response = mockMvc.perform(
                        get(BASE_URL + "/revenue"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertEquals(0, new BigDecimal(expected)
                .compareTo(new BigDecimal(response)));
    }

    // Test 1: Retrieve all payments
    @Test
    void testGetAllPayments() throws Exception {

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(4));
    }

    // Test 2: Retrieve existing payment
    @Test
    void testGetExistingPayment() throws Exception {

        mockMvc.perform(get(BASE_URL + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentId").value(1))
                .andExpect(jsonPath("$.trip.tripId").value(1))
                .andExpect(jsonPath("$.amount").value(150.0))
                .andExpect(jsonPath("$.method").value("Cash"))
                .andExpect(jsonPath("$.paymentStatus").value("Paid"));
    }

    // Test 3: Retrieve nonexistent payment
    @Test
    void testGetNonexistentPayment() throws Exception {

        mockMvc.perform(get(BASE_URL + "/-1"))
                .andExpect(status().isNotFound());
    }

    // Test 4: Retrieve payment count
    @Test
    void testGetPaymentCount() throws Exception {

        mockMvc.perform(get(BASE_URL + "/count"))
                .andExpect(status().isOk())
                .andExpect(content().string("4"));
    }

    // Test 5: Create valid payment
    @Test
    void testCreatePayment() throws Exception {

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPaymentJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.paymentId").isNumber())
                .andExpect(jsonPath("$.trip.tripId").value(4))
                .andExpect(jsonPath("$.amount").value(120.0))
                .andExpect(jsonPath("$.method").value("Cash"))
                .andExpect(jsonPath("$.paymentStatus").value("Paid"));

        flushAndClear();

        assertEquals(5L, paymentRepository.count());

        var payment = paymentRepository.findAll()
                .stream()
                .filter(p -> p.getTrip().getTripId().equals(4))
                .findFirst().orElseThrow();

        assertEquals(0, new BigDecimal("120.00")
                .compareTo(payment.getAmount()));

        assertEquals("Cash", payment.getMethod());
        assertEquals("Paid", payment.getPaymentStatus());
    }

    // Test 6: Retrieve newly created payment
    @Test
    void testRetrieveCreatedPayment() throws Exception {

        Integer id = createTemporaryPayment();

        mockMvc.perform(get(BASE_URL + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentId").value(id))
                .andExpect(jsonPath("$.trip.tripId").value(4))
                .andExpect(jsonPath("$.amount").value(120.0));
    }

    // Test 7: Update payment details
    @Test
    void testUpdatePayment() throws Exception {

        Integer id = createTemporaryPayment();

        String json = validPaymentJson()
                .replace("120.00", "130.00")
                .replace("\"Cash\"", "\"Card\"")
                .replace("\"Paid\"", "\"Pending\"")
                .replace("10:30:00", "12:30:00");

        mockMvc.perform(put(BASE_URL + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentId").value(id))
                .andExpect(jsonPath("$.amount").value(130.0))
                .andExpect(jsonPath("$.method").value("Card"))
                .andExpect(jsonPath("$.paymentStatus").value("Pending"));

        flushAndClear();

        var payment = paymentRepository.findById(id).orElseThrow();

        assertEquals(0, new BigDecimal("130.00")
                .compareTo(payment.getAmount()));

        assertEquals("Card", payment.getMethod());
        assertEquals("Pending", payment.getPaymentStatus());

        assertEquals(LocalDateTime.of(2026, 12, 26, 12, 30),
                payment.getPaymentDate());

        assertEquals(4, payment.getTrip().getTripId());
    }

    // Test 8: Update nonexistent payment
    @Test
    void testUpdateNonexistentPayment() throws Exception {

        mockMvc.perform(put(BASE_URL + "/-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPaymentJson()))
                .andExpect(status().isNotFound());

        assertEquals(4L, paymentRepository.count());
    }

    // Test 9: Delete payment and preserve related trip
    @Test
    void testDeletePayment() throws Exception {

        Integer id = createTemporaryPayment();

        mockMvc.perform(delete(BASE_URL + "/" + id))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        flushAndClear();

        assertFalse(paymentRepository.existsById(id));
        assertTrue(tripRepository.existsById(4));
        assertEquals(4L, paymentRepository.count());
        assertEquals(5L, tripRepository.count());

        mockMvc.perform(get(BASE_URL + "/" + id))
                .andExpect(status().isNotFound());
    }

    // Test 10: Delete nonexistent payment
    @Test
    void testDeleteNonexistentPayment() throws Exception {

        mockMvc.perform(delete(BASE_URL + "/-1"))
                .andExpect(status().isNotFound());
    }

    // Test 11: Count after creation
    @Test
    void testCountAfterCreation() throws Exception {

        createTemporaryPayment();

        mockMvc.perform(get(BASE_URL + "/count"))
                .andExpect(status().isOk())
                .andExpect(content().string("5"));
    }

    // Test 12: Count after deletion
    @Test
    void testCountAfterDeletion() throws Exception {

        Integer id = createTemporaryPayment();

        mockMvc.perform(delete(BASE_URL + "/" + id))
                .andExpect(status().isNoContent());

        flushAndClear();

        mockMvc.perform(get(BASE_URL + "/count"))
                .andExpect(status().isOk())
                .andExpect(content().string("4"));
    }

    // Test 13: Reject missing trip
    @Test
    void testMissingTripRejected() throws Exception {

        expectInvalidField(validPaymentJson()
                .replace("{\"tripId\": 4}", "null"), "trip");
    }

    // Test 14: Reject missing trip ID
    @Test
    void testMissingTripIdRejected() throws Exception {

        String json = validPaymentJson()
                .replace("{\"tripId\": 4}", "{}");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        assertEquals(4L, paymentRepository.count());
    }

    // Test 15: Reject nonexistent trip
    @Test
    void testNonexistentTripRejected() throws Exception {

        String json = validPaymentJson()
                .replace("\"tripId\": 4", "\"tripId\": -1");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Trip not found"));

        assertEquals(4L, paymentRepository.count());
    }

    // Test 16: Reject negative payment amount
    @Test
    void testNegativeAmountRejected() throws Exception {

        expectInvalidField(validPaymentJson()
                .replace("120.00", "-50.00"), "amount");
    }

    // Test 17: Reject missing payment amount
    @Test
    void testMissingAmountRejected() throws Exception {

        expectInvalidField(validPaymentJson()
                .replace("120.00", "null"), "amount");
    }

    // Test 18: Accept zero payment amount
    @Test
    void testZeroAmountAccepted() throws Exception {

        String json = validPaymentJson()
                .replace("120.00", "0.00");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount").value(0.0));

        flushAndClear();

        assertEquals(5L, paymentRepository.count());

        expectRevenue("540.00");
    }

    // Test 19: Reject empty payment method
    @Test
    void testEmptyMethodRejected() throws Exception {

        expectInvalidField(validPaymentJson()
                .replace("\"Cash\"", "\"\""), "method");
    }

    // Test 20: Reject empty payment status
    @Test
    void testEmptyStatusRejected() throws Exception {

        expectInvalidField(validPaymentJson()
                .replace("\"Paid\"", "\"\""), "paymentStatus");
    }

    // Test 21: Reject duplicate payment for the same trip
    @Test
    void testDuplicateTripPaymentRejected() throws Exception {

        String json = validPaymentJson()
                .replace("\"tripId\": 4", "\"tripId\": 1");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(
                        "A record with these unique details already exists"))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    // Test 22: Reject malformed JSON
    @Test
    void testMalformedJsonRejected() throws Exception {

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Invalid JSON format or field value"))
                .andExpect(jsonPath("$.trace").doesNotExist());

        assertEquals(4L, paymentRepository.count());
    }

    // Test 23: Reject invalid update and preserve original amount
    @Test
    void testInvalidUpdateRejected() throws Exception {

        Integer id = createTemporaryPayment();

        String json = validPaymentJson()
                .replace("120.00", "-50.00");

        mockMvc.perform(put(BASE_URL + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount").exists());

        flushAndClear();

        assertEquals(0, new BigDecimal("120.00")
                .compareTo(paymentRepository.findById(id)
                        .orElseThrow().getAmount()));

        assertEquals(5L, paymentRepository.count());
    }

    // Test 24: Verify baseline revenue
    @Test
    void testBaselineRevenue() throws Exception {

        expectRevenue("540.00");
    }

    // Test 25: Paid payment increases revenue
    @Test
    void testPaidPaymentIncreasesRevenue() throws Exception {

        createTemporaryPayment();

        expectRevenue("660.00");
    }

    // Test 26: Pending payment excluded from revenue
    @Test
    void testPendingPaymentExcludedFromRevenue() throws Exception {

        String json = validPaymentJson()
                .replace("\"Paid\"", "\"Pending\"");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated());

        flushAndClear();

        assertEquals(5L, paymentRepository.count());

        expectRevenue("540.00");
    }

    // Test 27: Failed payment excluded from revenue
    @Test
    void testFailedPaymentExcludedFromRevenue() throws Exception {

        String json = validPaymentJson()
                .replace("\"Paid\"", "\"Failed\"");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated());

        flushAndClear();

        assertEquals(5L, paymentRepository.count());

        expectRevenue("540.00");
    }

    // Test 28: Pending-to-Paid status change increases revenue
    @Test
    void testStatusChangeIncreasesRevenue() throws Exception {

        Integer id = createTemporaryPayment();

        String pendingJson = validPaymentJson()
                .replace("\"Paid\"", "\"Pending\"");

        mockMvc.perform(put(BASE_URL + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pendingJson))
                .andExpect(status().isOk());

        flushAndClear();

        expectRevenue("540.00");

        mockMvc.perform(put(BASE_URL + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPaymentJson()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentStatus").value("Paid"));

        flushAndClear();

        expectRevenue("660.00");
    }

    // Test 29: Deleting paid payment restores baseline revenue
    @Test
    void testDeletePaymentRestoresRevenue() throws Exception {

        Integer id = createTemporaryPayment();

        expectRevenue("660.00");

        mockMvc.perform(delete(BASE_URL + "/" + id))
                .andExpect(status().isNoContent());

        flushAndClear();

        expectRevenue("540.00");
    }

    // Test 30: Revenue calculation is case-insensitive
    @Test
    void testCaseInsensitivePaidRevenue() throws Exception {

        String json = validPaymentJson()
                .replace("\"Paid\"", "\"paid\"");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated());

        flushAndClear();

        expectRevenue("660.00");
    }
}
