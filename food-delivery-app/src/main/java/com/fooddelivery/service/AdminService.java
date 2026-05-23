package com.fooddelivery.service;

import com.fooddelivery.dto.AdminDTO;
import com.fooddelivery.entity.Admin;
import com.fooddelivery.repository.AdminRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class AdminService {

    @Autowired
    private AdminRepository adminRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public AdminDTO createAdmin(Admin admin) {
        admin.setPassword(passwordEncoder.encode(admin.getPassword()));
        admin.setRole("ADMIN");
        admin.setActive(true);
        Admin savedAdmin = adminRepository.save(admin);
        return convertToDTO(savedAdmin);
    }

    public AdminDTO getAdminById(Long id) {
        return adminRepository.findById(id).map(this::convertToDTO).orElse(null);
    }

    public AdminDTO getAdminByUsername(String username) {
        return adminRepository.findByUsername(username).map(this::convertToDTO).orElse(null);
    }

    public List<AdminDTO> getAllAdmins() {
        return adminRepository.findAll().stream().map(this::convertToDTO).collect(Collectors.toList());
    }

    public AdminDTO updateAdmin(Long id, Admin admin) {
        Optional<Admin> existingAdmin = adminRepository.findById(id);
        if (existingAdmin.isPresent()) {
            Admin adminToUpdate = existingAdmin.get();
            adminToUpdate.setFullName(admin.getFullName());
            adminToUpdate.setPhone(admin.getPhone());
            adminToUpdate.setEmail(admin.getEmail());
            adminToUpdate.setActive(admin.getActive());
            return convertToDTO(adminRepository.save(adminToUpdate));
        }
        return null;
    }

    public boolean deactivateAdmin(Long id) {
        Optional<Admin> admin = adminRepository.findById(id);
        if (admin.isPresent()) {
            Admin adminToDeactivate = admin.get();
            adminToDeactivate.setActive(false);
            adminRepository.save(adminToDeactivate);
            return true;
        }
        return false;
    }

    public Optional<Admin> findByUsername(String username) {
        return adminRepository.findByUsername(username);
    }

    private AdminDTO convertToDTO(Admin admin) {
        return new AdminDTO(
                admin.getId(),
                admin.getUsername(),
                admin.getEmail(),
                admin.getFullName(),
                admin.getPhone(),
                admin.getRole(),
                admin.getActive()
        );
    }
}