package com.citucss.jbphoto.Repository;

import com.citucss.jbphoto.Entity.TimeSlot;
import com.citucss.jbphoto.Enums.SlotStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface TimeSlotRepository extends JpaRepository<TimeSlot, Integer> {

    @Query("select t from TimeSlot t where t.slotDate >= :from and t.status = :status order by t.slotDate, t.startTime")
    List<TimeSlot> findUpcomingByStatus(@Param("from") LocalDate from, @Param("status") SlotStatus status);

    List<TimeSlot> findBySlotDateAndStatusOrderByStartTime(LocalDate date, SlotStatus status);

    List<TimeSlot> findAllByOrderBySlotDateAscStartTimeAsc();

    @Query("select count(t) from TimeSlot t where t.slotDate = :date and t.startTime < :end and t.endTime > :start and t.id <> :excludeId")
    long countOverlaps(@Param("date") LocalDate date, @Param("start") LocalTime start,
                       @Param("end") LocalTime end, @Param("excludeId") int excludeId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from TimeSlot t where t.id = :id")
    Optional<TimeSlot> findByIdForUpdate(@Param("id") int id);
}