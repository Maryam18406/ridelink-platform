package com.ridelink.integration;

import com.ridelink.entity.Driver;
import com.ridelink.repository.DriverRepository;
import com.ridelink.repository.VehicleRepository;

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
class VehicleHttpIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private DriverRepository driverRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    private static final String BASE_URL = "/api/vehicles";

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

    // Create a temporary driver without an assigned vehicle
    private Integer createTemporaryDriver(int number) {

        Driver driver = new Driver();

        driver.setFirstName("HTTP");
        driver.setLastName("Driver");
        driver.setPhoneNo("0119999999" + number);
        driver.setEmail("vehicle.http" + number + "@example.com");
        driver.setAvailability("Online");
        driver.setLicenseNo("HTTPVEHLIC" + number);

        return driverRepository.saveAndFlush(driver).getDriverId();
    }

    // Generate valid vehicle JSON
    private String validVehicleJson(Integer driverId) {

        return """
                {
                    "driver": {"driverId": %d},
                    "plateNo": "HTTPV001",
                    "color": "Blue",
                    "model": "Toyota Yaris",
                    "vehicleType": "Car"
                }
                """.formatted(driverId);
    }

    private void flushAndClear() {

        vehicleRepository.flush();
        entityManager.clear();
    }

    // Create a temporary vehicle through the API
    private Integer createTemporaryVehicle() throws Exception {

        Integer driverId = createTemporaryDriver(1);

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validVehicleJson(driverId)))
                .andExpect(status().isCreated());

        flushAndClear();

        return vehicleRepository.findAll()
                .stream()
                .filter(vehicle -> "HTTPV001"
                        .equals(vehicle.getPlateNo()))
                .findFirst()
                .orElseThrow()
                .getVehicleId();
    }

    // Test 1: Retrieve all vehicles
    @Test
    void testGetAllVehicles() throws Exception {

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(3));
    }

    // Test 2: Retrieve existing vehicle
    @Test
    void testGetExistingVehicle() throws Exception {

        mockMvc.perform(get(BASE_URL + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicleId").value(1))
                .andExpect(jsonPath("$.driver.driverId").value(1))
                .andExpect(jsonPath("$.plateNo").value("ABC123"))
                .andExpect(jsonPath("$.color").value("Black"))
                .andExpect(jsonPath("$.model").value("Toyota Corolla"))
                .andExpect(jsonPath("$.vehicleType").value("Car"));
    }

    // Test 3: Retrieve nonexistent vehicle
    @Test
    void testGetNonexistentVehicle() throws Exception {

        mockMvc.perform(get(BASE_URL + "/-1"))
                .andExpect(status().isNotFound());
    }

    // Test 4: Retrieve vehicle count
    @Test
    void testGetVehicleCount() throws Exception {

        mockMvc.perform(get(BASE_URL + "/count"))
                .andExpect(status().isOk())
                .andExpect(content().string("3"));
    }

    // Test 5: Create valid vehicle
    @Test
    void testCreateVehicle() throws Exception {

        Integer driverId = createTemporaryDriver(1);

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validVehicleJson(driverId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.vehicleId").isNumber())
                .andExpect(jsonPath("$.driver.driverId").value(driverId))
                .andExpect(jsonPath("$.plateNo").value("HTTPV001"))
                .andExpect(jsonPath("$.color").value("Blue"))
                .andExpect(jsonPath("$.model").value("Toyota Yaris"))
                .andExpect(jsonPath("$.vehicleType").value("Car"));

        flushAndClear();

        assertEquals(4L, vehicleRepository.count());

        assertTrue(vehicleRepository.findAll()
                .stream()
                .anyMatch(vehicle -> "HTTPV001"
                        .equals(vehicle.getPlateNo())));
    }

    // Test 6: Retrieve newly created vehicle
    @Test
    void testRetrieveCreatedVehicle() throws Exception {

        Integer id = createTemporaryVehicle();

        mockMvc.perform(get(BASE_URL + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicleId").value(id))
                .andExpect(jsonPath("$.plateNo").value("HTTPV001"));
    }

    // Test 7: Update vehicle details
    @Test
    void testUpdateVehicle() throws Exception {

        Integer id = createTemporaryVehicle();

        Integer driverId = vehicleRepository.findById(id)
                .orElseThrow().getDriver().getDriverId();

        String json = """
                {
                    "driver": {"driverId": %d},
                    "plateNo": "HTTPV002",
                    "color": "White",
                    "model": "Honda Civic",
                    "vehicleType": "Car"
                }
                """.formatted(driverId);

        mockMvc.perform(put(BASE_URL + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicleId").value(id))
                .andExpect(jsonPath("$.plateNo").value("HTTPV002"))
                .andExpect(jsonPath("$.color").value("White"))
                .andExpect(jsonPath("$.model").value("Honda Civic"));

        flushAndClear();

        var vehicle = vehicleRepository.findById(id).orElseThrow();

        assertEquals("HTTPV002", vehicle.getPlateNo());
        assertEquals("White", vehicle.getColor());
        assertEquals("Honda Civic", vehicle.getModel());
        assertEquals("Car", vehicle.getVehicleType());
        assertEquals(driverId, vehicle.getDriver().getDriverId());
    }

    // Test 8: Change assigned driver
    @Test
    void testChangeAssignedDriver() throws Exception {

        Integer id = createTemporaryVehicle();
        Integer newDriverId = createTemporaryDriver(2);

        mockMvc.perform(put(BASE_URL + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validVehicleJson(newDriverId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.driver.driverId")
                        .value(newDriverId));

        flushAndClear();

        assertEquals(newDriverId,
                vehicleRepository.findById(id)
                        .orElseThrow().getDriver().getDriverId());
    }

    // Test 9: Update nonexistent vehicle
    @Test
    void testUpdateNonexistentVehicle() throws Exception {

        Integer driverId = createTemporaryDriver(1);

        mockMvc.perform(put(BASE_URL + "/-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validVehicleJson(driverId)))
                .andExpect(status().isNotFound());

        assertEquals(3L, vehicleRepository.count());
    }

    // Test 10: Delete vehicle without deleting driver
    @Test
    void testDeleteVehicle() throws Exception {

        Integer id = createTemporaryVehicle();

        Integer driverId = vehicleRepository.findById(id)
                .orElseThrow().getDriver().getDriverId();

        mockMvc.perform(delete(BASE_URL + "/" + id))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        flushAndClear();

        assertFalse(vehicleRepository.existsById(id));
        assertTrue(driverRepository.existsById(driverId));
        assertEquals(3L, vehicleRepository.count());

        mockMvc.perform(get(BASE_URL + "/" + id))
                .andExpect(status().isNotFound());
    }

    // Test 11: Delete nonexistent vehicle
    @Test
    void testDeleteNonexistentVehicle() throws Exception {

        mockMvc.perform(delete(BASE_URL + "/-1"))
                .andExpect(status().isNotFound());
    }

    // Test 12: Count after creation
    @Test
    void testCountAfterCreation() throws Exception {

        createTemporaryVehicle();

        mockMvc.perform(get(BASE_URL + "/count"))
                .andExpect(status().isOk())
                .andExpect(content().string("4"));
    }

    // Test 13: Count after deletion
    @Test
    void testCountAfterDeletion() throws Exception {

        Integer id = createTemporaryVehicle();

        mockMvc.perform(delete(BASE_URL + "/" + id))
                .andExpect(status().isNoContent());

        flushAndClear();

        mockMvc.perform(get(BASE_URL + "/count"))
                .andExpect(status().isOk())
                .andExpect(content().string("3"));
    }

    // Test 14: Reject missing driver
    @Test
    void testMissingDriverRejected() throws Exception {

        String json = """
                {
                    "plateNo": "HTTPV001",
                    "color": "Blue",
                    "model": "Toyota Yaris",
                    "vehicleType": "Car"
                }
                """;

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.driver").exists());

        assertEquals(3L, vehicleRepository.count());
    }

    // Test 15: Reject missing driver ID
    @Test
    void testMissingDriverIdRejected() throws Exception {

        String json = """
                {
                    "driver": {},
                    "plateNo": "HTTPV001",
                    "color": "Blue",
                    "model": "Toyota Yaris",
                    "vehicleType": "Car"
                }
                """;

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        assertEquals(3L, vehicleRepository.count());
    }

    // Test 16: Reject nonexistent driver
    @Test
    void testNonexistentDriverRejected() throws Exception {

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validVehicleJson(-1)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        assertEquals(3L, vehicleRepository.count());
    }

    // Test 17: Reject empty plate number
    @Test
    void testEmptyPlateRejected() throws Exception {

        String json = validVehicleJson(1)
                .replace("HTTPV001", "");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.plateNo").exists());

        assertEquals(3L, vehicleRepository.count());
    }

    // Test 18: Reject empty model
    @Test
    void testEmptyModelRejected() throws Exception {

        String json = validVehicleJson(1)
                .replace("Toyota Yaris", "");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.model").exists());

        assertEquals(3L, vehicleRepository.count());
    }

    // Test 19: Reject empty vehicle type
    @Test
    void testEmptyVehicleTypeRejected() throws Exception {

        String json = validVehicleJson(1)
                .replace("\"Car\"", "\"\"");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.vehicleType").exists());

        assertEquals(3L, vehicleRepository.count());
    }

    // Test 20: Reject duplicate plate number
    @Test
    void testDuplicatePlateRejected() throws Exception {

        Integer driverId = createTemporaryDriver(1);

        String json = validVehicleJson(driverId)
                .replace("HTTPV001", "ABC123");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(
                        "A record with these unique details already exists"))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    // Test 21: Reject second vehicle for the same driver
    @Test
    void testDuplicateDriverRejected() throws Exception {

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validVehicleJson(1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(
                        "A record with these unique details already exists"));
    }

    // Test 22: Reject excessively long plate number
    @Test
    void testLongPlateRejected() throws Exception {

        String json = validVehicleJson(1)
                .replace("HTTPV001", "A".repeat(21));

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.plateNo").exists());

        assertEquals(3L, vehicleRepository.count());
    }

    // Test 23: Reject malformed JSON
    @Test
    void testMalformedJsonRejected() throws Exception {

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Invalid JSON format or field value"))
                .andExpect(jsonPath("$.trace").doesNotExist());

        assertEquals(3L, vehicleRepository.count());
    }

    // Test 24: Reject invalid update and preserve original data
    @Test
    void testInvalidUpdateRejected() throws Exception {

        Integer id = createTemporaryVehicle();

        Integer driverId = vehicleRepository.findById(id)
                .orElseThrow().getDriver().getDriverId();

        String json = validVehicleJson(driverId)
                .replace("HTTPV001", "");

        mockMvc.perform(put(BASE_URL + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.plateNo").exists());

        flushAndClear();

        assertEquals("HTTPV001",
                vehicleRepository.findById(id)
                        .orElseThrow().getPlateNo());

        assertEquals(4L, vehicleRepository.count());
    }
}
