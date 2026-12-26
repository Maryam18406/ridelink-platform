package com.ridelink.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

@Entity
@Table(name = "driver")
public class Driver {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "DriverID")
    private Integer driverId;

    @NotBlank(message = "First name is required")
    @Size(max = 50)
    @Column(name = "FirstName", nullable = false, length = 50)
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Size(max = 50)
    @Column(name = "LastName", nullable = false, length = 50)
    private String lastName;

    @NotBlank(message = "Phone number is required")
    @Size(max = 20)
    @Pattern(
        regexp = "^\\+?[0-9]{7,20}$",
        message = "Invalid phone number"
    )
    @Column(name = "PhoneNo", nullable = false, unique = true, length = 20)
    private String phoneNo;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    @Size(max = 100)
    @Column(name = "Email", nullable = false, unique = true, length = 100)
    private String email;

    @NotBlank(message = "Availability is required")
    @Size(max = 20)
    @Column(name = "Availability", nullable = false, length = 20)
    private String availability;

    @NotBlank(message = "License number is required")
    @Size(max = 50)
    @Column(name = "LicenseNo", nullable = false, unique = true, length = 50)
    private String licenseNo;

    // Default constructor
    public Driver() {
    }

    // Getters and setters

    public Integer getDriverId() {
        return driverId;
    }

    public void setDriverId(Integer driverId) {
        this.driverId = driverId;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getPhoneNo() {
        return phoneNo;
    }

    public void setPhoneNo(String phoneNo) {
        this.phoneNo = phoneNo;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getAvailability() {
        return availability;
    }

    public void setAvailability(String availability) {
        this.availability = availability;
    }

    public String getLicenseNo() {
        return licenseNo;
    }

    public void setLicenseNo(String licenseNo) {
        this.licenseNo = licenseNo;
    }
}
