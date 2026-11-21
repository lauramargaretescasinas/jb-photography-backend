package com.citucss.jbphoto.Entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class QuotationAddOnId implements Serializable {

    @Column(name = "quotation_id")
    private Integer quotationId;

    @Column(name = "add_on_id")
    private Integer addOnId;

    public QuotationAddOnId() {}

    public QuotationAddOnId(Integer quotationId, Integer addOnId) {
        this.quotationId = quotationId;
        this.addOnId = addOnId;
    }

    public Integer getQuotationId() { return quotationId; }
    public void setQuotationId(Integer quotationId) { this.quotationId = quotationId; }

    public Integer getAddOnId() { return addOnId; }
    public void setAddOnId(Integer addOnId) { this.addOnId = addOnId; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof QuotationAddOnId that)) return false;
        return Objects.equals(quotationId, that.quotationId)
                && Objects.equals(addOnId, that.addOnId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(quotationId, addOnId);
    }
}