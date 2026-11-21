package com.citucss.jbphoto.Config;

import com.citucss.jbphoto.Entity.Admin;
import com.citucss.jbphoto.Repository.AdminRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder implements CommandLineRunner {
    private final AdminRepository adminRepository;

    public DataSeeder(AdminRepository adminRepository) {
        this.adminRepository = adminRepository;
    }

    @Override
    public void run(String... args) {
        if (adminRepository.count() == 0) {
            Admin admin = new Admin();
            admin.setFullName("JB Admin");
            admin.setUsername("admin");
            admin.setEmail("admin@jbphoto.local");
            admin.setPasswordHash(new BCryptPasswordEncoder().encode("admin123"));
            adminRepository.save(admin);
        }
    }
}