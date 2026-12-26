package com.ridelink.service;

import com.ridelink.entity.Driver;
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
class DriverServiceTest {

    @Mock
    private DriverRepository driverRepository;

    @InjectMocks
    private DriverService driverService;

    private Driver driver;

    @BeforeEach
    void setUp() {
        driver = new Driver();
        driver.setDriverId(1);
        driver.setFirstName("Mohamed");
        driver.setLastName("Ibrahim");
        driver.setPhoneNo("01111111111");
        driver.setEmail("mohamed@gmail.com");
        driver.setAvailability("Online");
        driver.setLicenseNo("LIC001");
    }

    // Test 1: Retrieve all drivers
    @Test
    void testGetAllDrivers() {

        when(driverRepository.findAll())
                .thenReturn(List.of(driver));

        List<Driver> result = driverService.getAllDrivers();

        assertEquals(1, result.size());
        assertEquals("Mohamed", result.get(0).getFirstName());

        verify(driverRepository).findAll();
    }

    // Test 2: Retrieve an existing driver
    @Test
    void testGetDriverByIdFound() {

        when(driverRepository.findById(1))
                .thenReturn(Optional.of(driver));

        Optional<Driver> result =
                driverService.getDriverById(1);

        assertTrue(result.isPresent());
        assertEquals(1, result.get().getDriverId());
    }

    // Test 3: Retrieve a nonexistent driver
    @Test
    void testGetDriverByIdNotFound() {

        when(driverRepository.findById(99999))
                .thenReturn(Optional.empty());

        Optional<Driver> result =
                driverService.getDriverById(99999);

        assertTrue(result.isEmpty());
    }

    // Test 4: Add a new driver
    @Test
    void testAddDriver() {

        when(driverRepository.save(any(Driver.class)))
                .thenAnswer(invocation -> {
                    Driver saved = invocation.getArgument(0);

                    assertNull(saved.getDriverId());

                    saved.setDriverId(10);
                    return saved;
                });

        Driver result = driverService.addDriver(driver);

        assertEquals(10, result.getDriverId());
        assertEquals("Mohamed", result.getFirstName());
        assertEquals("Online", result.getAvailability());
        assertEquals("LIC001", result.getLicenseNo());

        verify(driverRepository).save(driver);
    }

    // Test 5: Update an existing driver
    @Test
    void testUpdateDriverFound() {

        Driver updatedDriver = new Driver();

        updatedDriver.setFirstName("Updated");
        updatedDriver.setLastName("Driver");
        updatedDriver.setPhoneNo("01199999999");
        updatedDriver.setEmail("updated@example.com");
        updatedDriver.setAvailability("Offline");
        updatedDriver.setLicenseNo("LIC999");

        when(driverRepository.findById(1))
                .thenReturn(Optional.of(driver));

        when(driverRepository.save(driver))
                .thenReturn(driver);

        Optional<Driver> result =
                driverService.updateDriver(1, updatedDriver);

        assertTrue(result.isPresent());
        assertEquals(1, result.get().getDriverId());
        assertEquals("Updated", result.get().getFirstName());
        assertEquals("Driver", result.get().getLastName());
        assertEquals("01199999999", result.get().getPhoneNo());
        assertEquals("updated@example.com",
                result.get().getEmail());
        assertEquals("Offline",
                result.get().getAvailability());
        assertEquals("LIC999",
                result.get().getLicenseNo());

        verify(driverRepository).save(driver);
    }

    // Test 6: Update a nonexistent driver
    @Test
    void testUpdateDriverNotFound() {

        when(driverRepository.findById(99999))
                .thenReturn(Optional.empty());

        Optional<Driver> result =
                driverService.updateDriver(99999, driver);

        assertTrue(result.isEmpty());

        verify(driverRepository, never())
                .save(any(Driver.class));
    }

    // Test 7: Delete an existing driver
    @Test
    void testDeleteDriverFound() {

        when(driverRepository.existsById(1))
                .thenReturn(true);

        boolean result = driverService.deleteDriver(1);

        assertTrue(result);

        verify(driverRepository).deleteById(1);
    }

    // Test 8: Delete a nonexistent driver
    @Test
    void testDeleteDriverNotFound() {

        when(driverRepository.existsById(99999))
                .thenReturn(false);

        boolean result =
                driverService.deleteDriver(99999);

        assertFalse(result);

        verify(driverRepository, never())
                .deleteById(anyInt());
    }

    // Test 9: Count all drivers
    @Test
    void testCountDrivers() {

        when(driverRepository.count())
                .thenReturn(3L);

        long result = driverService.countDrivers();

        assertEquals(3L, result);

        verify(driverRepository).count();
    }
}
