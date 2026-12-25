package com.ridelink.service;

import com.ridelink.entity.Rating;
import com.ridelink.entity.Trip;
import com.ridelink.repository.RatingRepository;
import com.ridelink.repository.TripRepository;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class RatingService {

    private final RatingRepository ratingRepository;
    private final TripRepository tripRepository;

    public RatingService(RatingRepository ratingRepository,
                         TripRepository tripRepository) {
        this.ratingRepository = ratingRepository;
        this.tripRepository = tripRepository;
    }

    // Get all ratings
    public List<Rating> getAllRatings() {
        return ratingRepository.findAll();
    }

    // Get rating by ID
    public Optional<Rating> getRatingById(Integer id) {
        return ratingRepository.findById(id);
    }

    // Add a new rating
    public Rating addRating(Rating rating) {

        validateScore(rating);

        rating.setRatingId(null);
        rating.setTrip(findTrip(rating));

        if (rating.getRatingDate() == null) {
            rating.setRatingDate(LocalDate.now());
        }

        return ratingRepository.save(rating);
    }

    // Update an existing rating
    public Optional<Rating> updateRating(Integer id, Rating rating) {
        return ratingRepository.findById(id).map(existingRating -> {

            validateScore(rating);

            existingRating.setTrip(findTrip(rating));
            existingRating.setScore(rating.getScore());
            existingRating.setComment(rating.getComment());
            existingRating.setRatingDate(rating.getRatingDate());

            return ratingRepository.save(existingRating);
        });
    }

    // Delete a rating
    public boolean deleteRating(Integer id) {
        if (ratingRepository.existsById(id)) {
            ratingRepository.deleteById(id);
            return true;
        }
        return false;
    }

    // Count all ratings
    public long countRatings() {
        return ratingRepository.count();
    }

    // Calculate average rating
    public double getAverageRating() {
        return ratingRepository.findAll()
                .stream()
                .mapToInt(Rating::getScore)
                .average()
                .orElse(0.0);
    }

    // Verify that the trip exists
    private Trip findTrip(Rating rating) {
        if (rating.getTrip() == null ||
                rating.getTrip().getTripId() == null) {
            throw new IllegalArgumentException("Trip ID is required");
        }

        return tripRepository.findById(
                rating.getTrip().getTripId()
        ).orElseThrow(() ->
                new IllegalArgumentException("Trip not found"));
    }

    // Validate rating score
    private void validateScore(Rating rating) {
        if (rating.getScore() == null ||
                rating.getScore() < 1 ||
                rating.getScore() > 5) {
            throw new IllegalArgumentException(
                    "Rating score must be between 1 and 5");
        }
    }
}