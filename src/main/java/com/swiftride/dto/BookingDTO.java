package com.swiftride.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingDTO {
    private Long id;
    private String bookingReference;
    private UserDTO user;
    private ScheduleDTO schedule;
    private List<String> seatNumbers;
    private List<PassengerDetail> passengers;
    private String bookingStatus;
    private Double totalAmount;
    private LocalDateTime bookingTime;
    private boolean cancellable;
}
