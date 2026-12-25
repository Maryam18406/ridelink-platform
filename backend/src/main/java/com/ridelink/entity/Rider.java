package com.ridelink.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

@Entity
@Table(name = "rider")
public class Rider {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "RiderID")
    private Integer riderId;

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
    @Pattern(regexp = "^\\+?[0-9]{7,20}$",
            message = "Invalid phone number")
    @Column(name = "PhoneNo", nullable = false, unique = true, length = 20)
    private String phoneNo;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    @Size(max = 100)
    @Column(name = "Email", nullable = false, unique = true, length = 100)
    private String email;

    // Default constructor
    public Rider() {
    }

    // Getters and setters

    public Integer getRiderId() {
        return riderId;
    }

    public void setRiderId(Integer riderId) {
        this.riderId = riderId;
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
}