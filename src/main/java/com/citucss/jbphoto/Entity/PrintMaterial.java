package com.citucss.jbphoto.Entity;

import com.citucss.jbphoto.Enums.PrintType;
import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "print_materials")
public class PrintMaterial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "material_id")
    private Integer materialId;

    @Enumerated(EnumType.STRING)
    @Column(name = "print_type", nullable = false)
    private PrintType printType;

    @Column(name = "material_name", nullable = false)
    private String materialName;

    @Column(columnDefinition = "TEXT")
    private String specification;

    @Column(name = "unit_of_measure", nullable = false, length = 30)
    private String unitOfMeasure;

    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    // Tarpaulin only: smallest charge per piece
    @Column(name = "min_charge", precision = 10, scale = 2)
    private BigDecimal minCharge;

    // Tarpaulin only: allowed size range in feet
    @Column(name = "min_width_ft", precision = 6, scale = 2)
    private BigDecimal minWidthFt;

    @Column(name = "max_width_ft", precision = 6, scale = 2)
    private BigDecimal maxWidthFt;

    @Column(name = "min_height_ft", precision = 6, scale = 2)
    private BigDecimal minHeightFt;

    @Column(name = "max_height_ft", precision = 6, scale = 2)
    private BigDecimal maxHeightFt;

    // Mug only: units on hand
    @Column(name = "stock_quantity")
    private Integer stockQuantity;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public PrintMaterial() {}

    public Integer getMaterialId() { return materialId; }
    public void setMaterialId(Integer materialId) { this.materialId = materialId; }
    public PrintType getPrintType() { return printType; }
    public void setPrintType(PrintType printType) { this.printType = printType; }
    public String getMaterialName() { return materialName; }
    public void setMaterialName(String materialName) { this.materialName = materialName; }
    public String getSpecification() { return specification; }
    public void setSpecification(String specification) { this.specification = specification; }
    public String getUnitOfMeasure() { return unitOfMeasure; }
    public void setUnitOfMeasure(String unitOfMeasure) { this.unitOfMeasure = unitOfMeasure; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public BigDecimal getMinCharge() { return minCharge; }
    public void setMinCharge(BigDecimal minCharge) { this.minCharge = minCharge; }
    public BigDecimal getMinWidthFt() { return minWidthFt; }
    public void setMinWidthFt(BigDecimal minWidthFt) { this.minWidthFt = minWidthFt; }
    public BigDecimal getMaxWidthFt() { return maxWidthFt; }
    public void setMaxWidthFt(BigDecimal maxWidthFt) { this.maxWidthFt = maxWidthFt; }
    public BigDecimal getMinHeightFt() { return minHeightFt; }
    public void setMinHeightFt(BigDecimal minHeightFt) { this.minHeightFt = minHeightFt; }
    public BigDecimal getMaxHeightFt() { return maxHeightFt; }
    public void setMaxHeightFt(BigDecimal maxHeightFt) { this.maxHeightFt = maxHeightFt; }
    public Integer getStockQuantity() { return stockQuantity; }
    public void setStockQuantity(Integer stockQuantity) { this.stockQuantity = stockQuantity; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { this.isActive = active; }
}
