package com.citucss.jbphoto.Repository;

import com.citucss.jbphoto.Entity.Booking;
import com.citucss.jbphoto.Enums.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Integer> {
    Optional<Booking> findByReferenceCode(String referenceCode);
    boolean existsBySlotId(int slotId);
    List<Booking> findAllByOrderByServiceCreatedAtDesc();
    List<Booking> findByStatusOrderByServiceCreatedAtDesc(BookingStatus status);
}