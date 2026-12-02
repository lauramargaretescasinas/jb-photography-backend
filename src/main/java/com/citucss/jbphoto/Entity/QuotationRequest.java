package com.citucss.jbphoto.Entity;

import com.citucss.jbphoto.Enums.QuotationStatus;
import jakarta.persistence.*;

import java.math.BigDecimal;

/**
 * Objective 2 child table. The data shared with bookings and print orders
 * (client name, contact number, admin remarks, handled_by, created_at)
 * lives in the services table and is reached through {@link #service}.
 */
@Entity
@Table(name = "quotation_requests")
public class QuotationRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "quotation_id")
    private Integer quotationId;

    // One-to-one link to the shared services row (service_id is unique here)
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_id", nullable = false, unique = true)
    private ServiceRecord service;

    // Own reference code with the Q prefix, for example Q-0007
    @Column(name = "reference_code", unique = true, nullable = false)
    private String referenceCode;

    private String organization;

    private String email;

    // Notes written by the client when submitting (admin remarks live in services.remarks)
    @Column(name = "client_notes", columnDefinition = "TEXT")
    private String clientNotes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "package_id", nullable = false)
    private PhotographyPackage photographyPackage;

    @Column(nullable = false)
    private Integer headcount;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    @Column(name = "discount_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal discountAmount;

    // The system's estimate at submission time
    @Column(name = "estimated_total", nullable = false, precision = 10, scale = 2)
    private BigDecimal estimatedTotal;

    // The price confirmed by the admin (empty until the request is Quoted)
    @Column(name = "final_price", precision = 10, scale = 2)
    private BigDecimal finalPrice;

    // Status stays here because each service type has its own status list
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private QuotationStatus status;

    public QuotationRequest() {}

    public Integer getQuotationId() { return quotationId; }
    public void setQuotationId(Integer quotationId) { this.quotationId = quotationId; }

    public ServiceRecord getService() { return service; }
    public void setService(ServiceRecord service) { this.service = service; }

    public String getReferenceCode() { return referenceCode; }
    public void setReferenceCode(String referenceCode) { this.referenceCode = referenceCode; }

    public String getOrganization() { return organization; }
    public void setOrganization(String organization) { this.organization = organization; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getClientNotes() { return clientNotes; }
    public void setClientNotes(String clientNotes) { this.clientNotes = clientNotes; }

    public PhotographyPackage getPhotographyPackage() { return photographyPackage; }
    public void setPhotographyPackage(PhotographyPackage photographyPackage) { this.photographyPackage = photographyPackage; }

    public Integer getHeadcount() { return headcount; }
    public void setHeadcount(Integer headcount) { this.headcount = headcount; }

    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }

    public BigDecimal getDiscountAmount() { return discountAmount; }
    public void setDiscountAmount(BigDecimal discountAmount) { this.discountAmount = discountAmount; }

    public BigDecimal getEstimatedTotal() { return estimatedTotal; }
    public void setEstimatedTotal(BigDecimal estimatedTotal) { this.estimatedTotal = estimatedTotal; }

    public BigDecimal getFinalPrice() { return finalPrice; }
    public void setFinalPrice(BigDecimal finalPrice) { this.finalPrice = finalPrice; }

    public QuotationStatus getStatus() { return status; }
    public void setStatus(QuotationStatus status) { this.status = status; }
}