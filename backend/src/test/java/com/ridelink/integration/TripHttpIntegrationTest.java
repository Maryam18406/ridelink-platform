package com.ridelink.integration;

import com.ridelink.repository.TripRepository;
import com.ridelink.repository.RiderRepository;
import com.ridelink.repository.DriverRepository;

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
class TripHttpIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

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

    private static final String BASE_URL = "/api/trips";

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

    private String validTripJson() {

        return """
                {
                    "rider": {"riderId": 1},
                    "driver": {"driverId": 1},
                    "pickupLocation": "HTTP Test Pickup",
                    "destination": "HTTP Test Destination",
                    "tripDate": "2026-12-26T10:00:00",
                    "tripType": "Ride",
                    "fare": 125.00,
                    "tripStatus": "Pending"
                }
                """;
    }

    private void flushAndClear() {

        tripRepository.flush();
        entityManager.clear();
    }

    private Integer createTemporaryTrip() throws Exception {

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validTripJson()))
                .andExpect(status().isCreated());

        flushAndClear();

        return tripRepository.findAll()
                .stream()
                .filter(trip -> "HTTP Test Pickup"
                        .equals(trip.getPickupLocation()))
                .findFirst()
                .orElseThrow()
                .getTripId();
    }

    private void expectInvalidField(
            String json, String field) throws Exception {

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors." + field).exists());

        assertEquals(5L, tripRepository.count());
    }

    // Test 1: Retrieve all trips
    @Test
    void testGetAllTrips() throws Exception {

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(5));
    }

    // Test 2: Retrieve existing trip
    @Test
    void testGetExistingTrip() throws Exception {

        mockMvc.perform(get(BASE_URL + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tripId").value(1))
                .andExpect(jsonPath("$.rider.riderId").value(1))
                .andExpect(jsonPath("$.driver.driverId").value(1))
                .andExpect(jsonPath("$.pickupLocation").value("Giza"))
                .andExpect(jsonPath("$.destination").value("Cairo"))
                .andExpect(jsonPath("$.tripType").value("Ride"))
                .andExpect(jsonPath("$.fare").value(150.0))
                .andExpect(jsonPath("$.tripStatus").value("Completed"));
    }

    // Test 3: Retrieve nonexistent trip
    @Test
    void testGetNonexistentTrip() throws Exception {

        mockMvc.perform(get(BASE_URL + "/-1"))
                .andExpect(status().isNotFound());
    }

    // Test 4: Retrieve trip count
    @Test
    void testGetTripCount() throws Exception {

        mockMvc.perform(get(BASE_URL + "/count"))
                .andExpect(status().isOk())
                .andExpect(content().string("5"));
    }

    // Test 5: Create valid trip
    @Test
    void testCreateTrip() throws Exception {

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validTripJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tripId").isNumber())
                .andExpect(jsonPath("$.rider.riderId").value(1))
                .andExpect(jsonPath("$.driver.driverId").value(1))
                .andExpect(jsonPath("$.pickupLocation")
                        .value("HTTP Test Pickup"))
                .andExpect(jsonPath("$.destination")
                        .value("HTTP Test Destination"))
                .andExpect(jsonPath("$.tripType").value("Ride"))
                .andExpect(jsonPath("$.fare").value(125.0))
                .andExpect(jsonPath("$.tripStatus").value("Pending"));

        flushAndClear();

        assertEquals(6L, tripRepository.count());
    }

    // Test 6: Retrieve newly created trip
    @Test
    void testRetrieveCreatedTrip() throws Exception {

        Integer id = createTemporaryTrip();

        mockMvc.perform(get(BASE_URL + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tripId").value(id))
                .andExpect(jsonPath("$.pickupLocation")
                        .value("HTTP Test Pickup"));
    }

    // Test 7: Create trip without assigned driver
    @Test
    void testCreateTripWithoutDriver() throws Exception {

        String json = validTripJson()
                .replace("{\"driverId\": 1}", "null");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.driver").doesNotExist());

        flushAndClear();

        var trip = tripRepository.findAll()
                .stream()
                .filter(t -> "HTTP Test Pickup"
                        .equals(t.getPickupLocation()))
                .findFirst().orElseThrow();

        assertNull(trip.getDriver());
    }

    // Test 8: Default trip date
    @Test
    void testDefaultTripDate() throws Exception {

        LocalDateTime before = LocalDateTime.now().minusSeconds(1);

        String json = validTripJson()
                .replace("\"2026-12-26T10:00:00\"", "null");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tripDate").exists());

        flushAndClear();

        var trip = tripRepository.findAll()
                .stream()
                .filter(t -> "HTTP Test Pickup"
                        .equals(t.getPickupLocation()))
                .findFirst().orElseThrow();

        assertFalse(trip.getTripDate().isBefore(before));

        assertFalse(trip.getTripDate().isAfter(
                LocalDateTime.now().plusSeconds(1)));
    }

    // Test 9: Default trip status
    @Test
    void testDefaultTripStatus() throws Exception {

        String json = validTripJson()
                .replace("\"Pending\"", "null");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tripStatus").value("Pending"));

        flushAndClear();

        var trip = tripRepository.findAll()
                .stream()
                .filter(t -> "HTTP Test Pickup"
                        .equals(t.getPickupLocation()))
                .findFirst().orElseThrow();

        assertEquals("Pending", trip.getTripStatus());
    }

    // Test 10: Update trip details
    @Test
    void testUpdateTrip() throws Exception {

        Integer id = createTemporaryTrip();

        String json = validTripJson()
                .replace("HTTP Test Pickup", "Updated Pickup")
                .replace("HTTP Test Destination", "Updated Destination")
                .replace("\"Ride\"", "\"Delivery\"")
                .replace("125.00", "175.00")
                .replace("\"Pending\"", "\"Completed\"")
                .replace("10:00:00", "12:00:00");

        mockMvc.perform(put(BASE_URL + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tripId").value(id))
                .andExpect(jsonPath("$.pickupLocation")
                        .value("Updated Pickup"))
                .andExpect(jsonPath("$.destination")
                        .value("Updated Destination"))
                .andExpect(jsonPath("$.tripType").value("Delivery"))
                .andExpect(jsonPath("$.fare").value(175.0))
                .andExpect(jsonPath("$.tripStatus").value("Completed"));

        flushAndClear();

        var trip = tripRepository.findById(id).orElseThrow();

        assertEquals("Updated Pickup", trip.getPickupLocation());
        assertEquals("Updated Destination", trip.getDestination());
        assertEquals("Delivery", trip.getTripType());
        assertEquals("Completed", trip.getTripStatus());

        assertEquals(0, new BigDecimal("175.00")
                .compareTo(trip.getFare()));

        assertEquals(LocalDateTime.of(2026, 12, 26, 12, 0),
                trip.getTripDate());
    }

    // Test 11: Change assigned rider
    @Test
    void testChangeRider() throws Exception {

        Integer id = createTemporaryTrip();

        String json = validTripJson()
                .replace("\"riderId\": 1", "\"riderId\": 2");

        mockMvc.perform(put(BASE_URL + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rider.riderId").value(2));

        flushAndClear();

        assertEquals(2, tripRepository.findById(id)
                .orElseThrow().getRider().getRiderId());
    }

    // Test 12: Change assigned driver
    @Test
    void testChangeDriver() throws Exception {

        Integer id = createTemporaryTrip();

        String json = validTripJson()
                .replace("\"driverId\": 1", "\"driverId\": 2");

        mockMvc.perform(put(BASE_URL + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.driver.driverId").value(2));

        flushAndClear();

        assertEquals(2, tripRepository.findById(id)
                .orElseThrow().getDriver().getDriverId());
    }

    // Test 13: Remove driver assignment
    @Test
    void testRemoveDriver() throws Exception {

        Integer id = createTemporaryTrip();

        String json = validTripJson()
                .replace("{\"driverId\": 1}", "null");

        mockMvc.perform(put(BASE_URL + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.driver").doesNotExist());

        flushAndClear();

        assertNull(tripRepository.findById(id)
                .orElseThrow().getDriver());
    }

    // Test 14: Update nonexistent trip
    @Test
    void testUpdateNonexistentTrip() throws Exception {

        mockMvc.perform(put(BASE_URL + "/-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validTripJson()))
                .andExpect(status().isNotFound());

        assertEquals(5L, tripRepository.count());
    }

    // Test 15: Delete temporary trip
    @Test
    void testDeleteTrip() throws Exception {

        Integer id = createTemporaryTrip();

        mockMvc.perform(delete(BASE_URL + "/" + id))
                .andExpect(status().isNoContent());

        flushAndClear();

        assertFalse(tripRepository.existsById(id));
        assertEquals(5L, tripRepository.count());

        assertTrue(riderRepository.existsById(1));
        assertTrue(driverRepository.existsById(1));

        mockMvc.perform(get(BASE_URL + "/" + id))
                .andExpect(status().isNotFound());
    }

    // Test 16: Delete nonexistent trip
    @Test
    void testDeleteNonexistentTrip() throws Exception {

        mockMvc.perform(delete(BASE_URL + "/-1"))
                .andExpect(status().isNotFound());
    }

    // Test 17: Count after creation
    @Test
    void testCountAfterCreation() throws Exception {

        createTemporaryTrip();

        mockMvc.perform(get(BASE_URL + "/count"))
                .andExpect(status().isOk())
                .andExpect(content().string("6"));
    }

    // Test 18: Count after deletion
    @Test
    void testCountAfterDeletion() throws Exception {

        Integer id = createTemporaryTrip();

        mockMvc.perform(delete(BASE_URL + "/" + id))
                .andExpect(status().isNoContent());

        flushAndClear();

        mockMvc.perform(get(BASE_URL + "/count"))
                .andExpect(status().isOk())
                .andExpect(content().string("5"));
    }

    // Test 19: Reject missing rider
    @Test
    void testMissingRiderRejected() throws Exception {

        expectInvalidField(validTripJson()
                .replace("{\"riderId\": 1}", "null"), "rider");
    }

    // Test 20: Reject missing rider ID
    @Test
    void testMissingRiderIdRejected() throws Exception {

        String json = validTripJson()
                .replace("{\"riderId\": 1}", "{}");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        assertEquals(5L, tripRepository.count());
    }

    // Test 21: Reject nonexistent rider
    @Test
    void testNonexistentRiderRejected() throws Exception {

        String json = validTripJson()
                .replace("\"riderId\": 1", "\"riderId\": -1");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Rider not found"));

        assertEquals(5L, tripRepository.count());
    }

    // Test 22: Reject missing driver ID
    @Test
    void testMissingDriverIdRejected() throws Exception {

        String json = validTripJson()
                .replace("{\"driverId\": 1}", "{}");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        assertEquals(5L, tripRepository.count());
    }

    // Test 23: Reject nonexistent driver
    @Test
    void testNonexistentDriverRejected() throws Exception {

        String json = validTripJson()
                .replace("\"driverId\": 1", "\"driverId\": -1");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Driver not found"));

        assertEquals(5L, tripRepository.count());
    }

    // Test 24: Reject empty pickup location
    @Test
    void testEmptyPickupRejected() throws Exception {

        expectInvalidField(validTripJson()
                .replace("HTTP Test Pickup", ""), "pickupLocation");
    }

    // Test 25: Reject empty destination
    @Test
    void testEmptyDestinationRejected() throws Exception {

        expectInvalidField(validTripJson()
                .replace("HTTP Test Destination", ""), "destination");
    }

    // Test 26: Reject invalid trip type
    @Test
    void testInvalidTripTypeRejected() throws Exception {

        expectInvalidField(validTripJson()
                .replace("\"Ride\"", "\"InvalidType\""), "tripType");
    }

    // Test 27: Reject negative fare
    @Test
    void testNegativeFareRejected() throws Exception {

        expectInvalidField(validTripJson()
                .replace("125.00", "-50.00"), "fare");
    }

    // Test 28: Accept minimum fare of zero
    @Test
    void testZeroFareAccepted() throws Exception {

        String json = validTripJson()
                .replace("125.00", "0.00");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fare").value(0.0));

        flushAndClear();

        assertEquals(6L, tripRepository.count());
    }

    // Test 29: Reject malformed JSON
    @Test
    void testMalformedJsonRejected() throws Exception {

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Invalid JSON format or field value"))
                .andExpect(jsonPath("$.trace").doesNotExist());

        assertEquals(5L, tripRepository.count());
    }

    // Test 30: Reject invalid update and preserve original fare
    @Test
    void testInvalidUpdateRejected() throws Exception {

        Integer id = createTemporaryTrip();

        String json = validTripJson()
                .replace("125.00", "-50.00");

        mockMvc.perform(put(BASE_URL + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.fare").exists());

        flushAndClear();

        assertEquals(0, new BigDecimal("125.00")
                .compareTo(tripRepository.findById(id)
                        .orElseThrow().getFare()));

        assertEquals(6L, tripRepository.count());
    }
}
