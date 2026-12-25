package com.ridelink.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

@Entity
@Table(name = "vehicle")
public class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "VehicleID")
    private Integer vehicleId;

    @NotNull(message = "Driver is required")
    @OneToOne
    @JoinColumn(name = "DriverID", nullable = false, unique = true)
    private Driver driver;

    @NotBlank(message = "Plate number is required")
    @Size(max = 20)
    @Column(name = "PlateNo", nullable = false, unique = true, length = 20)
    private String plateNo;

    @Size(max = 30)
    @Column(name = "Color", length = 30)
    private String color;

    @NotBlank(message = "Vehicle model is required")
    @Size(max = 50)
    @Column(name = "Model", nullable = false, length = 50)
    private String model;

    @NotBlank(message = "Vehicle type is required")
    @Size(max = 30)
    @Column(name = "VehicleType", nullable = false, length = 30)
    private String vehicleType;

    public Vehicle() {
    }

    // Getters and setters

    public Integer getVehicleId() {
        return vehicleId;
    }

    public void setVehicleId(Integer vehicleId) {
        this.vehicleId = vehicleId;
    }

    public Driver getDriver() {
        return driver;
    }

    public void setDriver(Driver driver) {
        this.driver = driver;
    }

    public String getPlateNo() {
        return plateNo;
    }

    public void setPlateNo(String plateNo) {
        this.plateNo = plateNo;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getVehicleType() {
        return vehicleType;
    }

    public void setVehicleType(String vehicleType) {
        this.vehicleType = vehicleType;
    }
}
