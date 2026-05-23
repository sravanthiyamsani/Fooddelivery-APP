package com.fooddelivery.service;

import com.fooddelivery.dto.DriverDTO;
import com.fooddelivery.entity.Driver;
import com.fooddelivery.repository.DriverRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class DriverService {

    @Autowired
    private DriverRepository driverRepository;

    public DriverDTO createDriver(Driver driver) {
        driver.setStatus("AVAILABLE");
        Driver savedDriver = driverRepository.save(driver);
        return convertToDTO(savedDriver);
    }

    public DriverDTO getDriverById(Long id) {
        return driverRepository.findById(id).map(this::convertToDTO).orElse(null);
    }

    public List<DriverDTO> getAllDrivers() {
        return driverRepository.findAll().stream().map(this::convertToDTO).collect(Collectors.toList());
    }

    public DriverDTO updateDriverLocation(Long id, Double latitude, Double longitude) {
        Optional<Driver> driver = driverRepository.findById(id);
        if (driver.isPresent()) {
            Driver driverToUpdate = driver.get();
            driverToUpdate.setLatitude(latitude);
            driverToUpdate.setLongitude(longitude);
            return convertToDTO(driverRepository.save(driverToUpdate));
        }
        return null;
    }

    public DriverDTO updateDriverStatus(Long id, String status) {
        Optional<Driver> driver = driverRepository.findById(id);
        if (driver.isPresent()) {
            Driver driverToUpdate = driver.get();
            driverToUpdate.setStatus(status);
            return convertToDTO(driverRepository.save(driverToUpdate));
        }
        return null;
    }

    private DriverDTO convertToDTO(Driver driver) {
        return new DriverDTO(
                driver.getId(),
                driver.getName(),
                driver.getPhone(),
                driver.getLicenseNumber(),
                driver.getStatus(),
                driver.getLatitude(),
                driver.getLongitude(),
                driver.getVehicleType()
        );
    }
}