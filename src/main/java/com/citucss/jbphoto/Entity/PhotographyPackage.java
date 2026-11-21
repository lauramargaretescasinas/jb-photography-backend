package com.citucss.jbphoto.Entity;

import com.citucss.jbphoto.Enums.PackageTier;
import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "photography_packages")
public class PhotographyPackage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "package_id")
    private Integer packageId;

    @Column(name = "package_name", unique = true, nullable = false)
    private String packageName;

    @Enumerated(EnumType.STRING)
    @Column(name = "package_tier", nullable = false)
    private PackageTier packageTier;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(columnDefinition = "TEXT")
    private String inclusions;

    @Column(name = "print_sheet_count")
    private Integer printSheetCount;

    @Column(name = "size_specification")
    private String sizeSpecification;

    @Column(name = "base_price_per_student", nullable = false, precision = 10, scale = 2)
    private BigDecimal basePricePerStudent;

    @Column(name = "bulk_min_headcount")
    private Integer bulkMinHeadcount;

    @Column(name = "bulk_discount_percent", precision = 5, scale = 2)
    private BigDecimal bulkDiscountPercent;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public PhotographyPackage() {}

    public Integer getPackageId() { return packageId; }
    public void setPackageId(Integer packageId) { this.packageId = packageId; }

    public String getPackageName() { return packageName; }
    public void setPackageName(String packageName) { this.packageName = packageName; }

    public PackageTier getPackageTier() { return packageTier; }
    public void setPackageTier(PackageTier packageTier) { this.packageTier = packageTier; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getInclusions() { return inclusions; }
    public void setInclusions(String inclusions) { this.inclusions = inclusions; }

    public Integer getPrintSheetCount() { return printSheetCount; }
    public void setPrintSheetCount(Integer printSheetCount) { this.printSheetCount = printSheetCount; }

    public String getSizeSpecification() { return sizeSpecification; }
    public void setSizeSpecification(String sizeSpecification) { this.sizeSpecification = sizeSpecification; }

    public BigDecimal getBasePricePerStudent() { return basePricePerStudent; }
    public void setBasePricePerStudent(BigDecimal basePricePerStudent) { this.basePricePerStudent = basePricePerStudent; }

    public Integer getBulkMinHeadcount() { return bulkMinHeadcount; }
    public void setBulkMinHeadcount(Integer bulkMinHeadcount) { this.bulkMinHeadcount = bulkMinHeadcount; }

    public BigDecimal getBulkDiscountPercent() { return bulkDiscountPercent; }
    public void setBulkDiscountPercent(BigDecimal bulkDiscountPercent) { this.bulkDiscountPercent = bulkDiscountPercent; }

    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { this.isActive = active; }
}