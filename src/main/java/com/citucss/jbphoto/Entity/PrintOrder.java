package com.citucss.jbphoto.Entity;

import com.citucss.jbphoto.Enums.PrintOrderStatus;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "print_orders")
public class PrintOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "print_order_id")
    private Integer printOrderId;

    @Column(name = "reference_code", nullable = false, unique = true, length = 20)
    private String referenceCode;

    @Column(name = "client_name", nullable = false, length = 100)
    private String clientName;

    @Column(name = "contact_number", nullable = false, length = 20)
    private String contactNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "material_id", nullable = false)
    private PrintMaterial material;

    // Null for mug orders
    @Column(name = "width_ft", precision = 6, scale = 2)
    private BigDecimal widthFt;

    @Column(name = "height_ft", precision = 6, scale = 2)
    private BigDecimal heightFt;

    @Column(nullable = false)
    private Integer quantity;

    // Snapshot of the material's rate (per sq ft or per piece) at the time of ordering
    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "total_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalPrice;

    @Column(name = "special_instructions", columnDefinition = "TEXT")
    private String specialInstructions;

    // Stored file name of the uploaded artwork (NOT in the original ERD)
    @Column(name = "artwork_path", nullable = false, length = 100)
    private String artworkPath;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PrintOrderStatus status = PrintOrderStatus.RECEIVED;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "processed_by")
    private Admin processedBy;

    @Column(name = "ordered_at", nullable = false)
    private LocalDateTime orderedAt;

    public PrintOrder() {}

    public Integer getPrintOrderId() { return printOrderId; }
    public void setPrintOrderId(Integer printOrderId) { this.printOrderId = printOrderId; }
    public String getReferenceCode() { return referenceCode; }
    public void setReferenceCode(String referenceCode) { this.referenceCode = referenceCode; }
    public String getClientName() { return clientName; }
    public void setClientName(String clientName) { this.clientName = clientName; }
    public String getContactNumber() { return contactNumber; }
    public void setContactNumber(String contactNumber) { this.contactNumber = contactNumber; }
    public PrintMaterial getMaterial() { return material; }
    public void setMaterial(PrintMaterial material) { this.material = material; }
    public BigDecimal getWidthFt() { return widthFt; }
    public void setWidthFt(BigDecimal widthFt) { this.widthFt = widthFt; }
    public BigDecimal getHeightFt() { return heightFt; }
    public void setHeightFt(BigDecimal heightFt) { this.heightFt = heightFt; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public BigDecimal getTotalPrice() { return totalPrice; }
    public void setTotalPrice(BigDecimal totalPrice) { this.totalPrice = totalPrice; }
    public String getSpecialInstructions() { return specialInstructions; }
    public void setSpecialInstructions(String specialInstructions) { this.specialInstructions = specialInstructions; }
    public String getArtworkPath() { return artworkPath; }
    public void setArtworkPath(String artworkPath) { this.artworkPath = artworkPath; }
    public PrintOrderStatus getStatus() { return status; }
    public void setStatus(PrintOrderStatus status) { this.status = status; }
    public Admin getProcessedBy() { return processedBy; }
    public void setProcessedBy(Admin processedBy) { this.processedBy = processedBy; }
    public LocalDateTime getOrderedAt() { return orderedAt; }
    public void setOrderedAt(LocalDateTime orderedAt) { this.orderedAt = orderedAt; }
}
