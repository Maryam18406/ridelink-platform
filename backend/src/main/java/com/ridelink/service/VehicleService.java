package com.ridelink.service;

import com.ridelink.entity.Vehicle;
import com.ridelink.entity.Driver;
import com.ridelink.repository.VehicleRepository;
import com.ridelink.repository.DriverRepository;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

@Service
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final DriverRepository driverRepository;

    public VehicleService(VehicleRepository vehicleRepository,
                          DriverRepository driverRepository) {
        this.vehicleRepository = vehicleRepository;
        this.driverRepository = driverRepository;
    }

    // Get all vehicles
    public List<Vehicle> getAllVehicles() {
        return vehicleRepository.findAll();
    }

    // Get vehicle by ID
    public Optional<Vehicle> getVehicleById(Integer id) {
        return vehicleRepository.findById(id);
    }

    // Add a new vehicle
    public Vehicle addVehicle(Vehicle vehicle) {
        Driver driver = findDriver(vehicle);

        vehicle.setVehicleId(null);
        vehicle.setDriver(driver);

        return vehicleRepository.save(vehicle);
    }

    // Update an existing vehicle
    public Optional<Vehicle> updateVehicle(Integer id, Vehicle vehicle) {
        return vehicleRepository.findById(id).map(existingVehicle -> {

            existingVehicle.setDriver(findDriver(vehicle));
            existingVehicle.setPlateNo(vehicle.getPlateNo());
            existingVehicle.setColor(vehicle.getColor());
            existingVehicle.setModel(vehicle.getModel());
            existingVehicle.setVehicleType(vehicle.getVehicleType());

            return vehicleRepository.save(existingVehicle);
        });
    }

    // Delete a vehicle
    public boolean deleteVehicle(Integer id) {
        if (vehicleRepository.existsById(id)) {
            vehicleRepository.deleteById(id);
            return true;
        }
        return false;
    }

    // Count all vehicles
    public long countVehicles() {
        return vehicleRepository.count();
    }

    // Verify that the assigned driver exists
    private Driver findDriver(Vehicle vehicle) {
        if (vehicle.getDriver() == null ||
                vehicle.getDriver().getDriverId() == null) {
            throw new IllegalArgumentException("Driver ID is required");
        }

        return driverRepository.findById(
                vehicle.getDriver().getDriverId()
        ).orElseThrow(() ->
                new IllegalArgumentException("Driver not found"));
    }
}
