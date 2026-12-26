package com.ridelink.integration;

import com.ridelink.entity.Rider;
import com.ridelink.repository.RiderRepository;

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

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RiderHttpIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RiderRepository riderRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    private static final String BASE_URL = "/api/riders";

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

    // Generate reusable valid JSON request
    private String validRiderJson() {

        return """
                {
                    "firstName": "HTTP",
                    "lastName": "Tester",
                    "phoneNo": "01099999991",
                    "email": "http.rider@example.com"
                }
                """;
    }

    // Flush changes and clear cached entities
    private void flushAndClear() {

        riderRepository.flush();
        entityManager.clear();
    }

    // Create a temporary rider through the HTTP API
    private Integer createTemporaryRider() throws Exception {

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRiderJson()))
                .andExpect(status().isCreated());

        flushAndClear();

        return riderRepository.findAll()
                .stream()
                .filter(rider -> "http.rider@example.com"
                        .equals(rider.getEmail()))
                .findFirst()
                .orElseThrow()
                .getRiderId();
    }

    // Test 1: GET all riders
    @Test
    void testGetAllRiders() throws Exception {

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(3));
    }

    // Test 2: GET existing rider
    @Test
    void testGetExistingRider() throws Exception {

        mockMvc.perform(get(BASE_URL + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.riderId").value(1))
                .andExpect(jsonPath("$.firstName").value("Ahmed"))
                .andExpect(jsonPath("$.lastName").value("Hassan"))
                .andExpect(jsonPath("$.phoneNo").value("01011111111"))
                .andExpect(jsonPath("$.email").value("ahmed@gmail.com"));
    }

    // Test 3: GET nonexistent rider
    @Test
    void testGetNonexistentRider() throws Exception {

        mockMvc.perform(get(BASE_URL + "/-1"))
                .andExpect(status().isNotFound());
    }

    // Test 4: GET rider count
    @Test
    void testGetRiderCount() throws Exception {

        mockMvc.perform(get(BASE_URL + "/count"))
                .andExpect(status().isOk())
                .andExpect(content().string("3"));
    }

    // Test 5: POST valid rider
    @Test
    void testCreateRider() throws Exception {

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRiderJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.riderId").isNumber())
                .andExpect(jsonPath("$.firstName").value("HTTP"))
                .andExpect(jsonPath("$.lastName").value("Tester"))
                .andExpect(jsonPath("$.phoneNo").value("01099999991"))
                .andExpect(jsonPath("$.email")
                        .value("http.rider@example.com"));

        flushAndClear();

        assertEquals(4L, riderRepository.count());

        assertTrue(riderRepository.findAll()
                .stream()
                .anyMatch(rider -> "http.rider@example.com"
                        .equals(rider.getEmail())));
    }

    // Test 6: GET newly created rider
    @Test
    void testRetrieveCreatedRider() throws Exception {

        Integer id = createTemporaryRider();

        mockMvc.perform(get(BASE_URL + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.riderId").value(id))
                .andExpect(jsonPath("$.email")
                        .value("http.rider@example.com"));
    }

    // Test 7: PUT valid rider update
    @Test
    void testUpdateRider() throws Exception {

        Integer id = createTemporaryRider();

        String updatedJson = """
                {
                    "firstName": "Updated",
                    "lastName": "Rider",
                    "phoneNo": "01099999992",
                    "email": "updated.http@example.com"
                }
                """;

        mockMvc.perform(put(BASE_URL + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatedJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.riderId").value(id))
                .andExpect(jsonPath("$.firstName").value("Updated"))
                .andExpect(jsonPath("$.lastName").value("Rider"))
                .andExpect(jsonPath("$.phoneNo").value("01099999992"))
                .andExpect(jsonPath("$.email")
                        .value("updated.http@example.com"));

        flushAndClear();

        Rider updated = riderRepository
                .findById(id).orElseThrow();

        assertEquals("Updated", updated.getFirstName());
        assertEquals("Rider", updated.getLastName());
        assertEquals("01099999992", updated.getPhoneNo());
        assertEquals("updated.http@example.com", updated.getEmail());

        assertEquals(4L, riderRepository.count());
    }

    // Test 8: PUT nonexistent rider
    @Test
    void testUpdateNonexistentRider() throws Exception {

        mockMvc.perform(put(BASE_URL + "/-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRiderJson()))
                .andExpect(status().isNotFound());

        assertEquals(3L, riderRepository.count());
    }

    // Test 9: DELETE existing rider
    @Test
    void testDeleteRider() throws Exception {

        Integer id = createTemporaryRider();

        mockMvc.perform(delete(BASE_URL + "/" + id))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        flushAndClear();

        assertFalse(riderRepository.existsById(id));
        assertEquals(3L, riderRepository.count());

        mockMvc.perform(get(BASE_URL + "/" + id))
                .andExpect(status().isNotFound());
    }

    // Test 10: DELETE nonexistent rider
    @Test
    void testDeleteNonexistentRider() throws Exception {

        mockMvc.perform(delete(BASE_URL + "/-1"))
                .andExpect(status().isNotFound());

        assertEquals(3L, riderRepository.count());
    }

    // Test 11: POST missing first name
    @Test
    void testMissingFirstNameRejected() throws Exception {

        String json = """
                {
                    "lastName": "Tester",
                    "phoneNo": "01099999991",
                    "email": "http.rider@example.com"
                }
                """;

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error")
                        .value("Validation Failed"))
                .andExpect(jsonPath("$.errors.firstName").exists());

        assertEquals(3L, riderRepository.count());
    }

    // Test 12: POST missing last name
    @Test
    void testMissingLastNameRejected() throws Exception {

        String json = """
                {
                    "firstName": "HTTP",
                    "phoneNo": "01099999991",
                    "email": "http.rider@example.com"
                }
                """;

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.lastName").exists());

        assertEquals(3L, riderRepository.count());
    }

    // Test 13: POST invalid email
    @Test
    void testInvalidEmailRejected() throws Exception {

        String json = validRiderJson()
                .replace("http.rider@example.com", "invalid-email");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists());

        assertEquals(3L, riderRepository.count());
    }

    // Test 14: POST invalid phone number
    @Test
    void testInvalidPhoneRejected() throws Exception {

        String json = validRiderJson()
                .replace("01099999991", "abc123");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.phoneNo").exists());

        assertEquals(3L, riderRepository.count());
    }

    // Test 15: POST duplicate email
    @Test
    void testDuplicateEmailRejected() throws Exception {

        String json = validRiderJson()
                .replace("http.rider@example.com", "ahmed@gmail.com");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(
                        "A record with these unique details already exists"))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    // Test 16: POST duplicate phone number
    @Test
    void testDuplicatePhoneRejected() throws Exception {

        String json = validRiderJson()
                .replace("01099999991", "01011111111");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(
                        "A record with these unique details already exists"));
    }

    // Test 17: POST malformed JSON
    @Test
    void testMalformedJsonRejected() throws Exception {

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(
                        "Invalid JSON format or field value"))
                .andExpect(jsonPath("$.trace").doesNotExist());

        assertEquals(3L, riderRepository.count());
    }

    // Test 18: PUT invalid email
    @Test
    void testInvalidUpdateRejected() throws Exception {

        Integer id = createTemporaryRider();

        String json = validRiderJson()
                .replace("http.rider@example.com", "invalid-email");

        mockMvc.perform(put(BASE_URL + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists());

        flushAndClear();

        Rider rider = riderRepository
                .findById(id).orElseThrow();

        assertEquals("http.rider@example.com", rider.getEmail());
        assertEquals(4L, riderRepository.count());
    }

    // Test 19: Count after creation
    @Test
    void testCountAfterCreation() throws Exception {

        createTemporaryRider();

        mockMvc.perform(get(BASE_URL + "/count"))
                .andExpect(status().isOk())
                .andExpect(content().string("4"));
    }

    // Test 20: Count after deletion
    @Test
    void testCountAfterDeletion() throws Exception {

        Integer id = createTemporaryRider();

        mockMvc.perform(delete(BASE_URL + "/" + id))
                .andExpect(status().isNoContent());

        flushAndClear();

        mockMvc.perform(get(BASE_URL + "/count"))
                .andExpect(status().isOk())
                .andExpect(content().string("3"));
    }
}
