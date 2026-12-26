package com.ridelink.service;

import com.ridelink.entity.Trip;
import com.ridelink.entity.Rider;
import com.ridelink.entity.Driver;

import com.ridelink.repository.TripRepository;
import com.ridelink.repository.RiderRepository;
import com.ridelink.repository.DriverRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TripServiceTest {

    @Mock
    private TripRepository tripRepository;

    @Mock
    private RiderRepository riderRepository;

    @Mock
    private DriverRepository driverRepository;

    @InjectMocks
    private TripService tripService;

    private Trip trip;
    private Rider rider;
    private Driver driver;

    @BeforeEach
    void setUp() {

        rider = new Rider();
        rider.setRiderId(1);

        driver = new Driver();
        driver.setDriverId(1);

        trip = new Trip();
        trip.setTripId(1);
        trip.setRider(rider);
        trip.setDriver(driver);
        trip.setPickupLocation("Giza");
        trip.setDestination("Cairo");
        trip.setTripDate(
                LocalDateTime.of(2026, 12, 20, 10, 0));
        trip.setTripType("Ride");
        trip.setFare(new BigDecimal("150.00"));
        trip.setTripStatus("Completed");
    }

    // Test 1: Retrieve all trips
    @Test
    void testGetAllTrips() {

        when(tripRepository.findAll())
                .thenReturn(List.of(trip));

        List<Trip> result = tripService.getAllTrips();

        assertEquals(1, result.size());
        assertEquals("Giza",
                result.get(0).getPickupLocation());

        verify(tripRepository).findAll();
    }

    // Test 2: Retrieve an existing trip
    @Test
    void testGetTripByIdFound() {

        when(tripRepository.findById(1))
                .thenReturn(Optional.of(trip));

        Optional<Trip> result =
                tripService.getTripById(1);

        assertTrue(result.isPresent());
        assertEquals(1, result.get().getTripId());
    }

    // Test 3: Retrieve a nonexistent trip
    @Test
    void testGetTripByIdNotFound() {

        when(tripRepository.findById(99999))
                .thenReturn(Optional.empty());

        assertTrue(
                tripService.getTripById(99999).isEmpty());
    }

    // Test 4: Book a trip with valid rider and driver
    @Test
    void testAddTripWithValidRiderAndDriver() {

        Rider riderReference = new Rider();
        riderReference.setRiderId(1);

        Driver driverReference = new Driver();
        driverReference.setDriverId(1);

        trip.setRider(riderReference);
        trip.setDriver(driverReference);

        LocalDateTime originalDate = trip.getTripDate();

        when(riderRepository.findById(1))
                .thenReturn(Optional.of(rider));

        when(driverRepository.findById(1))
                .thenReturn(Optional.of(driver));

        when(tripRepository.save(trip))
                .thenAnswer(invocation -> {

                    Trip saved = invocation.getArgument(0);

                    assertNull(saved.getTripId());
                    assertSame(rider, saved.getRider());
                    assertSame(driver, saved.getDriver());

                    saved.setTripId(10);
                    return saved;
                });

        Trip result = tripService.addTrip(trip);

        assertEquals(10, result.getTripId());
        assertSame(rider, result.getRider());
        assertSame(driver, result.getDriver());
        assertEquals(originalDate, result.getTripDate());
        assertEquals("Completed", result.getTripStatus());

        verify(tripRepository).save(trip);
    }

    // Test 5: Book a trip without an assigned driver
    @Test
    void testAddTripWithoutDriver() {

        trip.setDriver(null);
        trip.setTripStatus("Pending");

        when(riderRepository.findById(1))
                .thenReturn(Optional.of(rider));

        when(tripRepository.save(trip))
                .thenReturn(trip);

        Trip result = tripService.addTrip(trip);

        assertNull(result.getDriver());
        assertEquals("Pending", result.getTripStatus());

        verifyNoInteractions(driverRepository);
        verify(tripRepository).save(trip);
    }

    // Test 6: Automatically assign trip date
    @Test
    void testAddTripWithDefaultDate() {

        trip.setTripDate(null);

        when(riderRepository.findById(1))
                .thenReturn(Optional.of(rider));

        when(driverRepository.findById(1))
                .thenReturn(Optional.of(driver));

        when(tripRepository.save(trip))
                .thenReturn(trip);

        LocalDateTime before = LocalDateTime.now();

        Trip result = tripService.addTrip(trip);

        LocalDateTime after = LocalDateTime.now();

        assertNotNull(result.getTripDate());

        assertFalse(result.getTripDate().isBefore(before));
        assertFalse(result.getTripDate().isAfter(after));
    }

    // Test 7: Automatically assign Pending status
    @Test
    void testAddTripWithDefaultStatus() {

        trip.setTripStatus(null);

        when(riderRepository.findById(1))
                .thenReturn(Optional.of(rider));

        when(driverRepository.findById(1))
                .thenReturn(Optional.of(driver));

        when(tripRepository.save(trip))
                .thenReturn(trip);

        Trip result = tripService.addTrip(trip);

        assertEquals("Pending", result.getTripStatus());
    }

    // Test 8: Book a trip without a rider
    @Test
    void testAddTripWithoutRider() {

        trip.setRider(null);

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> tripService.addTrip(trip)
                );

        assertEquals("Rider ID is required",
                exception.getMessage());

        verifyNoInteractions(riderRepository);
        verifyNoInteractions(driverRepository);

        verify(tripRepository, never())
                .save(any(Trip.class));
    }

    // Test 9: Book a trip without a rider ID
    @Test
    void testAddTripWithoutRiderId() {

        rider.setRiderId(null);

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> tripService.addTrip(trip)
                );

        assertEquals("Rider ID is required",
                exception.getMessage());

        verifyNoInteractions(riderRepository);
        verifyNoInteractions(driverRepository);

        verify(tripRepository, never())
                .save(any(Trip.class));
    }

    // Test 10: Book a trip with a nonexistent rider
    @Test
    void testAddTripWithInvalidRider() {

        rider.setRiderId(99999);

        when(riderRepository.findById(99999))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> tripService.addTrip(trip)
                );

        assertEquals("Rider not found",
                exception.getMessage());

        verifyNoInteractions(driverRepository);

        verify(tripRepository, never())
                .save(any(Trip.class));
    }

    // Test 11: Book a trip without a driver ID
    @Test
    void testAddTripWithoutDriverId() {

        driver.setDriverId(null);

        when(riderRepository.findById(1))
                .thenReturn(Optional.of(rider));

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> tripService.addTrip(trip)
                );

        assertEquals("Driver ID is required",
                exception.getMessage());

        verifyNoInteractions(driverRepository);

        verify(tripRepository, never())
                .save(any(Trip.class));
    }

    // Test 12: Book a trip with a nonexistent driver
    @Test
    void testAddTripWithInvalidDriver() {

        driver.setDriverId(99999);

        when(riderRepository.findById(1))
                .thenReturn(Optional.of(rider));

        when(driverRepository.findById(99999))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> tripService.addTrip(trip)
                );

        assertEquals("Driver not found",
                exception.getMessage());

        verify(tripRepository, never())
                .save(any(Trip.class));
    }

    // Test 13: Update an existing trip
    @Test
    void testUpdateTripFound() {

        Rider newRider = new Rider();
        newRider.setRiderId(2);

        Driver newDriver = new Driver();
        newDriver.setDriverId(2);

        Trip updatedTrip = new Trip();

        updatedTrip.setRider(newRider);
        updatedTrip.setDriver(newDriver);
        updatedTrip.setPickupLocation("Dokki");
        updatedTrip.setDestination("Maadi");
        updatedTrip.setTripDate(
                LocalDateTime.of(2026, 12, 25, 12, 0));
        updatedTrip.setTripType("Delivery");
        updatedTrip.setFare(new BigDecimal("200.00"));
        updatedTrip.setTripStatus("Completed");

        when(tripRepository.findById(1))
                .thenReturn(Optional.of(trip));

        when(riderRepository.findById(2))
                .thenReturn(Optional.of(newRider));

        when(driverRepository.findById(2))
                .thenReturn(Optional.of(newDriver));

        when(tripRepository.save(trip))
                .thenReturn(trip);

        Optional<Trip> result =
                tripService.updateTrip(1, updatedTrip);

        assertTrue(result.isPresent());

        Trip saved = result.get();

        assertEquals(1, saved.getTripId());
        assertSame(newRider, saved.getRider());
        assertSame(newDriver, saved.getDriver());
        assertEquals("Dokki", saved.getPickupLocation());
        assertEquals("Maadi", saved.getDestination());
        assertEquals(updatedTrip.getTripDate(),
                saved.getTripDate());
        assertEquals("Delivery", saved.getTripType());
        assertEquals(new BigDecimal("200.00"),
                saved.getFare());
        assertEquals("Completed", saved.getTripStatus());

        verify(tripRepository).save(trip);
    }

    // Test 14: Update a nonexistent trip
    @Test
    void testUpdateTripNotFound() {

        when(tripRepository.findById(99999))
                .thenReturn(Optional.empty());

        assertTrue(
                tripService.updateTrip(99999, trip)
                        .isEmpty());

        verifyNoInteractions(riderRepository);
        verifyNoInteractions(driverRepository);

        verify(tripRepository, never())
                .save(any(Trip.class));
    }

    // Test 15: Update a trip with an invalid rider
    @Test
    void testUpdateTripWithInvalidRider() {

        Rider invalidRider = new Rider();
        invalidRider.setRiderId(99999);

        Trip updatedTrip = new Trip();
        updatedTrip.setRider(invalidRider);

        when(tripRepository.findById(1))
                .thenReturn(Optional.of(trip));

        when(riderRepository.findById(99999))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> tripService.updateTrip(
                                1, updatedTrip)
                );

        assertEquals("Rider not found",
                exception.getMessage());

        verify(tripRepository, never())
                .save(any(Trip.class));
    }

    // Test 16: Update a trip with an invalid driver
    @Test
    void testUpdateTripWithInvalidDriver() {

        Driver invalidDriver = new Driver();
        invalidDriver.setDriverId(99999);

        Trip updatedTrip = new Trip();
        updatedTrip.setRider(rider);
        updatedTrip.setDriver(invalidDriver);

        when(tripRepository.findById(1))
                .thenReturn(Optional.of(trip));

        when(riderRepository.findById(1))
                .thenReturn(Optional.of(rider));

        when(driverRepository.findById(99999))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> tripService.updateTrip(
                                1, updatedTrip)
                );

        assertEquals("Driver not found",
                exception.getMessage());

        verify(tripRepository, never())
                .save(any(Trip.class));
    }

    // Test 17: Remove a trip's assigned driver
    @Test
    void testUpdateTripWithoutDriver() {

        Trip updatedTrip = new Trip();

        updatedTrip.setRider(rider);
        updatedTrip.setDriver(null);
        updatedTrip.setPickupLocation("Giza");
        updatedTrip.setDestination("Cairo");
        updatedTrip.setTripDate(trip.getTripDate());
        updatedTrip.setTripType("Ride");
        updatedTrip.setFare(new BigDecimal("150.00"));
        updatedTrip.setTripStatus("Pending");

        when(tripRepository.findById(1))
                .thenReturn(Optional.of(trip));

        when(riderRepository.findById(1))
                .thenReturn(Optional.of(rider));

        when(tripRepository.save(trip))
                .thenReturn(trip);

        Optional<Trip> result =
                tripService.updateTrip(1, updatedTrip);

        assertTrue(result.isPresent());
        assertNull(result.get().getDriver());
        assertEquals("Pending",
                result.get().getTripStatus());

        verifyNoInteractions(driverRepository);
        verify(tripRepository).save(trip);
    }

    // Test 18: Delete an existing trip
    @Test
    void testDeleteTripFound() {

        when(tripRepository.existsById(1))
                .thenReturn(true);

        assertTrue(tripService.deleteTrip(1));

        verify(tripRepository).deleteById(1);
    }

    // Test 19: Delete a nonexistent trip
    @Test
    void testDeleteTripNotFound() {

        when(tripRepository.existsById(99999))
                .thenReturn(false);

        assertFalse(tripService.deleteTrip(99999));

        verify(tripRepository, never())
                .deleteById(anyInt());
    }

    // Test 20: Count all trips
    @Test
    void testCountTrips() {

        when(tripRepository.count())
                .thenReturn(5L);

        assertEquals(5L, tripService.countTrips());

        verify(tripRepository).count();
    }
}
