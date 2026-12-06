package com.citucss.jbphoto.Repository;

import com.citucss.jbphoto.Entity.PackageAddOn;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PackageAddOnRepository extends JpaRepository<PackageAddOn, Integer> {
    List<PackageAddOn> findByPhotographyPackagePackageIdAndIsActiveTrue(Integer packageId);
    List<PackageAddOn> findByPhotographyPackagePackageId(Integer packageId);
    List<PackageAddOn> findByPhotographyPackagePackageIdOrderByAddOnIdAsc(Integer packageId);
    List<PackageAddOn> findByPhotographyPackagePackageIdAndIsActiveTrueOrderByAddOnIdAsc(Integer packageId);
}
