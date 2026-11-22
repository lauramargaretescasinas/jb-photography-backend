package com.citucss.jbphoto.Repository;

import com.citucss.jbphoto.Entity.PrintMaterial;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PrintMaterialRepository extends JpaRepository<PrintMaterial, Integer> {
    List<PrintMaterial> findByIsActiveTrueOrderByPrintTypeAscMaterialNameAsc();
    List<PrintMaterial> findAllByOrderByPrintTypeAscMaterialNameAsc();

    // Locks the row so two orders cannot take the same mug stock
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from PrintMaterial m where m.materialId = :id")
    Optional<PrintMaterial> findByIdForUpdate(@Param("id") Integer id);
}
