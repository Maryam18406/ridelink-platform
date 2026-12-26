package com.ridelink.service;

import com.ridelink.entity.Vehicle;
import com.ridelink.entity.Driver;
import com.ridelink.repository.VehicleRepository;
import com.ridelink.repository.DriverRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VehicleServiceTest {

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private DriverRepository driverRepository;

    @InjectMocks
    private VehicleService vehicleService;

    private Vehicle vehicle;
    private Driver driver;

    @BeforeEach
    void setUp() {

        driver = new Driver();
        driver.setDriverId(1);
        driver.setFirstName("Mohamed");

        vehicle = new Vehicle();
        vehicle.setVehicleId(1);
        vehicle.setDriver(driver);
        vehicle.setPlateNo("ABC123");
        vehicle.setColor("Black");
        vehicle.setModel("Toyota Corolla");
        vehicle.setVehicleType("Car");
    }

    // Test 1: Retrieve all vehicles
    @Test
    void testGetAllVehicles() {

        when(vehicleRepository.findAll())
                .thenReturn(List.of(vehicle));

        List<Vehicle> result =
                vehicleService.getAllVehicles();

        assertEquals(1, result.size());
        assertEquals("ABC123", result.get(0).getPlateNo());

        verify(vehicleRepository).findAll();
    }

    // Test 2: Retrieve an existing vehicle
    @Test
    void testGetVehicleByIdFound() {

        when(vehicleRepository.findById(1))
                .thenReturn(Optional.of(vehicle));

        Optional<Vehicle> result =
                vehicleService.getVehicleById(1);

        assertTrue(result.isPresent());
        assertEquals(1, result.get().getVehicleId());
    }

    // Test 3: Retrieve a nonexistent vehicle
    @Test
    void testGetVehicleByIdNotFound() {

        when(vehicleRepository.findById(99999))
                .thenReturn(Optional.empty());

        Optional<Vehicle> result =
                vehicleService.getVehicleById(99999);

        assertTrue(result.isEmpty());
    }

    // Test 4: Add a vehicle with a valid driver
    @Test
    void testAddVehicleWithValidDriver() {

        Driver reference = new Driver();
        reference.setDriverId(1);
        vehicle.setDriver(reference);

        when(driverRepository.findById(1))
                .thenReturn(Optional.of(driver));

        when(vehicleRepository.save(vehicle))
                .thenAnswer(invocation -> {

                    Vehicle saved = invocation.getArgument(0);

                    assertNull(saved.getVehicleId());
                    assertSame(driver, saved.getDriver());

                    saved.setVehicleId(10);
                    return saved;
                });

        Vehicle result = vehicleService.addVehicle(vehicle);

        assertEquals(10, result.getVehicleId());
        assertEquals("ABC123", result.getPlateNo());
        assertSame(driver, result.getDriver());

        verify(driverRepository).findById(1);
        verify(vehicleRepository).save(vehicle);
    }

    // Test 5: Add a vehicle without a driver
    @Test
    void testAddVehicleWithoutDriver() {

        vehicle.setDriver(null);

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> vehicleService.addVehicle(vehicle)
                );

        assertEquals("Driver ID is required",
                exception.getMessage());

        verifyNoInteractions(driverRepository);

        verify(vehicleRepository, never())
                .save(any(Vehicle.class));
    }

    // Test 6: Add a vehicle without a driver ID
    @Test
    void testAddVehicleWithoutDriverId() {

        driver.setDriverId(null);

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> vehicleService.addVehicle(vehicle)
                );

        assertEquals("Driver ID is required",
                exception.getMessage());

        verifyNoInteractions(driverRepository);

        verify(vehicleRepository, never())
                .save(any(Vehicle.class));
    }

    // Test 7: Add a vehicle with a nonexistent driver
    @Test
    void testAddVehicleWithInvalidDriver() {

        driver.setDriverId(99999);

        when(driverRepository.findById(99999))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> vehicleService.addVehicle(vehicle)
                );

        assertEquals("Driver not found",
                exception.getMessage());

        verify(vehicleRepository, never())
                .save(any(Vehicle.class));
    }

    // Test 8: Update an existing vehicle
    @Test
    void testUpdateVehicleFound() {

        Driver newDriver = new Driver();
        newDriver.setDriverId(2);

        Driver reference = new Driver();
        reference.setDriverId(2);

        Vehicle updatedVehicle = new Vehicle();
        updatedVehicle.setDriver(reference);
        updatedVehicle.setPlateNo("XYZ999");
        updatedVehicle.setColor("White");
        updatedVehicle.setModel("Hyundai Elantra");
        updatedVehicle.setVehicleType("Car");

        when(vehicleRepository.findById(1))
                .thenReturn(Optional.of(vehicle));

        when(driverRepository.findById(2))
                .thenReturn(Optional.of(newDriver));

        when(vehicleRepository.save(vehicle))
                .thenReturn(vehicle);

        Optional<Vehicle> result =
                vehicleService.updateVehicle(1, updatedVehicle);

        assertTrue(result.isPresent());
        assertEquals(1, result.get().getVehicleId());
        assertSame(newDriver, result.get().getDriver());
        assertEquals("XYZ999", result.get().getPlateNo());
        assertEquals("White", result.get().getColor());
        assertEquals("Hyundai Elantra", result.get().getModel());
        assertEquals("Car", result.get().getVehicleType());

        verify(vehicleRepository).save(vehicle);
    }

    // Test 9: Update a nonexistent vehicle
    @Test
    void testUpdateVehicleNotFound() {

        when(vehicleRepository.findById(99999))
                .thenReturn(Optional.empty());

        Optional<Vehicle> result =
                vehicleService.updateVehicle(99999, vehicle);

        assertTrue(result.isEmpty());

        verifyNoInteractions(driverRepository);

        verify(vehicleRepository, never())
                .save(any(Vehicle.class));
    }

    // Test 10: Update a vehicle with an invalid driver
    @Test
    void testUpdateVehicleWithInvalidDriver() {

        Driver invalidDriver = new Driver();
        invalidDriver.setDriverId(99999);

        Vehicle updatedVehicle = new Vehicle();
        updatedVehicle.setDriver(invalidDriver);

        when(vehicleRepository.findById(1))
                .thenReturn(Optional.of(vehicle));

        when(driverRepository.findById(99999))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> vehicleService.updateVehicle(
                                1, updatedVehicle)
                );

        assertEquals("Driver not found",
                exception.getMessage());

        assertSame(driver, vehicle.getDriver());

        verify(vehicleRepository, never())
                .save(any(Vehicle.class));
    }

    // Test 11: Update a vehicle without a driver
    @Test
    void testUpdateVehicleWithoutDriver() {

        Vehicle updatedVehicle = new Vehicle();

        when(vehicleRepository.findById(1))
                .thenReturn(Optional.of(vehicle));

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> vehicleService.updateVehicle(
                                1, updatedVehicle)
                );

        assertEquals("Driver ID is required",
                exception.getMessage());

        verifyNoInteractions(driverRepository);

        verify(vehicleRepository, never())
                .save(any(Vehicle.class));
    }

    // Test 12: Delete an existing vehicle
    @Test
    void testDeleteVehicleFound() {

        when(vehicleRepository.existsById(1))
                .thenReturn(true);

        boolean result = vehicleService.deleteVehicle(1);

        assertTrue(result);

        verify(vehicleRepository).deleteById(1);
    }

    // Test 13: Delete a nonexistent vehicle
    @Test
    void testDeleteVehicleNotFound() {

        when(vehicleRepository.existsById(99999))
                .thenReturn(false);

        boolean result =
                vehicleService.deleteVehicle(99999);

        assertFalse(result);

        verify(vehicleRepository, never())
                .deleteById(anyInt());
    }

    // Test 14: Count all vehicles
    @Test
    void testCountVehicles() {

        when(vehicleRepository.count())
                .thenReturn(3L);

        long result = vehicleService.countVehicles();

        assertEquals(3L, result);

        verify(vehicleRepository).count();
    }
}
