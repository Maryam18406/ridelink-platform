package com.ridelink.controller;

import com.ridelink.entity.Rider;
import com.ridelink.service.RiderService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/riders")
public class RiderController {

    private final RiderService riderService;

    public RiderController(RiderService riderService) {
        this.riderService = riderService;
    }

    // Get all riders
    @GetMapping
    public List<Rider> getAllRiders() {
        return riderService.getAllRiders();
    }

    // Get rider by ID
    @GetMapping("/{id}")
    public ResponseEntity<Rider> getRiderById(
            @PathVariable Integer id) {

        return riderService.getRiderById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // Add a new rider
    @PostMapping
    public ResponseEntity<Rider> addRider(
            @Valid @RequestBody Rider rider) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(riderService.addRider(rider));
    }

    // Update an existing rider
    @PutMapping("/{id}")
    public ResponseEntity<Rider> updateRider(
            @PathVariable Integer id,
            @Valid @RequestBody Rider rider) {

        return riderService.updateRider(id, rider)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // Delete a rider
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRider(
            @PathVariable Integer id) {

        if (riderService.deleteRider(id)) {
            return ResponseEntity.noContent().build();
        }

        return ResponseEntity.notFound().build();
    }

    // Count all riders
    @GetMapping("/count")
    public long countRiders() {
        return riderService.countRiders();
    }
}
