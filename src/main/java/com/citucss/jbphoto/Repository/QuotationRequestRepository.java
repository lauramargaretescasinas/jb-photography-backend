package com.citucss.jbphoto.Repository;

import com.citucss.jbphoto.Entity.QuotationRequest;
import com.citucss.jbphoto.Enums.QuotationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface QuotationRequestRepository extends JpaRepository<QuotationRequest, Integer> {

    // Case-insensitive, so Q-0001 and q-0001 both work (clients copy the code by hand)
    Optional<QuotationRequest> findByReferenceCodeIgnoreCase(String referenceCode);

    // The submitted date now lives in services.created_at, so we sort by service.createdAt
    List<QuotationRequest> findByStatusOrderByServiceCreatedAtDesc(QuotationStatus status);

    List<QuotationRequest> findAllByOrderByServiceCreatedAtDesc();

    boolean existsByPhotographyPackagePackageId(Integer packageId);

    boolean existsByPhotographyPackagePackageIdAndStatus(Integer packageId, QuotationStatus status);

    long countByPhotographyPackagePackageIdAndStatus(Integer packageId, QuotationStatus status);
}