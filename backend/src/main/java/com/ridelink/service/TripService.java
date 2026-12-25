package com.ridelink.service;

import com.ridelink.entity.Trip;
import com.ridelink.entity.Rider;
import com.ridelink.entity.Driver;
import com.ridelink.repository.TripRepository;
import com.ridelink.repository.RiderRepository;
import com.ridelink.repository.DriverRepository;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class TripService {

    private final TripRepository tripRepository;
    private final RiderRepository riderRepository;
    private final DriverRepository driverRepository;

    public TripService(TripRepository tripRepository,
                       RiderRepository riderRepository,
                       DriverRepository driverRepository) {
        this.tripRepository = tripRepository;
        this.riderRepository = riderRepository;
        this.driverRepository = driverRepository;
    }

    // Get all trips
    public List<Trip> getAllTrips() {
        return tripRepository.findAll();
    }

    // Get trip by ID
    public Optional<Trip> getTripById(Integer id) {
        return tripRepository.findById(id);
    }

    // Book a new trip
    public Trip addTrip(Trip trip) {

        trip.setTripId(null);
        trip.setRider(findRider(trip));
        trip.setDriver(findDriver(trip));

        if (trip.getTripDate() == null) {
            trip.setTripDate(LocalDateTime.now());
        }

        if (trip.getTripStatus() == null) {
            trip.setTripStatus("Pending");
        }

        return tripRepository.save(trip);
    }

    // Update an existing trip
    public Optional<Trip> updateTrip(Integer id, Trip trip) {
        return tripRepository.findById(id).map(existingTrip -> {

            existingTrip.setRider(findRider(trip));
            existingTrip.setDriver(findDriver(trip));
            existingTrip.setPickupLocation(trip.getPickupLocation());
            existingTrip.setDestination(trip.getDestination());
            existingTrip.setTripDate(trip.getTripDate());
            existingTrip.setTripType(trip.getTripType());
            existingTrip.setFare(trip.getFare());
            existingTrip.setTripStatus(trip.getTripStatus());

            return tripRepository.save(existingTrip);
        });
    }

    // Delete a trip
    public boolean deleteTrip(Integer id) {
        if (tripRepository.existsById(id)) {
            tripRepository.deleteById(id);
            return true;
        }
        return false;
    }

    // Count all trips
    public long countTrips() {
        return tripRepository.count();
    }

    // Verify that the rider exists
    private Rider findRider(Trip trip) {
        if (trip.getRider() == null ||
                trip.getRider().getRiderId() == null) {
            throw new IllegalArgumentException("Rider ID is required");
        }

        return riderRepository.findById(
                trip.getRider().getRiderId()
        ).orElseThrow(() ->
                new IllegalArgumentException("Rider not found"));
    }

    // Verify the assigned driver, if available
    private Driver findDriver(Trip trip) {
        if (trip.getDriver() == null) {
            return null;
        }

        if (trip.getDriver().getDriverId() == null) {
            throw new IllegalArgumentException("Driver ID is required");
        }

        return driverRepository.findById(
                trip.getDriver().getDriverId()
        ).orElseThrow(() ->
                new IllegalArgumentException("Driver not found"));
    }
}
