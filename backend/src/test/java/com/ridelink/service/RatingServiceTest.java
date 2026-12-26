package com.ridelink.service;

import com.ridelink.entity.Rating;
import com.ridelink.entity.Trip;

import com.ridelink.repository.RatingRepository;
import com.ridelink.repository.TripRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RatingServiceTest {

    @Mock
    private RatingRepository ratingRepository;

    @Mock
    private TripRepository tripRepository;

    @InjectMocks
    private RatingService ratingService;

    private Rating rating;
    private Trip trip;

    @BeforeEach
    void setUp() {

        trip = new Trip();
        trip.setTripId(1);

        rating = new Rating();
        rating.setRatingId(1);
        rating.setTrip(trip);
        rating.setScore(5);
        rating.setComment("Excellent service");
        rating.setRatingDate(
                LocalDate.of(2026, 12, 20));
    }

    // Test 1: Retrieve all ratings
    @Test
    void testGetAllRatings() {

        when(ratingRepository.findAll())
                .thenReturn(List.of(rating));

        List<Rating> result =
                ratingService.getAllRatings();

        assertEquals(1, result.size());
        assertEquals(5, result.get(0).getScore());

        verify(ratingRepository).findAll();
    }

    // Test 2: Retrieve an existing rating
    @Test
    void testGetRatingByIdFound() {

        when(ratingRepository.findById(1))
                .thenReturn(Optional.of(rating));

        Optional<Rating> result =
                ratingService.getRatingById(1);

        assertTrue(result.isPresent());
        assertEquals(1, result.get().getRatingId());
    }

    // Test 3: Retrieve a nonexistent rating
    @Test
    void testGetRatingByIdNotFound() {

        when(ratingRepository.findById(99999))
                .thenReturn(Optional.empty());

        assertTrue(
                ratingService.getRatingById(99999)
                        .isEmpty());
    }

    // Test 4: Add a valid rating
    @Test
    void testAddRatingValid() {

        Trip reference = new Trip();
        reference.setTripId(1);
        rating.setTrip(reference);

        LocalDate originalDate = rating.getRatingDate();

        when(tripRepository.findById(1))
                .thenReturn(Optional.of(trip));

        when(ratingRepository.save(rating))
                .thenAnswer(invocation -> {

                    Rating saved = invocation.getArgument(0);

                    assertNull(saved.getRatingId());
                    assertSame(trip, saved.getTrip());

                    saved.setRatingId(10);
                    return saved;
                });

        Rating result = ratingService.addRating(rating);

        assertEquals(10, result.getRatingId());
        assertSame(trip, result.getTrip());
        assertEquals(5, result.getScore());
        assertEquals("Excellent service",
                result.getComment());
        assertEquals(originalDate,
                result.getRatingDate());

        verify(ratingRepository).save(rating);
    }

    // Test 5: Accept minimum rating score
    @Test
    void testAddRatingWithMinimumScore() {

        rating.setScore(1);

        when(tripRepository.findById(1))
                .thenReturn(Optional.of(trip));

        when(ratingRepository.save(rating))
                .thenReturn(rating);

        Rating result = ratingService.addRating(rating);

        assertEquals(1, result.getScore());

        verify(ratingRepository).save(rating);
    }

    // Test 6: Accept maximum rating score
    @Test
    void testAddRatingWithMaximumScore() {

        rating.setScore(5);

        when(tripRepository.findById(1))
                .thenReturn(Optional.of(trip));

        when(ratingRepository.save(rating))
                .thenReturn(rating);

        Rating result = ratingService.addRating(rating);

        assertEquals(5, result.getScore());

        verify(ratingRepository).save(rating);
    }

    // Test 7: Reject score below minimum
    @Test
    void testAddRatingWithLowScore() {

        rating.setScore(0);

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> ratingService.addRating(rating)
                );

        assertEquals("Rating score must be between 1 and 5",
                exception.getMessage());

        verifyNoInteractions(tripRepository);

        verify(ratingRepository, never())
                .save(any(Rating.class));
    }

    // Test 8: Reject score above maximum
    @Test
    void testAddRatingWithHighScore() {

        rating.setScore(6);

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> ratingService.addRating(rating)
                );

        assertEquals("Rating score must be between 1 and 5",
                exception.getMessage());

        verifyNoInteractions(tripRepository);

        verify(ratingRepository, never())
                .save(any(Rating.class));
    }

    // Test 9: Reject null score
    @Test
    void testAddRatingWithNullScore() {

        rating.setScore(null);

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> ratingService.addRating(rating)
                );

        assertEquals("Rating score must be between 1 and 5",
                exception.getMessage());

        verifyNoInteractions(tripRepository);

        verify(ratingRepository, never())
                .save(any(Rating.class));
    }

    // Test 10: Automatically assign rating date
    @Test
    void testAddRatingWithDefaultDate() {

        rating.setRatingDate(null);

        when(tripRepository.findById(1))
                .thenReturn(Optional.of(trip));

        when(ratingRepository.save(rating))
                .thenReturn(rating);

        LocalDate before = LocalDate.now();

        Rating result = ratingService.addRating(rating);

        LocalDate after = LocalDate.now();

        assertNotNull(result.getRatingDate());
        assertFalse(result.getRatingDate().isBefore(before));
        assertFalse(result.getRatingDate().isAfter(after));

        verify(ratingRepository).save(rating);
    }

    // Test 11: Add rating without a trip
    @Test
    void testAddRatingWithoutTrip() {

        rating.setTrip(null);

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> ratingService.addRating(rating)
                );

        assertEquals("Trip ID is required",
                exception.getMessage());

        verifyNoInteractions(tripRepository);

        verify(ratingRepository, never())
                .save(any(Rating.class));
    }

    // Test 12: Add rating without a trip ID
    @Test
    void testAddRatingWithoutTripId() {

        trip.setTripId(null);

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> ratingService.addRating(rating)
                );

        assertEquals("Trip ID is required",
                exception.getMessage());

        verifyNoInteractions(tripRepository);

        verify(ratingRepository, never())
                .save(any(Rating.class));
    }

    // Test 13: Add rating with nonexistent trip
    @Test
    void testAddRatingWithInvalidTrip() {

        trip.setTripId(99999);

        when(tripRepository.findById(99999))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> ratingService.addRating(rating)
                );

        assertEquals("Trip not found",
                exception.getMessage());

        verify(ratingRepository, never())
                .save(any(Rating.class));
    }

    // Test 14: Update an existing rating
    @Test
    void testUpdateRatingFound() {

        Trip newTrip = new Trip();
        newTrip.setTripId(2);

        Rating updatedRating = new Rating();

        updatedRating.setTrip(newTrip);
        updatedRating.setScore(4);
        updatedRating.setComment("Good experience");
        updatedRating.setRatingDate(
                LocalDate.of(2026, 12, 25));

        when(ratingRepository.findById(1))
                .thenReturn(Optional.of(rating));

        when(tripRepository.findById(2))
                .thenReturn(Optional.of(newTrip));

        when(ratingRepository.save(rating))
                .thenReturn(rating);

        Optional<Rating> result =
                ratingService.updateRating(1, updatedRating);

        assertTrue(result.isPresent());

        Rating saved = result.get();

        assertEquals(1, saved.getRatingId());
        assertSame(newTrip, saved.getTrip());
        assertEquals(4, saved.getScore());
        assertEquals("Good experience",
                saved.getComment());
        assertEquals(updatedRating.getRatingDate(),
                saved.getRatingDate());

        verify(ratingRepository).save(rating);
    }

    // Test 15: Update a nonexistent rating
    @Test
    void testUpdateRatingNotFound() {

        when(ratingRepository.findById(99999))
                .thenReturn(Optional.empty());

        assertTrue(
                ratingService.updateRating(99999, rating)
                        .isEmpty());

        verifyNoInteractions(tripRepository);

        verify(ratingRepository, never())
                .save(any(Rating.class));
    }

    // Test 16: Update with score below minimum
    @Test
    void testUpdateRatingWithLowScore() {

        Rating updatedRating = new Rating();
        updatedRating.setScore(0);

        when(ratingRepository.findById(1))
                .thenReturn(Optional.of(rating));

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> ratingService.updateRating(
                                1, updatedRating)
                );

        assertEquals("Rating score must be between 1 and 5",
                exception.getMessage());

        assertEquals(5, rating.getScore());

        verifyNoInteractions(tripRepository);

        verify(ratingRepository, never())
                .save(any(Rating.class));
    }

    // Test 17: Update with score above maximum
    @Test
    void testUpdateRatingWithHighScore() {

        Rating updatedRating = new Rating();
        updatedRating.setScore(6);

        when(ratingRepository.findById(1))
                .thenReturn(Optional.of(rating));

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> ratingService.updateRating(
                                1, updatedRating)
                );

        assertEquals("Rating score must be between 1 and 5",
                exception.getMessage());

        assertEquals(5, rating.getScore());

        verifyNoInteractions(tripRepository);

        verify(ratingRepository, never())
                .save(any(Rating.class));
    }

    // Test 18: Update with null score
    @Test
    void testUpdateRatingWithNullScore() {

        Rating updatedRating = new Rating();

        when(ratingRepository.findById(1))
                .thenReturn(Optional.of(rating));

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> ratingService.updateRating(
                                1, updatedRating)
                );

        assertEquals("Rating score must be between 1 and 5",
                exception.getMessage());

        verifyNoInteractions(tripRepository);

        verify(ratingRepository, never())
                .save(any(Rating.class));
    }

    // Test 19: Update with nonexistent trip
    @Test
    void testUpdateRatingWithInvalidTrip() {

        Trip invalidTrip = new Trip();
        invalidTrip.setTripId(99999);

        Rating updatedRating = new Rating();
        updatedRating.setTrip(invalidTrip);
        updatedRating.setScore(4);

        when(ratingRepository.findById(1))
                .thenReturn(Optional.of(rating));

        when(tripRepository.findById(99999))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> ratingService.updateRating(
                                1, updatedRating)
                );

        assertEquals("Trip not found",
                exception.getMessage());

        assertSame(trip, rating.getTrip());

        verify(ratingRepository, never())
                .save(any(Rating.class));
    }

    // Test 20: Delete an existing rating
    @Test
    void testDeleteRatingFound() {

        when(ratingRepository.existsById(1))
                .thenReturn(true);

        assertTrue(ratingService.deleteRating(1));

        verify(ratingRepository).deleteById(1);
    }

    // Test 21: Delete a nonexistent rating
    @Test
    void testDeleteRatingNotFound() {

        when(ratingRepository.existsById(99999))
                .thenReturn(false);

        assertFalse(ratingService.deleteRating(99999));

        verify(ratingRepository, never())
                .deleteById(anyInt());
    }

    // Test 22: Count all ratings
    @Test
    void testCountRatings() {

        when(ratingRepository.count())
                .thenReturn(4L);

        assertEquals(4L, ratingService.countRatings());

        verify(ratingRepository).count();
    }

    // Test 23: Calculate average rating
    @Test
    void testGetAverageRating() {

        Rating secondRating = new Rating();
        secondRating.setScore(4);

        Rating thirdRating = new Rating();
        thirdRating.setScore(5);

        Rating fourthRating = new Rating();
        fourthRating.setScore(4);

        when(ratingRepository.findAll())
                .thenReturn(List.of(
                        rating,
                        secondRating,
                        thirdRating,
                        fourthRating
                ));

        double result = ratingService.getAverageRating();

        assertEquals(4.5, result, 0.0001);

        verify(ratingRepository).findAll();
    }

    // Test 24: Calculate average with no ratings
    @Test
    void testGetAverageRatingEmpty() {

        when(ratingRepository.findAll())
                .thenReturn(List.of());

        assertEquals(0.0,
                ratingService.getAverageRating(),
                0.0001);
    }
}
