package com.swiftride.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * Booking entity representing a user's bus ticket booking.
 */
@Entity
@Table(name = "bookings")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "booking_reference", nullable = false, unique = true)
    private String bookingReference;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "schedule_id", nullable = false)
    private Schedule schedule;

    @Column(name = "seat_numbers", nullable = false)
    private String seatNumbers;

    @Column(name = "passenger_names", columnDefinition = "TEXT")
    private String passengerNames;

    @Column(name = "passenger_ages")
    private String passengerAges;

    @Column(name = "passenger_genders")
    private String passengerGenders;

    @Column(name = "booking_status", nullable = false)
    @Builder.Default
    private String bookingStatus = "BOOKED";

    @Column(name = "total_amount", nullable = false)
    private Double totalAmount;

    @CreationTimestamp
    @Column(name = "booking_time", updatable = false)
    private LocalDateTime bookingTime;
}
