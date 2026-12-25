package com.ridelink.controller;

import com.ridelink.entity.Driver;
import com.ridelink.service.DriverService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/drivers")
public class DriverController {

    private final DriverService driverService;

    public DriverController(DriverService driverService) {
        this.driverService = driverService;
    }

    // Get all drivers
    @GetMapping
    public List<Driver> getAllDrivers() {
        return driverService.getAllDrivers();
    }

    // Get driver by ID
    @GetMapping("/{id}")
    public ResponseEntity<Driver> getDriverById(
            @PathVariable Integer id) {

        return driverService.getDriverById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // Add a new driver
    @PostMapping
    public ResponseEntity<Driver> addDriver(
            @Valid @RequestBody Driver driver) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(driverService.addDriver(driver));
    }

    // Update an existing driver
    @PutMapping("/{id}")
    public ResponseEntity<Driver> updateDriver(
            @PathVariable Integer id,
            @Valid @RequestBody Driver driver) {

        return driverService.updateDriver(id, driver)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // Delete a driver
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDriver(
            @PathVariable Integer id) {

        if (driverService.deleteDriver(id)) {
            return ResponseEntity.noContent().build();
        }

        return ResponseEntity.notFound().build();
    }

    // Count all drivers
    @GetMapping("/count")
    public long countDrivers() {
        return driverService.countDrivers();
    }
}
