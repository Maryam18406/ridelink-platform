package com.ridelink.service;

import com.ridelink.entity.Payment;
import com.ridelink.entity.Trip;
import com.ridelink.repository.PaymentRepository;
import com.ridelink.repository.TripRepository;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final TripRepository tripRepository;

    public PaymentService(PaymentRepository paymentRepository,
                          TripRepository tripRepository) {
        this.paymentRepository = paymentRepository;
        this.tripRepository = tripRepository;
    }

    // Get all payments
    public List<Payment> getAllPayments() {
        return paymentRepository.findAll();
    }

    // Get payment by ID
    public Optional<Payment> getPaymentById(Integer id) {
        return paymentRepository.findById(id);
    }

    // Add a new payment
    public Payment addPayment(Payment payment) {

        validateAmount(payment);

        payment.setPaymentId(null);
        payment.setTrip(findTrip(payment));

        return paymentRepository.save(payment);
    }

    // Update an existing payment
    public Optional<Payment> updatePayment(Integer id, Payment payment) {
        return paymentRepository.findById(id).map(existingPayment -> {

            validateAmount(payment);

            existingPayment.setTrip(findTrip(payment));
            existingPayment.setAmount(payment.getAmount());
            existingPayment.setMethod(payment.getMethod());
            existingPayment.setPaymentDate(payment.getPaymentDate());
            existingPayment.setPaymentStatus(payment.getPaymentStatus());

            return paymentRepository.save(existingPayment);
        });
    }

    // Delete a payment
    public boolean deletePayment(Integer id) {
        if (paymentRepository.existsById(id)) {
            paymentRepository.deleteById(id);
            return true;
        }
        return false;
    }

    // Count all payments
    public long countPayments() {
        return paymentRepository.count();
    }

    // Calculate total paid revenue
    public BigDecimal getTotalRevenue() {
        return paymentRepository.findAll()
                .stream()
                .filter(payment ->
                        "Paid".equalsIgnoreCase(payment.getPaymentStatus()))
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // Verify that the trip exists
    private Trip findTrip(Payment payment) {
        if (payment.getTrip() == null ||
                payment.getTrip().getTripId() == null) {
            throw new IllegalArgumentException("Trip ID is required");
        }

        return tripRepository.findById(
                payment.getTrip().getTripId()
        ).orElseThrow(() ->
                new IllegalArgumentException("Trip not found"));
    }

    // Validate payment amount
    private void validateAmount(Payment payment) {
        if (payment.getAmount() == null ||
                payment.getAmount().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Payment amount must be non-negative");
        }
    }
}
