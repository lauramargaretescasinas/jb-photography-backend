package com.citucss.jbphoto.Repository;

import com.citucss.jbphoto.Entity.ServiceRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceRecordRepository extends JpaRepository<ServiceRecord, Integer> {
}