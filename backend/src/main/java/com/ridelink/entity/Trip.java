package com.ridelink.entity;

import jakarta.validation.constraints.*;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "trip")
public class Trip {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "TripID")
    private Integer tripId;

    @NotNull(message = "Rider is required")
    @ManyToOne
    @JoinColumn(name = "RiderID", nullable = false)
    private Rider rider;

    @ManyToOne
    @JoinColumn(name = "DriverID")
    private Driver driver;

    @NotBlank(message = "Pickup location is required")
    @Size(max = 255)
    @Column(name = "PickupLocation", nullable = false, length = 255)
    private String pickupLocation;

    @NotBlank(message = "Destination is required")
    @Size(max = 255)
    @Column(name = "Destination", nullable = false, length = 255)
    private String destination;

    @Column(name = "TripDate", nullable = false)
    private LocalDateTime tripDate;

    @NotBlank(message = "Trip type is required")
    @Pattern(regexp = "Ride|Delivery",
            message = "Trip type must be Ride or Delivery")
    @Column(name = "TripType", nullable = false, length = 20)
    private String tripType;

    @NotNull(message = "Fare is required")
    @DecimalMin(value = "0.00", message = "Fare cannot be negative")
    @Digits(integer = 8, fraction = 2)
    @Column(name = "Fare", nullable = false, precision = 10, scale = 2)
    private BigDecimal fare;

    @Size(max = 20)
    @Column(name = "TripStatus", nullable = false, length = 20)
    private String tripStatus;

    public Trip() {
    }

    // Getters and setters

    public Integer getTripId() {
        return tripId;
    }

    public void setTripId(Integer tripId) {
        this.tripId = tripId;
    }

    public Rider getRider() {
        return rider;
    }

    public void setRider(Rider rider) {
        this.rider = rider;
    }

    public Driver getDriver() {
        return driver;
    }

    public void setDriver(Driver driver) {
        this.driver = driver;
    }

    public String getPickupLocation() {
        return pickupLocation;
    }

    public void setPickupLocation(String pickupLocation) {
        this.pickupLocation = pickupLocation;
    }

    public String getDestination() {
        return destination;
    }

    public void setDestination(String destination) {
        this.destination = destination;
    }

    public LocalDateTime getTripDate() {
        return tripDate;
    }

    public void setTripDate(LocalDateTime tripDate) {
        this.tripDate = tripDate;
    }

    public String getTripType() {
        return tripType;
    }

    public void setTripType(String tripType) {
        this.tripType = tripType;
    }

    public BigDecimal getFare() {
        return fare;
    }

    public void setFare(BigDecimal fare) {
        this.fare = fare;
    }

    public String getTripStatus() {
        return tripStatus;
    }

    public void setTripStatus(String tripStatus) {
        this.tripStatus = tripStatus;
    }
}
