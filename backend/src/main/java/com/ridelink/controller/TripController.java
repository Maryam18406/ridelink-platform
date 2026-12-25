package com.ridelink.controller;

import com.ridelink.entity.Trip;
import com.ridelink.service.TripService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/trips")
public class TripController {

    private final TripService tripService;

    public TripController(TripService tripService) {
        this.tripService = tripService;
    }

    // Get all trips
    @GetMapping
    public List<Trip> getAllTrips() {
        return tripService.getAllTrips();
    }

    // Get trip by ID
    @GetMapping("/{id}")
    public ResponseEntity<Trip> getTripById(
            @PathVariable Integer id) {

        return tripService.getTripById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // Book a new trip
    @PostMapping
    public ResponseEntity<Trip> addTrip(
            @Valid @RequestBody Trip trip) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(tripService.addTrip(trip));
    }

    // Update an existing trip
    @PutMapping("/{id}")
    public ResponseEntity<Trip> updateTrip(
            @PathVariable Integer id,
            @Valid @RequestBody Trip trip) {

        return tripService.updateTrip(id, trip)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // Delete a trip
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTrip(
            @PathVariable Integer id) {

        if (tripService.deleteTrip(id)) {
            return ResponseEntity.noContent().build();
        }

        return ResponseEntity.notFound().build();
    }

    // Count all trips
    @GetMapping("/count")
    public long countTrips() {
        return tripService.countTrips();
    }
}
