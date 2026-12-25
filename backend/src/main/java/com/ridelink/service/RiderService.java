package com.ridelink.service;

import com.ridelink.entity.Rider;
import com.ridelink.repository.RiderRepository;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

@Service
public class RiderService {

    private final RiderRepository riderRepository;

    public RiderService(RiderRepository riderRepository) {
        this.riderRepository = riderRepository;
    }

    // Get all riders
    public List<Rider> getAllRiders() {
        return riderRepository.findAll();
    }

    // Get rider by ID
    public Optional<Rider> getRiderById(Integer id) {
        return riderRepository.findById(id);
    }

    // Add a new rider
    public Rider addRider(Rider rider) {
        rider.setRiderId(null);
        return riderRepository.save(rider);
    }

    // Update an existing rider
    public Optional<Rider> updateRider(Integer id, Rider rider) {
        return riderRepository.findById(id).map(existingRider -> {

            existingRider.setFirstName(rider.getFirstName());
            existingRider.setLastName(rider.getLastName());
            existingRider.setPhoneNo(rider.getPhoneNo());
            existingRider.setEmail(rider.getEmail());

            return riderRepository.save(existingRider);
        });
    }

    // Delete a rider
    public boolean deleteRider(Integer id) {
        if (riderRepository.existsById(id)) {
            riderRepository.deleteById(id);
            return true;
        }
        return false;
    }

    // Count all riders
    public long countRiders() {
        return riderRepository.count();
    }
}
