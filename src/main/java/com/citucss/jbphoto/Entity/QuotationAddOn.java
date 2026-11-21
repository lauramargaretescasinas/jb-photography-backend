package com.citucss.jbphoto.Entity;

import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "quotation_add_ons")
public class QuotationAddOn {

    @EmbeddedId
    private QuotationAddOnId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("quotationId")
    @JoinColumn(name = "quotation_id")
    private QuotationRequest quotationRequest;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("addOnId")
    @JoinColumn(name = "add_on_id")
    private PackageAddOn packageAddOn;

    @Column(name = "price_at_quotation", nullable = false, precision = 10, scale = 2)
    private BigDecimal priceAtQuotation;

    public QuotationAddOn() {}

    public QuotationAddOnId getId() { return id; }
    public void setId(QuotationAddOnId id) { this.id = id; }

    public QuotationRequest getQuotationRequest() { return quotationRequest; }
    public void setQuotationRequest(QuotationRequest quotationRequest) { this.quotationRequest = quotationRequest; }

    public PackageAddOn getPackageAddOn() { return packageAddOn; }
    public void setPackageAddOn(PackageAddOn packageAddOn) { this.packageAddOn = packageAddOn; }

    public BigDecimal getPriceAtQuotation() { return priceAtQuotation; }
    public void setPriceAtQuotation(BigDecimal priceAtQuotation) { this.priceAtQuotation = priceAtQuotation; }
}