package com.ridelink.service;

import com.ridelink.entity.Rider;
import com.ridelink.repository.RiderRepository;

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
class RiderServiceTest {

    @Mock
    private RiderRepository riderRepository;

    @InjectMocks
    private RiderService riderService;

    private Rider rider;

    @BeforeEach
    void setUp() {
        rider = new Rider();
        rider.setRiderId(1);
        rider.setFirstName("Ahmed");
        rider.setLastName("Hassan");
        rider.setPhoneNo("01011111111");
        rider.setEmail("ahmed@gmail.com");
    }

    // Test 1: Retrieve all riders
    @Test
    void testGetAllRiders() {

        when(riderRepository.findAll())
                .thenReturn(List.of(rider));

        List<Rider> result = riderService.getAllRiders();

        assertEquals(1, result.size());
        assertEquals("Ahmed", result.get(0).getFirstName());

        verify(riderRepository).findAll();
    }

    // Test 2: Retrieve an existing rider
    @Test
    void testGetRiderByIdFound() {

        when(riderRepository.findById(1))
                .thenReturn(Optional.of(rider));

        Optional<Rider> result = riderService.getRiderById(1);

        assertTrue(result.isPresent());
        assertEquals(1, result.get().getRiderId());
    }

    // Test 3: Retrieve a nonexistent rider
    @Test
    void testGetRiderByIdNotFound() {

        when(riderRepository.findById(99999))
                .thenReturn(Optional.empty());

        Optional<Rider> result =
                riderService.getRiderById(99999);

        assertTrue(result.isEmpty());
    }

    // Test 4: Add a new rider
    @Test
    void testAddRider() {

        when(riderRepository.save(any(Rider.class)))
                .thenAnswer(invocation -> {
                    Rider saved = invocation.getArgument(0);

                    assertNull(saved.getRiderId());

                    saved.setRiderId(10);
                    return saved;
                });

        Rider result = riderService.addRider(rider);

        assertEquals(10, result.getRiderId());
        assertEquals("Ahmed", result.getFirstName());

        verify(riderRepository).save(rider);
    }

    // Test 5: Update an existing rider
    @Test
    void testUpdateRiderFound() {

        Rider updatedRider = new Rider();
        updatedRider.setFirstName("Updated");
        updatedRider.setLastName("Rider");
        updatedRider.setPhoneNo("01099999999");
        updatedRider.setEmail("updated@example.com");

        when(riderRepository.findById(1))
                .thenReturn(Optional.of(rider));

        when(riderRepository.save(rider))
                .thenReturn(rider);

        Optional<Rider> result =
                riderService.updateRider(1, updatedRider);

        assertTrue(result.isPresent());
        assertEquals(1, result.get().getRiderId());
        assertEquals("Updated", result.get().getFirstName());
        assertEquals("Rider", result.get().getLastName());
        assertEquals("01099999999", result.get().getPhoneNo());
        assertEquals("updated@example.com",
                result.get().getEmail());

        verify(riderRepository).save(rider);
    }

    // Test 6: Update a nonexistent rider
    @Test
    void testUpdateRiderNotFound() {

        when(riderRepository.findById(99999))
                .thenReturn(Optional.empty());

        Optional<Rider> result =
                riderService.updateRider(99999, rider);

        assertTrue(result.isEmpty());

        verify(riderRepository, never())
                .save(any(Rider.class));
    }

    // Test 7: Delete an existing rider
    @Test
    void testDeleteRiderFound() {

        when(riderRepository.existsById(1))
                .thenReturn(true);

        boolean result = riderService.deleteRider(1);

        assertTrue(result);

        verify(riderRepository).deleteById(1);
    }

    // Test 8: Delete a nonexistent rider
    @Test
    void testDeleteRiderNotFound() {

        when(riderRepository.existsById(99999))
                .thenReturn(false);

        boolean result =
                riderService.deleteRider(99999);

        assertFalse(result);

        verify(riderRepository, never())
                .deleteById(anyInt());
    }

    // Test 9: Count all riders
    @Test
    void testCountRiders() {

        when(riderRepository.count())
                .thenReturn(3L);

        long result = riderService.countRiders();

        assertEquals(3L, result);

        verify(riderRepository).count();
    }
}
