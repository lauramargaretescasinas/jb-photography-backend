package com.citucss.jbphoto.Repository;

import com.citucss.jbphoto.Entity.QuotationAddOn;
import com.citucss.jbphoto.Entity.QuotationAddOnId;
import com.citucss.jbphoto.Enums.QuotationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface QuotationAddOnRepository extends JpaRepository<QuotationAddOn, QuotationAddOnId> {
    List<QuotationAddOn> findByQuotationRequestQuotationId(Integer quotationId);
    boolean existsByPackageAddOnAddOnId(Integer addOnId);
    boolean existsByPackageAddOnAddOnIdAndQuotationRequestStatus(Integer addOnId, QuotationStatus status);
    long countByPackageAddOnAddOnIdAndQuotationRequestStatus(Integer addOnId, QuotationStatus status);
}
