package com.citucss.jbphoto.Repository;

import com.citucss.jbphoto.Entity.PrintOrder;
import com.citucss.jbphoto.Enums.PrintOrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PrintOrderRepository extends JpaRepository<PrintOrder, Integer> {

    @EntityGraph(attributePaths = {"material", "processedBy"})
    Optional<PrintOrder> findByReferenceCode(String referenceCode);

    // Used for status changes so two admins cannot advance the same order at once
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from PrintOrder o where o.referenceCode = :code")
    Optional<PrintOrder> findByReferenceCodeForUpdate(@Param("code") String code);

    @EntityGraph(attributePaths = {"material", "processedBy"})
    List<PrintOrder> findAllByOrderByOrderedAtDesc();

    @EntityGraph(attributePaths = {"material", "processedBy"})
    List<PrintOrder> findByStatusOrderByOrderedAtDesc(PrintOrderStatus status);

    boolean existsByMaterialMaterialId(Integer materialId);
}
