package com.citucss.jbphoto.Repository;

import com.citucss.jbphoto.Entity.PhotographyPackage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PhotographyPackageRepository extends JpaRepository<PhotographyPackage, Integer> {
    List<PhotographyPackage> findByIsActiveTrue();
    boolean existsByPackageNameIgnoreCase(String packageName);
    boolean existsByPackageNameIgnoreCaseAndPackageIdNot(String packageName, Integer packageId);
    List<PhotographyPackage> findByIsActiveTrueOrderByPackageIdAsc();
}
