package com.swiftride.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleDTO {
    private Long id;

    @NotNull(message = "Bus ID is required")
    private Long busId;
    
    private BusDTO bus;

    @NotNull(message = "Route ID is required")
    private Long routeId;
    
    private RouteDTO route;

    @NotNull(message = "Travel date is required")
    private LocalDate travelDate;

    @NotNull(message = "Departure time is required")
    private LocalTime departureTime;

    @NotNull(message = "Arrival time is required")
    private LocalTime arrivalTime;

    @NotNull(message = "Ticket price is required")
    @Min(value = 1, message = "Ticket price must be positive")
    private Double ticketPrice;

    private Integer availableSeats;
    
    private String boardingPoint;
    private String droppingPoint;
    
    private String status;
}
