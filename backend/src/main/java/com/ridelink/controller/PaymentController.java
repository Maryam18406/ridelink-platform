package com.ridelink.controller;

import com.ridelink.entity.Payment;
import com.ridelink.service.PaymentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    // Get all payments
    @GetMapping
    public List<Payment> getAllPayments() {
        return paymentService.getAllPayments();
    }

    // Get payment by ID
    @GetMapping("/{id}")
    public ResponseEntity<Payment> getPaymentById(
            @PathVariable Integer id) {

        return paymentService.getPaymentById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // Add a new payment
    @PostMapping
    public ResponseEntity<Payment> addPayment(
            @Valid @RequestBody Payment payment) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(paymentService.addPayment(payment));
    }

    // Update an existing payment
    @PutMapping("/{id}")
    public ResponseEntity<Payment> updatePayment(
            @PathVariable Integer id,
            @Valid @RequestBody Payment payment) {

        return paymentService.updatePayment(id, payment)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // Delete a payment
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePayment(
            @PathVariable Integer id) {

        if (paymentService.deletePayment(id)) {
            return ResponseEntity.noContent().build();
        }

        return ResponseEntity.notFound().build();
    }

    // Count all payments
    @GetMapping("/count")
    public long countPayments() {
        return paymentService.countPayments();
    }

    // Calculate total revenue
    @GetMapping("/revenue")
    public BigDecimal getTotalRevenue() {
        return paymentService.getTotalRevenue();
    }
}
