package com.ridelink.service;

import com.ridelink.entity.Payment;
import com.ridelink.entity.Trip;

import com.ridelink.repository.PaymentRepository;
import com.ridelink.repository.TripRepository;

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
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private TripRepository tripRepository;

    @InjectMocks
    private PaymentService paymentService;

    private Payment payment;
    private Trip trip;

    @BeforeEach
    void setUp() {

        trip = new Trip();
        trip.setTripId(1);

        payment = new Payment();
        payment.setPaymentId(1);
        payment.setTrip(trip);
        payment.setAmount(new BigDecimal("150.00"));
        payment.setMethod("Cash");
        payment.setPaymentDate(
                LocalDateTime.of(2026, 12, 20, 10, 30));
        payment.setPaymentStatus("Paid");
    }

    // Test 1: Retrieve all payments
    @Test
    void testGetAllPayments() {

        when(paymentRepository.findAll())
                .thenReturn(List.of(payment));

        List<Payment> result =
                paymentService.getAllPayments();

        assertEquals(1, result.size());
        assertEquals(new BigDecimal("150.00"),
                result.get(0).getAmount());

        verify(paymentRepository).findAll();
    }

    // Test 2: Retrieve an existing payment
    @Test
    void testGetPaymentByIdFound() {

        when(paymentRepository.findById(1))
                .thenReturn(Optional.of(payment));

        Optional<Payment> result =
                paymentService.getPaymentById(1);

        assertTrue(result.isPresent());
        assertEquals(1, result.get().getPaymentId());
    }

    // Test 3: Retrieve a nonexistent payment
    @Test
    void testGetPaymentByIdNotFound() {

        when(paymentRepository.findById(99999))
                .thenReturn(Optional.empty());

        assertTrue(
                paymentService.getPaymentById(99999)
                        .isEmpty());
    }

    // Test 4: Add a valid payment
    @Test
    void testAddPaymentValid() {

        Trip reference = new Trip();
        reference.setTripId(1);
        payment.setTrip(reference);

        when(tripRepository.findById(1))
                .thenReturn(Optional.of(trip));

        when(paymentRepository.save(payment))
                .thenAnswer(invocation -> {

                    Payment saved = invocation.getArgument(0);

                    assertNull(saved.getPaymentId());
                    assertSame(trip, saved.getTrip());

                    saved.setPaymentId(10);
                    return saved;
                });

        Payment result =
                paymentService.addPayment(payment);

        assertEquals(10, result.getPaymentId());
        assertSame(trip, result.getTrip());
        assertEquals(new BigDecimal("150.00"),
                result.getAmount());
        assertEquals("Paid", result.getPaymentStatus());

        verify(paymentRepository).save(payment);
    }

    // Test 5: Add a payment with zero amount
    @Test
    void testAddPaymentWithZeroAmount() {

        payment.setAmount(BigDecimal.ZERO);

        when(tripRepository.findById(1))
                .thenReturn(Optional.of(trip));

        when(paymentRepository.save(payment))
                .thenReturn(payment);

        Payment result =
                paymentService.addPayment(payment);

        assertEquals(BigDecimal.ZERO, result.getAmount());

        verify(paymentRepository).save(payment);
    }

    // Test 6: Reject a negative payment amount
    @Test
    void testAddPaymentWithNegativeAmount() {

        payment.setAmount(new BigDecimal("-50.00"));

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> paymentService.addPayment(payment)
                );

        assertEquals("Payment amount must be non-negative",
                exception.getMessage());

        verifyNoInteractions(tripRepository);

        verify(paymentRepository, never())
                .save(any(Payment.class));
    }

    // Test 7: Reject a null payment amount
    @Test
    void testAddPaymentWithNullAmount() {

        payment.setAmount(null);

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> paymentService.addPayment(payment)
                );

        assertEquals("Payment amount must be non-negative",
                exception.getMessage());

        verifyNoInteractions(tripRepository);

        verify(paymentRepository, never())
                .save(any(Payment.class));
    }

    // Test 8: Add a payment without a trip
    @Test
    void testAddPaymentWithoutTrip() {

        payment.setTrip(null);

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> paymentService.addPayment(payment)
                );

        assertEquals("Trip ID is required",
                exception.getMessage());

        verifyNoInteractions(tripRepository);

        verify(paymentRepository, never())
                .save(any(Payment.class));
    }

    // Test 9: Add a payment without a trip ID
    @Test
    void testAddPaymentWithoutTripId() {

        trip.setTripId(null);

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> paymentService.addPayment(payment)
                );

        assertEquals("Trip ID is required",
                exception.getMessage());

        verifyNoInteractions(tripRepository);

        verify(paymentRepository, never())
                .save(any(Payment.class));
    }

    // Test 10: Add a payment with an invalid trip
    @Test
    void testAddPaymentWithInvalidTrip() {

        trip.setTripId(99999);

        when(tripRepository.findById(99999))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> paymentService.addPayment(payment)
                );

        assertEquals("Trip not found",
                exception.getMessage());

        verify(paymentRepository, never())
                .save(any(Payment.class));
    }

    // Test 11: Update an existing payment
    @Test
    void testUpdatePaymentFound() {

        Trip newTrip = new Trip();
        newTrip.setTripId(2);

        Payment updatedPayment = new Payment();

        updatedPayment.setTrip(newTrip);
        updatedPayment.setAmount(new BigDecimal("200.00"));
        updatedPayment.setMethod("Card");
        updatedPayment.setPaymentDate(
                LocalDateTime.of(2026, 12, 25, 12, 0));
        updatedPayment.setPaymentStatus("Pending");

        when(paymentRepository.findById(1))
                .thenReturn(Optional.of(payment));

        when(tripRepository.findById(2))
                .thenReturn(Optional.of(newTrip));

        when(paymentRepository.save(payment))
                .thenReturn(payment);

        Optional<Payment> result =
                paymentService.updatePayment(
                        1, updatedPayment);

        assertTrue(result.isPresent());

        Payment saved = result.get();

        assertEquals(1, saved.getPaymentId());
        assertSame(newTrip, saved.getTrip());
        assertEquals(new BigDecimal("200.00"),
                saved.getAmount());
        assertEquals("Card", saved.getMethod());
        assertEquals(updatedPayment.getPaymentDate(),
                saved.getPaymentDate());
        assertEquals("Pending", saved.getPaymentStatus());

        verify(paymentRepository).save(payment);
    }

    // Test 12: Update a nonexistent payment
    @Test
    void testUpdatePaymentNotFound() {

        when(paymentRepository.findById(99999))
                .thenReturn(Optional.empty());

        assertTrue(
                paymentService.updatePayment(99999, payment)
                        .isEmpty());

        verifyNoInteractions(tripRepository);

        verify(paymentRepository, never())
                .save(any(Payment.class));
    }

    // Test 13: Update with a negative amount
    @Test
    void testUpdatePaymentWithNegativeAmount() {

        Payment updatedPayment = new Payment();
        updatedPayment.setAmount(new BigDecimal("-100.00"));

        when(paymentRepository.findById(1))
                .thenReturn(Optional.of(payment));

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> paymentService.updatePayment(
                                1, updatedPayment)
                );

        assertEquals("Payment amount must be non-negative",
                exception.getMessage());

        assertEquals(new BigDecimal("150.00"),
                payment.getAmount());

        verifyNoInteractions(tripRepository);

        verify(paymentRepository, never())
                .save(any(Payment.class));
    }

    // Test 14: Update with a null amount
    @Test
    void testUpdatePaymentWithNullAmount() {

        Payment updatedPayment = new Payment();

        when(paymentRepository.findById(1))
                .thenReturn(Optional.of(payment));

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> paymentService.updatePayment(
                                1, updatedPayment)
                );

        assertEquals("Payment amount must be non-negative",
                exception.getMessage());

        verifyNoInteractions(tripRepository);

        verify(paymentRepository, never())
                .save(any(Payment.class));
    }

    // Test 15: Update with an invalid trip
    @Test
    void testUpdatePaymentWithInvalidTrip() {

        Trip invalidTrip = new Trip();
        invalidTrip.setTripId(99999);

        Payment updatedPayment = new Payment();
        updatedPayment.setTrip(invalidTrip);
        updatedPayment.setAmount(new BigDecimal("200.00"));

        when(paymentRepository.findById(1))
                .thenReturn(Optional.of(payment));

        when(tripRepository.findById(99999))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> paymentService.updatePayment(
                                1, updatedPayment)
                );

        assertEquals("Trip not found",
                exception.getMessage());

        assertSame(trip, payment.getTrip());

        verify(paymentRepository, never())
                .save(any(Payment.class));
    }

    // Test 16: Update without a trip
    @Test
    void testUpdatePaymentWithoutTrip() {

        Payment updatedPayment = new Payment();
        updatedPayment.setAmount(new BigDecimal("200.00"));

        when(paymentRepository.findById(1))
                .thenReturn(Optional.of(payment));

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> paymentService.updatePayment(
                                1, updatedPayment)
                );

        assertEquals("Trip ID is required",
                exception.getMessage());

        verifyNoInteractions(tripRepository);

        verify(paymentRepository, never())
                .save(any(Payment.class));
    }

    // Test 17: Delete an existing payment
    @Test
    void testDeletePaymentFound() {

        when(paymentRepository.existsById(1))
                .thenReturn(true);

        assertTrue(paymentService.deletePayment(1));

        verify(paymentRepository).deleteById(1);
    }

    // Test 18: Delete a nonexistent payment
    @Test
    void testDeletePaymentNotFound() {

        when(paymentRepository.existsById(99999))
                .thenReturn(false);

        assertFalse(paymentService.deletePayment(99999));

        verify(paymentRepository, never())
                .deleteById(anyInt());
    }

    // Test 19: Count payments
    @Test
    void testCountPayments() {

        when(paymentRepository.count())
                .thenReturn(4L);

        assertEquals(4L, paymentService.countPayments());

        verify(paymentRepository).count();
    }

    // Test 20: Calculate revenue from paid payments only
    @Test
    void testGetTotalRevenue() {

        Payment secondPayment = new Payment();
        secondPayment.setAmount(new BigDecimal("200.00"));
        secondPayment.setPaymentStatus("paid");

        Payment thirdPayment = new Payment();
        thirdPayment.setAmount(new BigDecimal("100.00"));
        thirdPayment.setPaymentStatus("PAID");

        Payment pendingPayment = new Payment();
        pendingPayment.setAmount(new BigDecimal("500.00"));
        pendingPayment.setPaymentStatus("Pending");

        Payment failedPayment = new Payment();
        failedPayment.setAmount(new BigDecimal("300.00"));
        failedPayment.setPaymentStatus("Failed");

        when(paymentRepository.findAll())
                .thenReturn(List.of(
                        payment,
                        secondPayment,
                        thirdPayment,
                        pendingPayment,
                        failedPayment
                ));

        BigDecimal result =
                paymentService.getTotalRevenue();

        assertEquals(new BigDecimal("450.00"), result);

        verify(paymentRepository).findAll();
    }

    // Test 21: Calculate revenue with no payments
    @Test
    void testGetTotalRevenueEmpty() {

        when(paymentRepository.findAll())
                .thenReturn(List.of());

        assertEquals(BigDecimal.ZERO,
                paymentService.getTotalRevenue());
    }

    // Test 22: Calculate revenue with no paid payments
    @Test
    void testGetTotalRevenueWithoutPaidPayments() {

        payment.setPaymentStatus("Pending");

        Payment failedPayment = new Payment();
        failedPayment.setAmount(new BigDecimal("100.00"));
        failedPayment.setPaymentStatus("Failed");

        Payment unknownPayment = new Payment();
        unknownPayment.setAmount(new BigDecimal("50.00"));
        unknownPayment.setPaymentStatus(null);

        when(paymentRepository.findAll())
                .thenReturn(List.of(
                        payment,
                        failedPayment,
                        unknownPayment
                ));

        assertEquals(BigDecimal.ZERO,
                paymentService.getTotalRevenue());
    }
}
