package com.ridelink.service;

import com.ridelink.entity.Driver;
import com.ridelink.repository.DriverRepository;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

@Service
public class DriverService {

    private final DriverRepository driverRepository;

    public DriverService(DriverRepository driverRepository) {
        this.driverRepository = driverRepository;
    }

    // Get all drivers
    public List<Driver> getAllDrivers() {
        return driverRepository.findAll();
    }

    // Get driver by ID
    public Optional<Driver> getDriverById(Integer id) {
        return driverRepository.findById(id);
    }

    // Add a new driver
    public Driver addDriver(Driver driver) {
        driver.setDriverId(null);
        return driverRepository.save(driver);
    }

    // Update an existing driver
    public Optional<Driver> updateDriver(Integer id, Driver driver) {
        return driverRepository.findById(id).map(existingDriver -> {

            existingDriver.setFirstName(driver.getFirstName());
            existingDriver.setLastName(driver.getLastName());
            existingDriver.setPhoneNo(driver.getPhoneNo());
            existingDriver.setEmail(driver.getEmail());
            existingDriver.setAvailability(driver.getAvailability());
            existingDriver.setLicenseNo(driver.getLicenseNo());

            return driverRepository.save(existingDriver);
        });
    }

    // Delete a driver
    public boolean deleteDriver(Integer id) {
        if (driverRepository.existsById(id)) {
            driverRepository.deleteById(id);
            return true;
        }
        return false;
    }

    // Count all drivers
    public long countDrivers() {
        return driverRepository.count();
    }
}
