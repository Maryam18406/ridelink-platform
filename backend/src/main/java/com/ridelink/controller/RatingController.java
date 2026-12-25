package com.ridelink.controller;

import com.ridelink.entity.Rating;
import com.ridelink.service.RatingService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/ratings")
public class RatingController {

    private final RatingService ratingService;

    public RatingController(RatingService ratingService) {
        this.ratingService = ratingService;
    }

    // Get all ratings
    @GetMapping
    public List<Rating> getAllRatings() {
        return ratingService.getAllRatings();
    }

    // Get rating by ID
    @GetMapping("/{id}")
    public ResponseEntity<Rating> getRatingById(
            @PathVariable Integer id) {

        return ratingService.getRatingById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // Add a new rating
    @PostMapping
    public ResponseEntity<Rating> addRating(
            @Valid @RequestBody Rating rating) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ratingService.addRating(rating));
    }

    // Update an existing rating
    @PutMapping("/{id}")
    public ResponseEntity<Rating> updateRating(
            @PathVariable Integer id,
            @Valid @RequestBody Rating rating) {

        return ratingService.updateRating(id, rating)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // Delete a rating
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRating(
            @PathVariable Integer id) {

        if (ratingService.deleteRating(id)) {
            return ResponseEntity.noContent().build();
        }

        return ResponseEntity.notFound().build();
    }

    // Count all ratings
    @GetMapping("/count")
    public long countRatings() {
        return ratingService.countRatings();
    }

    // Calculate average rating
    @GetMapping("/average")
    public double getAverageRating() {
        return ratingService.getAverageRating();
    }
}
