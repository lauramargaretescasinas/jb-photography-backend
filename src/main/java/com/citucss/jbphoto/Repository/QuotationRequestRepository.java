package com.citucss.jbphoto.Repository;

import com.citucss.jbphoto.Entity.QuotationRequest;
import com.citucss.jbphoto.Enums.QuotationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface QuotationRequestRepository extends JpaRepository<QuotationRequest, Integer> {
    Optional<QuotationRequest> findByReferenceCode(String referenceCode);
    List<QuotationRequest> findByStatusOrderBySubmittedAtDesc(QuotationStatus status);
    List<QuotationRequest> findAllByOrderBySubmittedAtDesc();
    boolean existsByPhotographyPackagePackageId(Integer packageId);
    boolean existsByPhotographyPackagePackageIdAndStatus(Integer packageId, QuotationStatus status);
}
