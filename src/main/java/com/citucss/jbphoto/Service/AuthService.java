package com.citucss.jbphoto.Service;

import com.citucss.jbphoto.Dto.AdminResponse;
import com.citucss.jbphoto.Entity.Admin;
import com.citucss.jbphoto.Exceptions.ApiException;
import com.citucss.jbphoto.Repository.AdminRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final AdminRepository adminRepo;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthService(AdminRepository adminRepo) {
        this.adminRepo = adminRepo;
    }

    public Admin login(String username, String password) {
        Admin admin = adminRepo.findByUsername(username.trim()).orElse(null);
        // Same message for wrong username or wrong password (UC-20)
        if (admin == null || !encoder.matches(password, admin.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid username or password.");
        }
        return admin;
    }

    public AdminResponse getProfile(int adminId) {
        Admin admin = adminRepo.findById(adminId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Please log in again."));
        return toResponse(admin);
    }

    public AdminResponse toResponse(Admin a) {
        return new AdminResponse(a.getId(), a.getFullName(), a.getUsername(), a.getEmail());
    }
}