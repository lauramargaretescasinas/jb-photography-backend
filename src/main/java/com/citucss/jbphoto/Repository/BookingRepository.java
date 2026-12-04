package com.citucss.jbphoto.Repository;

import com.citucss.jbphoto.Entity.Booking;
import com.citucss.jbphoto.Enums.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, Integer> {
    @Query("select count(b) from Booking b where b.service.contactNumber = :contact and b.status = :status")
    long countByContactAndStatus(@Param("contact") String contact, @Param("status") BookingStatus status);

    Optional<Booking> findByReferenceCode(String referenceCode);
    boolean existsBySlotId(int slotId);
    List<Booking> findAllByOrderByServiceCreatedAtDesc();
    List<Booking> findByStatusOrderByServiceCreatedAtDesc(BookingStatus status);
}