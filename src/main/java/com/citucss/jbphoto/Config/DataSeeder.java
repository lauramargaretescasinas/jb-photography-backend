package com.citucss.jbphoto.Config;

import com.citucss.jbphoto.Entity.Admin;
import com.citucss.jbphoto.Entity.PackageAddOn;
import com.citucss.jbphoto.Entity.PhotographyPackage;
import com.citucss.jbphoto.Entity.TimeSlot;
import com.citucss.jbphoto.Enums.PackageTier;
import com.citucss.jbphoto.Enums.SlotStatus;
import com.citucss.jbphoto.Repository.AdminRepository;
import com.citucss.jbphoto.Repository.PackageAddOnRepository;
import com.citucss.jbphoto.Repository.PhotographyPackageRepository;
import com.citucss.jbphoto.Repository.TimeSlotRepository;
import com.citucss.jbphoto.Service.TimeSlotService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

@Component
public class DataSeeder implements CommandLineRunner {
    private final AdminRepository adminRepository;
    private final TimeSlotRepository slotRepository;
    private final PhotographyPackageRepository packageRepository;
    private final PackageAddOnRepository addOnRepository;

    public DataSeeder(AdminRepository adminRepository,
                      TimeSlotRepository slotRepository,
                      PhotographyPackageRepository packageRepository,
                      PackageAddOnRepository addOnRepository) {
        this.adminRepository = adminRepository;
        this.slotRepository = slotRepository;
        this.packageRepository = packageRepository;
        this.addOnRepository = addOnRepository;
    }

    @Override
    public void run(String... args) {
        seedAdmin();
        seedSlots();
        seedPackages();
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

    // Placeholder packages and add-ons for testing. Replace with the owner's real values.
    private void seedPackages() {
        if (packageRepository.count() > 0) {
            return;
        }

        PhotographyPackage graduation = savePackage(
                "Graduation Portrait Package", PackageTier.GRADUATION_PORTRAITS,
                "Individual graduation portraits", "Edited portrait, 1 print sheet",
                1, "8x10 inches", "350.00", 50, "10.00");

        savePackage(
                "ID Shoot Package", PackageTier.ID_SHOOTS,
                "ID photos for students", "1 print sheet of ID photos",
                1, "1x1 and 2x2 inches", "120.00", 50, "10.00");

        savePackage(
                "Campus Event Package", PackageTier.CAMPUS_EVENTS,
                "Photo coverage for school events", "Event coverage, edited photos",
                2, "5x7 inches", "250.00", 100, "15.00");

        saveAddOn(graduation, "Extra Print Sheet", "One additional print sheet", "80.00");
        saveAddOn(graduation, "Frame", "Basic frame for the portrait", "150.00");
    }

    private PhotographyPackage savePackage(String name, PackageTier tier, String description,
                                           String inclusions, int printSheets, String size,
                                           String pricePerStudent, int bulkMin, String bulkPercent) {
        PhotographyPackage p = new PhotographyPackage();
        p.setPackageName(name);
        p.setPackageTier(tier);
        p.setDescription(description);
        p.setInclusions(inclusions);
        p.setPrintSheetCount(printSheets);
        p.setSizeSpecification(size);
        p.setBasePricePerStudent(new BigDecimal(pricePerStudent));
        p.setBulkMinHeadcount(bulkMin);
        p.setBulkDiscountPercent(new BigDecimal(bulkPercent));
        p.setActive(true);
        return packageRepository.save(p);
    }

    private void saveAddOn(PhotographyPackage pkg, String name, String description, String price) {
        PackageAddOn a = new PackageAddOn();
        a.setPhotographyPackage(pkg);
        a.setAddOnName(name);
        a.setDescription(description);
        a.setPrice(new BigDecimal(price));
        a.setActive(true);
        addOnRepository.save(a);
    }
}