package com.citucss.jbphoto.Entity;

import com.citucss.jbphoto.Enums.BookingStatus;
import com.citucss.jbphoto.Enums.BookingType;
import jakarta.persistence.*;

@Entity
@Table(name = "bookings")
public class Booking {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "booking_id")
    private int id;

    @OneToOne(optional = false)
    @JoinColumn(name = "service_id", nullable = false, unique = true)
    private ServiceRecord service;

    @Column(name = "reference_code", nullable = false, unique = true, length = 20)
    private String referenceCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "booking_type", nullable = false)
    private BookingType bookingType;

    @Column(name = "venue_details", length = 255)
    private String venueDetails;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingStatus status = BookingStatus.PENDING;

    @ManyToOne(optional = false)
    @JoinColumn(name = "slot_id", nullable = false)
    private TimeSlot slot;

    public Booking() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public ServiceRecord getService() { return service; }
    public void setService(ServiceRecord service) { this.service = service; }
    public String getReferenceCode() { return referenceCode; }
    public void setReferenceCode(String referenceCode) { this.referenceCode = referenceCode; }
    public BookingType getBookingType() { return bookingType; }
    public void setBookingType(BookingType bookingType) { this.bookingType = bookingType; }
    public String getVenueDetails() { return venueDetails; }
    public void setVenueDetails(String venueDetails) { this.venueDetails = venueDetails; }
    public BookingStatus getStatus() { return status; }
    public void setStatus(BookingStatus status) { this.status = status; }
    public TimeSlot getSlot() { return slot; }
    public void setSlot(TimeSlot slot) { this.slot = slot; }
}