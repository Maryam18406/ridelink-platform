package com.ridelink.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import jakarta.validation.constraints.*;

@Entity
@Table(name = "payment")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "PaymentID")
    private Integer paymentId;

    @NotNull(message = "Trip is required")
    @OneToOne
    @JoinColumn(name = "TripID", nullable = false, unique = true)
    private Trip trip;

    @NotNull(message = "Payment amount is required")
    @DecimalMin(value = "0.00",
            message = "Payment amount cannot be negative")
    @Digits(integer = 8, fraction = 2)
    @Column(name = "Amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @NotBlank(message = "Payment method is required")
    @Size(max = 30)
    @Column(name = "Method", nullable = false, length = 30)
    private String method;

    @Column(name = "PaymentDate")
    private LocalDateTime paymentDate;

    @NotBlank(message = "Payment status is required")
    @Size(max = 20)
    @Column(name = "PaymentStatus", nullable = false, length = 20)
    private String paymentStatus;

    public Payment() {
    }

    // Getters and setters

    public Integer getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(Integer paymentId) {
        this.paymentId = paymentId;
    }

    public Trip getTrip() {
        return trip;
    }

    public void setTrip(Trip trip) {
        this.trip = trip;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public LocalDateTime getPaymentDate() {
        return paymentDate;
    }

    public void setPaymentDate(LocalDateTime paymentDate) {
        this.paymentDate = paymentDate;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }
}