package com.ridelink.integration;

import com.ridelink.repository.RatingRepository;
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

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RatingHttpIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RatingRepository ratingRepository;

    @Autowired
    private TripRepository tripRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    private static final String BASE_URL = "/api/ratings";

    @BeforeEach
    void verifyTestDatabase() {

        assertEquals("ridelink_test",
                jdbcTemplate.queryForObject(
                        "SELECT DATABASE()", String.class));

        assertEquals("ridelink_test_app@localhost",
                jdbcTemplate.queryForObject(
                        "SELECT CURRENT_USER()", String.class));

        assertEquals(4L, ratingRepository.count());
        assertEquals(5L, tripRepository.count());
    }

    private String validRatingJson() {

        return """
                {
                    "trip": {"tripId": 4},
                    "score": 3,
                    "comment": "HTTP integration test rating",
                    "ratingDate": "2026-12-26"
                }
                """;
    }

    private void flushAndClear() {

        ratingRepository.flush();
        entityManager.clear();
    }

    private Integer createTemporaryRating() throws Exception {

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRatingJson()))
                .andExpect(status().isCreated());

        flushAndClear();

        return ratingRepository.findAll()
                .stream()
                .filter(rating ->
                        rating.getTrip().getTripId().equals(4))
                .findFirst()
                .orElseThrow()
                .getRatingId();
    }

    private void expectInvalidField(
            String json, String field) throws Exception {

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors." + field).exists());

        assertEquals(4L, ratingRepository.count());
    }

    private void expectAverage(double expected) throws Exception {

        String response = mockMvc.perform(
                        get(BASE_URL + "/average"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertEquals(expected,
                Double.parseDouble(response), 0.000001);
    }

    // Test 1: Retrieve all ratings
    @Test
    void testGetAllRatings() throws Exception {

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(4));
    }

    // Test 2: Retrieve existing rating
    @Test
    void testGetExistingRating() throws Exception {

        mockMvc.perform(get(BASE_URL + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ratingId").value(1))
                .andExpect(jsonPath("$.trip.tripId").value(1))
                .andExpect(jsonPath("$.score").value(5))
                .andExpect(jsonPath("$.comment")
                        .value("Excellent service"));
    }

    // Test 3: Retrieve nonexistent rating
    @Test
    void testGetNonexistentRating() throws Exception {

        mockMvc.perform(get(BASE_URL + "/-1"))
                .andExpect(status().isNotFound());
    }

    // Test 4: Retrieve rating count
    @Test
    void testGetRatingCount() throws Exception {

        mockMvc.perform(get(BASE_URL + "/count"))
                .andExpect(status().isOk())
                .andExpect(content().string("4"));
    }

    // Test 5: Create valid rating
    @Test
    void testCreateRating() throws Exception {

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRatingJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ratingId").isNumber())
                .andExpect(jsonPath("$.trip.tripId").value(4))
                .andExpect(jsonPath("$.score").value(3))
                .andExpect(jsonPath("$.comment")
                        .value("HTTP integration test rating"));

        flushAndClear();

        assertEquals(5L, ratingRepository.count());

        var rating = ratingRepository.findAll()
                .stream()
                .filter(r -> r.getTrip().getTripId().equals(4))
                .findFirst().orElseThrow();

        assertEquals(3, rating.getScore());

        assertEquals("HTTP integration test rating",
                rating.getComment());

        assertEquals(LocalDate.of(2026, 12, 26),
                rating.getRatingDate());
    }

    // Test 6: Retrieve newly created rating
    @Test
    void testRetrieveCreatedRating() throws Exception {

        Integer id = createTemporaryRating();

        mockMvc.perform(get(BASE_URL + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ratingId").value(id))
                .andExpect(jsonPath("$.trip.tripId").value(4))
                .andExpect(jsonPath("$.score").value(3));
    }

    // Test 7: Update rating details
    @Test
    void testUpdateRating() throws Exception {

        Integer id = createTemporaryRating();

        String json = validRatingJson()
                .replace("\"score\": 3", "\"score\": 5")
                .replace("HTTP integration test rating",
                        "Updated HTTP rating")
                .replace("2026-12-26", "2026-12-27");

        mockMvc.perform(put(BASE_URL + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ratingId").value(id))
                .andExpect(jsonPath("$.score").value(5))
                .andExpect(jsonPath("$.comment")
                        .value("Updated HTTP rating"));

        flushAndClear();

        var rating = ratingRepository.findById(id).orElseThrow();

        assertEquals(5, rating.getScore());
        assertEquals("Updated HTTP rating", rating.getComment());

        assertEquals(LocalDate.of(2026, 12, 27),
                rating.getRatingDate());

        assertEquals(4, rating.getTrip().getTripId());
    }

    // Test 8: Update nonexistent rating
    @Test
    void testUpdateNonexistentRating() throws Exception {

        mockMvc.perform(put(BASE_URL + "/-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRatingJson()))
                .andExpect(status().isNotFound());

        assertEquals(4L, ratingRepository.count());
    }

    // Test 9: Delete rating and preserve related trip
    @Test
    void testDeleteRating() throws Exception {

        Integer id = createTemporaryRating();

        mockMvc.perform(delete(BASE_URL + "/" + id))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        flushAndClear();

        assertFalse(ratingRepository.existsById(id));
        assertTrue(tripRepository.existsById(4));

        assertEquals(4L, ratingRepository.count());
        assertEquals(5L, tripRepository.count());

        mockMvc.perform(get(BASE_URL + "/" + id))
                .andExpect(status().isNotFound());
    }

    // Test 10: Delete nonexistent rating
    @Test
    void testDeleteNonexistentRating() throws Exception {

        mockMvc.perform(delete(BASE_URL + "/-1"))
                .andExpect(status().isNotFound());
    }

    // Test 11: Count after creation
    @Test
    void testCountAfterCreation() throws Exception {

        createTemporaryRating();

        mockMvc.perform(get(BASE_URL + "/count"))
                .andExpect(status().isOk())
                .andExpect(content().string("5"));
    }

    // Test 12: Count after deletion
    @Test
    void testCountAfterDeletion() throws Exception {

        Integer id = createTemporaryRating();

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

        expectInvalidField(validRatingJson()
                .replace("{\"tripId\": 4}", "null"), "trip");
    }

    // Test 14: Reject missing trip ID
    @Test
    void testMissingTripIdRejected() throws Exception {

        String json = validRatingJson()
                .replace("{\"tripId\": 4}", "{}");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        assertEquals(4L, ratingRepository.count());
    }

    // Test 15: Reject nonexistent trip
    @Test
    void testNonexistentTripRejected() throws Exception {

        String json = validRatingJson()
                .replace("\"tripId\": 4", "\"tripId\": -1");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Trip not found"));

        assertEquals(4L, ratingRepository.count());
    }

    // Test 16: Reject score below minimum
    @Test
    void testScoreBelowMinimumRejected() throws Exception {

        expectInvalidField(validRatingJson()
                .replace("\"score\": 3", "\"score\": 0"), "score");
    }

    // Test 17: Reject score above maximum
    @Test
    void testScoreAboveMaximumRejected() throws Exception {

        expectInvalidField(validRatingJson()
                .replace("\"score\": 3", "\"score\": 6"), "score");
    }

    // Test 18: Reject missing score
    @Test
    void testMissingScoreRejected() throws Exception {

        expectInvalidField(validRatingJson()
                .replace("\"score\": 3", "\"score\": null"), "score");
    }

    // Test 19: Accept minimum score
    @Test
    void testMinimumScoreAccepted() throws Exception {

        String json = validRatingJson()
                .replace("\"score\": 3", "\"score\": 1");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.score").value(1));

        flushAndClear();

        assertEquals(5L, ratingRepository.count());
        expectAverage(3.8);
    }

    // Test 20: Accept maximum score
    @Test
    void testMaximumScoreAccepted() throws Exception {

        String json = validRatingJson()
                .replace("\"score\": 3", "\"score\": 5");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.score").value(5));

        flushAndClear();

        assertEquals(5L, ratingRepository.count());
        expectAverage(4.6);
    }

    // Test 21: Default rating date
    @Test
    void testDefaultRatingDate() throws Exception {

        LocalDate before = LocalDate.now();

        String json = validRatingJson()
                .replace("\"2026-12-26\"", "null");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ratingDate").exists());

        flushAndClear();

        var rating = ratingRepository.findAll()
                .stream()
                .filter(r -> r.getTrip().getTripId().equals(4))
                .findFirst().orElseThrow();

        assertFalse(rating.getRatingDate().isBefore(before));

        assertFalse(rating.getRatingDate().isAfter(LocalDate.now()));
    }

    // Test 22: Accept optional null comment
    @Test
    void testNullCommentAccepted() throws Exception {

        String json = validRatingJson()
                .replace("\"HTTP integration test rating\"", "null");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated());

        flushAndClear();

        var rating = ratingRepository.findAll()
                .stream()
                .filter(r -> r.getTrip().getTripId().equals(4))
                .findFirst().orElseThrow();

        assertNull(rating.getComment());
    }

    // Test 23: Reject excessively long comment
    @Test
    void testLongCommentRejected() throws Exception {

        expectInvalidField(validRatingJson()
                .replace("HTTP integration test rating",
                        "A".repeat(501)), "comment");
    }

    // Test 24: Reject duplicate rating for the same trip
    @Test
    void testDuplicateTripRatingRejected() throws Exception {

        String json = validRatingJson()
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

    // Test 25: Reject malformed JSON
    @Test
    void testMalformedJsonRejected() throws Exception {

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Invalid JSON format or field value"))
                .andExpect(jsonPath("$.trace").doesNotExist());

        assertEquals(4L, ratingRepository.count());
    }

    // Test 26: Reject invalid update and preserve original score
    @Test
    void testInvalidUpdateRejected() throws Exception {

        Integer id = createTemporaryRating();

        String json = validRatingJson()
                .replace("\"score\": 3", "\"score\": 6");

        mockMvc.perform(put(BASE_URL + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.score").exists());

        flushAndClear();

        assertEquals(3, ratingRepository.findById(id)
                .orElseThrow().getScore());

        assertEquals(5L, ratingRepository.count());
    }

    // Test 27: Verify baseline average rating
    @Test
    void testBaselineAverage() throws Exception {

        expectAverage(4.5);
    }

    // Test 28: Average after creating rating
    @Test
    void testAverageAfterCreation() throws Exception {

        createTemporaryRating();

        expectAverage(4.2);
    }

    // Test 29: Average after updating rating
    @Test
    void testAverageAfterUpdate() throws Exception {

        Integer id = createTemporaryRating();

        expectAverage(4.2);

        String json = validRatingJson()
                .replace("\"score\": 3", "\"score\": 5");

        mockMvc.perform(put(BASE_URL + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk());

        flushAndClear();

        expectAverage(4.6);
    }

    // Test 30: Average after deleting rating
    @Test
    void testAverageAfterDeletion() throws Exception {

        Integer id = createTemporaryRating();

        expectAverage(4.2);

        mockMvc.perform(delete(BASE_URL + "/" + id))
                .andExpect(status().isNoContent());

        flushAndClear();

        expectAverage(4.5);
    }

    // Test 31: Average when no ratings exist
    @Test
    void testAverageWithNoRatings() throws Exception {

        ratingRepository.deleteAll();

        flushAndClear();

        assertEquals(0L, ratingRepository.count());
        assertEquals(5L, tripRepository.count());

        expectAverage(0.0);
    }

    // Test 32: Reject invalid date format
    @Test
    void testInvalidDateRejected() throws Exception {

        String json = validRatingJson()
                .replace("2026-12-26", "invalid-date");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Invalid JSON format or field value"));

        assertEquals(4L, ratingRepository.count());
    }
}
