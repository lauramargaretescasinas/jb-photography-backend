package com.citucss.jbphoto.Config;

import com.citucss.jbphoto.Entity.Admin;
import com.citucss.jbphoto.Entity.TimeSlot;
import com.citucss.jbphoto.Enums.SlotStatus;
import com.citucss.jbphoto.Repository.AdminRepository;
import com.citucss.jbphoto.Repository.TimeSlotRepository;
import com.citucss.jbphoto.Service.TimeSlotService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;

@Component
public class DataSeeder implements CommandLineRunner {
    private final AdminRepository adminRepository;
    private final TimeSlotRepository slotRepository;

    public DataSeeder(AdminRepository adminRepository, TimeSlotRepository slotRepository) {
        this.adminRepository = adminRepository;
        this.slotRepository = slotRepository;
    }

    @Override
    public void run(String... args) {
        seedAdmin();
        seedSlots();
    }

    private void seedAdmin() {
        if (adminRepository.count() == 0) {
            Admin admin = new Admin();
            admin.setFullName("JB Admin");
            admin.setUsername("admin");
            admin.setEmail("admin@jbphoto.local");
            admin.setPasswordHash(new BCryptPasswordEncoder().encode("admin123"));
            adminRepository.save(admin);
        }
    }

    private void seedSlots() {
        LocalTime[][] times = {
                {LocalTime.of(9, 0), LocalTime.of(11, 0)},
                {LocalTime.of(13, 0), LocalTime.of(15, 0)},
                {LocalTime.of(15, 0), LocalTime.of(17, 0)}
        };
        LocalDate today = LocalDate.now(TimeSlotService.ZONE);
        for (int day = 1; day <= 14; day++) {
            LocalDate date = today.plusDays(day);
            for (LocalTime[] t : times) {
                if (slotRepository.countOverlaps(date, t[0], t[1], -1) == 0) {
                    TimeSlot slot = new TimeSlot();
                    slot.setSlotDate(date);
                    slot.setStartTime(t[0]);
                    slot.setEndTime(t[1]);
                    slot.setStatus(SlotStatus.OPEN);
                    slotRepository.save(slot);
                }
            }
        }
    }
}