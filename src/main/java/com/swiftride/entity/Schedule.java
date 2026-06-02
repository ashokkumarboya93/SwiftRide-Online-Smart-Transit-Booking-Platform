package com.swiftride.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Schedule entity representing a bus schedule on a specific route and date.
 */
@Entity
@Table(name = "schedules")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Schedule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "bus_id", nullable = false)
    private Bus bus;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "route_id", nullable = false)
    private Route route;

    @NotNull(message = "Travel date is required")
    @Column(name = "travel_date", nullable = false)
    private LocalDate travelDate;

    @NotNull(message = "Departure time is required")
    @Column(name = "departure_time", nullable = false)
    private LocalTime departureTime;

    @NotNull(message = "Arrival time is required")
    @Column(name = "arrival_time", nullable = false)
    private LocalTime arrivalTime;

    @NotNull(message = "Ticket price is required")
    @Min(value = 1, message = "Ticket price must be positive")
    @Column(name = "ticket_price", nullable = false)
    private Double ticketPrice;

    @NotNull(message = "Available seats is required")
    @Min(value = 0)
    @Column(name = "available_seats", nullable = false)
    private Integer availableSeats;

    @Column(name = "boarding_point")
    private String boardingPoint;

    @Column(name = "dropping_point")
    private String droppingPoint;

    @Column(nullable = false)
    @Builder.Default
    private String status = "ACTIVE";
}
