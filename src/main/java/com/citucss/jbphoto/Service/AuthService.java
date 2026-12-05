package com.citucss.jbphoto.Service;

import com.citucss.jbphoto.Dto.AdminResponse;
import com.citucss.jbphoto.Dto.RegisterRequest;
import com.citucss.jbphoto.Entity.Admin;
import com.citucss.jbphoto.Exceptions.ApiException;
import com.citucss.jbphoto.Repository.AdminRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Service
public class AuthService {
    private final AdminRepository adminRepo;
    private final AttemptLimiter limiter;
    private final String studioCode;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthService(AdminRepository adminRepo, AttemptLimiter limiter,
                       @Value("${studio.access-code:}") String studioCode) {
        this.adminRepo = adminRepo;
        this.limiter = limiter;
        this.studioCode = studioCode.trim();
    }

    public Admin login(String username, String password, String ip) {
        String name = username.trim().toLowerCase();
        String key = "login:" + ip + ":" + name;
        if (limiter.isBlocked(key)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many failed attempts. Please try again in 15 minutes.");
        }
        Admin admin = adminRepo.findByUsername(name).orElse(null);
        // Same message for wrong username or wrong password (UC-20)
        if (admin == null || !encoder.matches(password, admin.getPasswordHash())) {
            limiter.recordFailure(key);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid username or password.");
        }
        limiter.clear(key);
        return admin;
    }

    public AdminResponse register(RegisterRequest req, String ip) {
        if (studioCode.isEmpty()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Admin registration is turned off.");
        }
        String key = "register:" + ip;
        if (limiter.isBlocked(key)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many failed attempts. Please try again in 15 minutes.");
        }
        if (!codesMatch(req.studioCode().trim(), studioCode)) {
            limiter.recordFailure(key);
            throw new ApiException(HttpStatus.FORBIDDEN, "Invalid studio access code.");
        }
        if (req.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password is too long. Use 72 bytes or fewer.");
        }

        String username = req.username().trim().toLowerCase();
        if (adminRepo.existsByUsername(username)) {
            throw new ApiException(HttpStatus.CONFLICT, "That username is already taken.");
        }

        Admin admin = new Admin();
        admin.setFullName(req.fullName().trim());
        admin.setUsername(username);
        admin.setEmail(req.email().trim());
        admin.setPasswordHash(encoder.encode(req.password()));
        return toResponse(adminRepo.save(admin));
    }

    public AdminResponse getProfile(int adminId) {
        Admin admin = adminRepo.findById(adminId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Please log in again."));
        return toResponse(admin);
    }

    public AdminResponse toResponse(Admin a) {
        return new AdminResponse(a.getId(), a.getFullName(), a.getUsername(), a.getEmail());
    }

    // Compares in constant time, so the code cannot be guessed from response timing
    private boolean codesMatch(String given, String expected) {
        return MessageDigest.isEqual(given.getBytes(StandardCharsets.UTF_8),
                expected.getBytes(StandardCharsets.UTF_8));
    }
}
