package com.ridelink.integration;

import com.ridelink.entity.Rating;
import com.ridelink.entity.Trip;

import com.ridelink.repository.RatingRepository;
import com.ridelink.repository.TripRepository;

import com.ridelink.service.RatingService;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DataAccessException;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RatingIntegrationTest {

    @Autowired
    private RatingService ratingService;

    @Autowired
    private RatingRepository ratingRepository;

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

        assertEquals(4L, ratingRepository.count());
        assertEquals(5L, tripRepository.count());

        assertEquals(4.5,
                ratingService.getAverageRating(), 0.0001);
    }

    // Create reusable test rating
    private Rating createTestRating() {

        Rating rating = new Rating();

        rating.setTrip(tripRepository
                .findById(4).orElseThrow());

        rating.setScore(3);
        rating.setComment("Integration test rating");

        rating.setRatingDate(
                LocalDate.of(2026, 12, 26));

        return rating;
    }

    // Execute SQL and clear cached entities
    private void flushAndClear() {

        ratingRepository.flush();
        entityManager.clear();
    }

    // Retrieve rating directly from database
    private Rating reloadRating(Integer id) {

        flushAndClear();

        return ratingRepository
                .findById(id).orElseThrow();
    }

    // Test 1: Retrieve all ratings
    @Test
    void testGetAllRatings() {

        assertEquals(4,
                ratingService.getAllRatings().size());
    }

    // Test 2: Retrieve an existing rating
    @Test
    void testGetExistingRating() {

        Rating rating = ratingService
                .getRatingById(1).orElseThrow();

        assertEquals(5, rating.getScore());

        assertEquals("Excellent service",
                rating.getComment());

        assertEquals(1, rating.getTrip().getTripId());

        assertEquals(LocalDate.of(2026, 12, 20),
                rating.getRatingDate());
    }

    // Test 3: Retrieve a nonexistent rating
    @Test
    void testGetNonexistentRating() {

        assertTrue(ratingService
                .getRatingById(-1).isEmpty());
    }

    // Test 4: Create a valid rating
    @Test
    void testCreateRating() {

        Rating saved = ratingService
                .addRating(createTestRating());

        assertNotNull(saved.getRatingId());

        Rating retrieved =
                reloadRating(saved.getRatingId());

        assertEquals(3, retrieved.getScore());

        assertEquals("Integration test rating",
                retrieved.getComment());

        assertEquals(4, retrieved.getTrip().getTripId());

        assertEquals(LocalDate.of(2026, 12, 26),
                retrieved.getRatingDate());

        assertEquals(5L, ratingRepository.count());
    }

    // Test 5: Automatic ID generation
    @Test
    void testAutomaticIdGeneration() {

        Rating rating = createTestRating();

        rating.setRatingId(-999);

        Rating saved = ratingService.addRating(rating);

        flushAndClear();

        assertNotNull(saved.getRatingId());
        assertNotEquals(-999, saved.getRatingId());
        assertTrue(saved.getRatingId() > 0);

        assertTrue(ratingRepository
                .existsById(saved.getRatingId()));
    }

    // Test 6: Update an existing rating
    @Test
    void testUpdateRating() {

        Rating saved = ratingService
                .addRating(createTestRating());

        Integer id = saved.getRatingId();

        Rating updated = createTestRating();

        updated.setScore(5);
        updated.setComment("Updated integration rating");

        updated.setRatingDate(
                LocalDate.of(2026, 12, 27));

        assertTrue(ratingService
                .updateRating(id, updated).isPresent());

        Rating retrieved = reloadRating(id);

        assertEquals(id, retrieved.getRatingId());
        assertEquals(5, retrieved.getScore());

        assertEquals("Updated integration rating",
                retrieved.getComment());

        assertEquals(LocalDate.of(2026, 12, 27),
                retrieved.getRatingDate());

        assertEquals(4, retrieved.getTrip().getTripId());
        assertEquals(5L, ratingRepository.count());
    }

    // Test 7: Update a nonexistent rating
    @Test
    void testUpdateNonexistentRating() {

        assertTrue(ratingService
                .updateRating(-1, createTestRating())
                .isEmpty());

        assertEquals(4L, ratingRepository.count());
    }

    // Test 8: Delete an existing rating
    @Test
    void testDeleteRating() {

        Rating saved = ratingService
                .addRating(createTestRating());

        Integer id = saved.getRatingId();

        flushAndClear();

        assertTrue(ratingService.deleteRating(id));

        flushAndClear();

        assertFalse(ratingRepository.existsById(id));
        assertEquals(4L, ratingRepository.count());

        // Deleting a rating must preserve its trip
        assertTrue(tripRepository.existsById(4));
        assertEquals(5L, tripRepository.count());
    }

    // Test 9: Delete a nonexistent rating
    @Test
    void testDeleteNonexistentRating() {

        assertFalse(ratingService.deleteRating(-1));

        assertEquals(4L, ratingRepository.count());
    }

    // Test 10: Verify rating count
    @Test
    void testCountRatings() {

        assertEquals(4L, ratingService.countRatings());

        ratingService.addRating(createTestRating());

        flushAndClear();

        assertEquals(5L, ratingService.countRatings());
    }

    // Test 11: Accept minimum score
    @Test
    void testMinimumScoreAccepted() {

        Rating rating = createTestRating();

        rating.setScore(1);

        Rating saved = ratingService.addRating(rating);

        Rating retrieved =
                reloadRating(saved.getRatingId());

        assertEquals(1, retrieved.getScore());
    }

    // Test 12: Accept maximum score
    @Test
    void testMaximumScoreAccepted() {

        Rating rating = createTestRating();

        rating.setScore(5);

        Rating saved = ratingService.addRating(rating);

        Rating retrieved =
                reloadRating(saved.getRatingId());

        assertEquals(5, retrieved.getScore());
    }

    // Test 13: Reject score below minimum
    @Test
    void testScoreBelowMinimumRejected() {

        Rating rating = createTestRating();

        rating.setScore(0);

        IllegalArgumentException exception =
                assertThrows(IllegalArgumentException.class,
                        () -> ratingService.addRating(rating));

        assertEquals("Rating score must be between 1 and 5",
                exception.getMessage());

        assertEquals(4L, ratingRepository.count());
    }

    // Test 14: Reject score above maximum
    @Test
    void testScoreAboveMaximumRejected() {

        Rating rating = createTestRating();

        rating.setScore(6);

        IllegalArgumentException exception =
                assertThrows(IllegalArgumentException.class,
                        () -> ratingService.addRating(rating));

        assertEquals("Rating score must be between 1 and 5",
                exception.getMessage());

        assertEquals(4L, ratingRepository.count());
    }

    // Test 15: Reject null score
    @Test
    void testNullScoreRejected() {

        Rating rating = createTestRating();

        rating.setScore(null);

        IllegalArgumentException exception =
                assertThrows(IllegalArgumentException.class,
                        () -> ratingService.addRating(rating));

        assertEquals("Rating score must be between 1 and 5",
                exception.getMessage());

        assertEquals(4L, ratingRepository.count());
    }

    // Test 16: Reject missing trip
    @Test
    void testMissingTripRejected() {

        Rating rating = createTestRating();

        rating.setTrip(null);

        IllegalArgumentException exception =
                assertThrows(IllegalArgumentException.class,
                        () -> ratingService.addRating(rating));

        assertEquals("Trip ID is required",
                exception.getMessage());

        assertEquals(4L, ratingRepository.count());
    }

    // Test 17: Reject missing trip ID
    @Test
    void testMissingTripIdRejected() {

        Rating rating = createTestRating();

        rating.setTrip(new Trip());

        IllegalArgumentException exception =
                assertThrows(IllegalArgumentException.class,
                        () -> ratingService.addRating(rating));

        assertEquals("Trip ID is required",
                exception.getMessage());

        assertEquals(4L, ratingRepository.count());
    }

    // Test 18: Reject nonexistent trip
    @Test
    void testNonexistentTripRejected() {

        Rating rating = createTestRating();

        Trip trip = new Trip();

        trip.setTripId(-1);
        rating.setTrip(trip);

        IllegalArgumentException exception =
                assertThrows(IllegalArgumentException.class,
                        () -> ratingService.addRating(rating));

        assertEquals("Trip not found",
                exception.getMessage());

        assertEquals(4L, ratingRepository.count());
    }

    // Test 19: Verify automatic rating date
    @Test
    void testDefaultRatingDate() {

        Rating rating = createTestRating();

        rating.setRatingDate(null);

        LocalDate before = LocalDate.now();

        Rating saved = ratingService.addRating(rating);

        Rating retrieved =
                reloadRating(saved.getRatingId());

        LocalDate after = LocalDate.now();

        assertNotNull(retrieved.getRatingDate());

        assertFalse(retrieved.getRatingDate().isBefore(before));
        assertFalse(retrieved.getRatingDate().isAfter(after));
    }

    // Test 20: Reject duplicate rating for a trip
    @Test
    void testDuplicateTripRatingRejected() {

        Rating rating = createTestRating();

        rating.setTrip(tripRepository
                .findById(1).orElseThrow());

        assertThrows(DataIntegrityViolationException.class,
                () -> {
                    ratingService.addRating(rating);
                    ratingRepository.flush();
                });
    }

    // Helper: Verify actual MySQL constraint error
    private void verifyDatabaseConstraint(
            int tripId, int score, int expectedErrorCode) {

        DataAccessException exception =
                assertThrows(DataAccessException.class,
                        () -> jdbcTemplate.update(
                                "INSERT INTO RATING " +
                                "(TripID, Score, Comment, RatingDate) " +
                                "VALUES (?, ?, ?, ?)",
                                tripId,
                                score,
                                "Database constraint test",
                                java.sql.Date.valueOf(
                                    "2026-12-26")));

        assertInstanceOf(java.sql.SQLException.class,
                exception.getMostSpecificCause());

        java.sql.SQLException sqlException =
                (java.sql.SQLException)
                        exception.getMostSpecificCause();

        assertEquals(expectedErrorCode,
                sqlException.getErrorCode());
    }

    // Test 21: Verify foreign key enforcement
    @Test
    void testInvalidForeignKeyRejected() {

        assertFalse(tripRepository.existsById(-1));

        verifyDatabaseConstraint(-1, 3, 1452);
    }

    // Test 22: Verify database minimum score constraint
    @Test
    void testDatabaseScoreBelowMinimumRejected() {

        verifyDatabaseConstraint(4, 0, 3819);
    }

    // Test 23: Verify database maximum score constraint
    @Test
    void testDatabaseScoreAboveMaximumRejected() {

        verifyDatabaseConstraint(4, 6, 3819);
    }

    // Test 24: Verify baseline average
    @Test
    void testBaselineAverageRating() {

        assertEquals(4.5,
                ratingService.getAverageRating(), 0.0001);
    }

    // Test 25: Verify average after insertion
    @Test
    void testAverageAfterInsertion() {

        ratingService.addRating(createTestRating());

        flushAndClear();

        assertEquals(5L, ratingRepository.count());

        assertEquals(4.2,
                ratingService.getAverageRating(), 0.0001);
    }

    // Test 26: Verify average after update
    @Test
    void testAverageAfterUpdate() {

        Rating saved = ratingService
                .addRating(createTestRating());

        flushAndClear();

        assertEquals(4.2,
                ratingService.getAverageRating(), 0.0001);

        Rating updated = createTestRating();

        updated.setScore(5);

        assertTrue(ratingService
                .updateRating(saved.getRatingId(), updated)
                .isPresent());

        flushAndClear();

        assertEquals(4.6,
                ratingService.getAverageRating(), 0.0001);
    }

    // Test 27: Verify average after deletion
    @Test
    void testAverageAfterDeletion() {

        Rating saved = ratingService
                .addRating(createTestRating());

        flushAndClear();

        assertEquals(4.2,
                ratingService.getAverageRating(), 0.0001);

        assertTrue(ratingService
                .deleteRating(saved.getRatingId()));

        flushAndClear();

        assertEquals(4.5,
                ratingService.getAverageRating(), 0.0001);

        assertEquals(4L, ratingRepository.count());
    }

    // Test 28: Verify average when no ratings exist
    @Test
    void testAverageWithNoRatings() {

        // Temporary deletion inside test transaction
        ratingRepository.deleteAll();

        flushAndClear();

        assertEquals(0L, ratingRepository.count());

        assertEquals(0.0,
                ratingService.getAverageRating(), 0.0001);

        // Associated trips must remain unchanged
        assertEquals(5L, tripRepository.count());
    }
}
