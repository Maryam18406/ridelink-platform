package com.ridelink.integration;

import com.ridelink.repository.DriverRepository;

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
class DriverHttpIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DriverRepository driverRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static final String BASE_URL = "/api/drivers";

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

    private String validDriverJson() {

        return """
                {
                    "firstName": "HTTP",
                    "lastName": "Driver",
                    "phoneNo": "01199999991",
                    "email": "http.driver@example.com",
                    "availability": "Online",
                    "licenseNo": "HTTPLIC001"
                }
                """;
    }

    // Test 1: Reject invalid email
    @Test
    void testInvalidEmailRejected() throws Exception {

        String json = validDriverJson()
                .replace("http.driver@example.com",
                        "invalid-email");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists());

        assertEquals(3L, driverRepository.count());
    }

    // Test 2: Reject invalid phone number
    @Test
    void testInvalidPhoneRejected() throws Exception {

        String json = validDriverJson()
                .replace("01199999991", "abc123");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.phoneNo").exists());

        assertEquals(3L, driverRepository.count());
    }

    // Test 3: Reject empty first name
    @Test
    void testEmptyFirstNameRejected() throws Exception {

        String json = validDriverJson()
                .replace("\"HTTP\"", "\"\"");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.firstName").exists());

        assertEquals(3L, driverRepository.count());
    }

    // Test 4: Reject empty last name
    @Test
    void testEmptyLastNameRejected() throws Exception {

        String json = validDriverJson()
                .replace("\"Driver\"", "\"\"");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.lastName").exists());

        assertEquals(3L, driverRepository.count());
    }

    // Test 5: Reject empty license number
    @Test
    void testEmptyLicenseRejected() throws Exception {

        String json = validDriverJson()
                .replace("HTTPLIC001", "");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.licenseNo").exists());

        assertEquals(3L, driverRepository.count());
    }

    // Test 6: Reject empty availability
    @Test
    void testEmptyAvailabilityRejected() throws Exception {

        String json = validDriverJson()
                .replace("\"Online\"", "\"\"");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.availability").exists());

        assertEquals(3L, driverRepository.count());
    }


    // Flush database changes and clear cached entities
    @Autowired
    private jakarta.persistence.EntityManager entityManager;

    private void flushAndClear() {

        driverRepository.flush();
        entityManager.clear();
    }

    // Create a temporary driver through the API
    private Integer createTemporaryDriver() throws Exception {

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validDriverJson()))
                .andExpect(status().isCreated());

        flushAndClear();

        return driverRepository.findAll()
                .stream()
                .filter(driver -> "http.driver@example.com"
                        .equals(driver.getEmail()))
                .findFirst()
                .orElseThrow()
                .getDriverId();
    }

    // Test 7: Retrieve all drivers
    @Test
    void testGetAllDrivers() throws Exception {

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(3));
    }

    // Test 8: Retrieve an existing driver
    @Test
    void testGetExistingDriver() throws Exception {

        mockMvc.perform(get(BASE_URL + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.driverId").value(1))
                .andExpect(jsonPath("$.firstName").value("Mohamed"))
                .andExpect(jsonPath("$.lastName").value("Ibrahim"))
                .andExpect(jsonPath("$.phoneNo").value("01111111111"))
                .andExpect(jsonPath("$.email").value("mohamed@gmail.com"))
                .andExpect(jsonPath("$.availability").value("Online"))
                .andExpect(jsonPath("$.licenseNo").value("LIC001"));
    }

    // Test 9: Retrieve nonexistent driver
    @Test
    void testGetNonexistentDriver() throws Exception {

        mockMvc.perform(get(BASE_URL + "/-1"))
                .andExpect(status().isNotFound());
    }

    // Test 10: Retrieve driver count
    @Test
    void testGetDriverCount() throws Exception {

        mockMvc.perform(get(BASE_URL + "/count"))
                .andExpect(status().isOk())
                .andExpect(content().string("3"));
    }

    // Test 11: Create valid driver
    @Test
    void testCreateDriver() throws Exception {

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validDriverJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.driverId").isNumber())
                .andExpect(jsonPath("$.firstName").value("HTTP"))
                .andExpect(jsonPath("$.lastName").value("Driver"))
                .andExpect(jsonPath("$.phoneNo").value("01199999991"))
                .andExpect(jsonPath("$.email")
                        .value("http.driver@example.com"))
                .andExpect(jsonPath("$.availability").value("Online"))
                .andExpect(jsonPath("$.licenseNo").value("HTTPLIC001"));

        flushAndClear();

        assertEquals(4L, driverRepository.count());

        assertTrue(driverRepository.findAll()
                .stream()
                .anyMatch(driver -> "http.driver@example.com"
                        .equals(driver.getEmail())));
    }

    // Test 12: Retrieve newly created driver
    @Test
    void testRetrieveCreatedDriver() throws Exception {

        Integer id = createTemporaryDriver();

        mockMvc.perform(get(BASE_URL + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.driverId").value(id))
                .andExpect(jsonPath("$.email")
                        .value("http.driver@example.com"));
    }

    // Test 13: Update existing driver
    @Test
    void testUpdateDriver() throws Exception {

        Integer id = createTemporaryDriver();

        String json = """
                {
                    "firstName": "Updated",
                    "lastName": "Driver",
                    "phoneNo": "01199999992",
                    "email": "updated.driver@example.com",
                    "availability": "Offline",
                    "licenseNo": "HTTPLIC002"
                }
                """;

        mockMvc.perform(put(BASE_URL + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.driverId").value(id))
                .andExpect(jsonPath("$.firstName").value("Updated"))
                .andExpect(jsonPath("$.lastName").value("Driver"))
                .andExpect(jsonPath("$.phoneNo").value("01199999992"))
                .andExpect(jsonPath("$.email")
                        .value("updated.driver@example.com"))
                .andExpect(jsonPath("$.availability").value("Offline"))
                .andExpect(jsonPath("$.licenseNo").value("HTTPLIC002"));

        flushAndClear();

        var driver = driverRepository.findById(id).orElseThrow();

        assertEquals("Updated", driver.getFirstName());
        assertEquals("Driver", driver.getLastName());
        assertEquals("01199999992", driver.getPhoneNo());
        assertEquals("updated.driver@example.com", driver.getEmail());
        assertEquals("Offline", driver.getAvailability());
        assertEquals("HTTPLIC002", driver.getLicenseNo());

        assertEquals(4L, driverRepository.count());
    }

    // Test 14: Update nonexistent driver
    @Test
    void testUpdateNonexistentDriver() throws Exception {

        mockMvc.perform(put(BASE_URL + "/-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validDriverJson()))
                .andExpect(status().isNotFound());

        assertEquals(3L, driverRepository.count());
    }

    // Test 15: Delete temporary driver
    @Test
    void testDeleteDriver() throws Exception {

        Integer id = createTemporaryDriver();

        mockMvc.perform(delete(BASE_URL + "/" + id))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        flushAndClear();

        assertFalse(driverRepository.existsById(id));
        assertEquals(3L, driverRepository.count());

        mockMvc.perform(get(BASE_URL + "/" + id))
                .andExpect(status().isNotFound());
    }

    // Test 16: Delete nonexistent driver
    @Test
    void testDeleteNonexistentDriver() throws Exception {

        mockMvc.perform(delete(BASE_URL + "/-1"))
                .andExpect(status().isNotFound());

        assertEquals(3L, driverRepository.count());
    }

    // Test 17: Reject duplicate email
    @Test
    void testDuplicateEmailRejected() throws Exception {

        String json = validDriverJson()
                .replace("http.driver@example.com", "mohamed@gmail.com");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(
                        "A record with these unique details already exists"))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    // Test 18: Reject duplicate phone number
    @Test
    void testDuplicatePhoneRejected() throws Exception {

        String json = validDriverJson()
                .replace("01199999991", "01111111111");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(
                        "A record with these unique details already exists"));
    }

    // Test 19: Reject duplicate license number
    @Test
    void testDuplicateLicenseRejected() throws Exception {

        String json = validDriverJson()
                .replace("HTTPLIC001", "LIC001");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(
                        "A record with these unique details already exists"));
    }

    // Test 20: Reject malformed JSON
    @Test
    void testMalformedJsonRejected() throws Exception {

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(
                        "Invalid JSON format or field value"))
                .andExpect(jsonPath("$.trace").doesNotExist());

        assertEquals(3L, driverRepository.count());
    }

    // Test 21: Reject invalid update
    @Test
    void testInvalidUpdateRejected() throws Exception {

        Integer id = createTemporaryDriver();

        String json = validDriverJson()
                .replace("http.driver@example.com", "invalid-email");

        mockMvc.perform(put(BASE_URL + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists());

        flushAndClear();

        var driver = driverRepository.findById(id).orElseThrow();

        assertEquals("http.driver@example.com", driver.getEmail());
        assertEquals(4L, driverRepository.count());
    }

    // Test 22: Count after creation
    @Test
    void testCountAfterCreation() throws Exception {

        createTemporaryDriver();

        mockMvc.perform(get(BASE_URL + "/count"))
                .andExpect(status().isOk())
                .andExpect(content().string("4"));
    }

    // Test 23: Count after deletion
    @Test
    void testCountAfterDeletion() throws Exception {

        Integer id = createTemporaryDriver();

        mockMvc.perform(delete(BASE_URL + "/" + id))
                .andExpect(status().isNoContent());

        flushAndClear();

        mockMvc.perform(get(BASE_URL + "/count"))
                .andExpect(status().isOk())
                .andExpect(content().string("3"));
    }

    // Test 24: Reject excessively long first name
    @Test
    void testLongFirstNameRejected() throws Exception {

        String json = validDriverJson()
                .replace("HTTP", "A".repeat(51));

        // Use a request containing only an oversized first name
        json = validDriverJson().replace(
                "\"HTTP\"", "\"" + "A".repeat(51) + "\"");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.firstName").exists());

        assertEquals(3L, driverRepository.count());
    }

}
