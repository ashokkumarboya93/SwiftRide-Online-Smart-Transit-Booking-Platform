package com.swiftride.mapper;

import com.swiftride.dto.*;
import com.swiftride.entity.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class EntityDtoMapper {

    private EntityDtoMapper() {}

    public static UserDTO toUserDTO(User user) {
        if (user == null) return null;
        return UserDTO.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .role(user.getRole())
                .profileImage(user.getProfileImage())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }

    public static BusDTO toBusDTO(Bus bus) {
        if (bus == null) return null;
        return BusDTO.builder()
                .id(bus.getId())
                .busName(bus.getBusName())
                .busNumber(bus.getBusNumber())
                .operatorName(bus.getOperatorName())
                .busType(bus.getBusType())
                .totalSeats(bus.getTotalSeats())
                .amenities(bus.getAmenities())
                .status(bus.getStatus())
                .createdAt(bus.getCreatedAt())
                .build();
    }

    public static Bus toBusEntity(BusDTO dto) {
        if (dto == null) return null;
        return Bus.builder()
                .id(dto.getId())
                .busName(dto.getBusName())
                .busNumber(dto.getBusNumber())
                .operatorName(dto.getOperatorName())
                .busType(dto.getBusType())
                .totalSeats(dto.getTotalSeats())
                .amenities(dto.getAmenities())
                .status(dto.getStatus() != null ? dto.getStatus() : "ACTIVE")
                .build();
    }

    public static RouteDTO toRouteDTO(Route route) {
        if (route == null) return null;
        return RouteDTO.builder()
                .id(route.getId())
                .sourceCity(route.getSourceCity())
                .destinationCity(route.getDestinationCity())
                .distance(route.getDistance())
                .duration(route.getDuration())
                .status(route.getStatus())
                .build();
    }

    public static Route toRouteEntity(RouteDTO dto) {
        if (dto == null) return null;
        return Route.builder()
                .id(dto.getId())
                .sourceCity(dto.getSourceCity())
                .destinationCity(dto.getDestinationCity())
                .distance(dto.getDistance())
                .duration(dto.getDuration())
                .status(dto.getStatus() != null ? dto.getStatus() : "ACTIVE")
                .build();
    }

    public static ScheduleDTO toScheduleDTO(Schedule schedule) {
        if (schedule == null) return null;
        return ScheduleDTO.builder()
                .id(schedule.getId())
                .busId(schedule.getBus() != null ? schedule.getBus().getId() : null)
                .bus(toBusDTO(schedule.getBus()))
                .routeId(schedule.getRoute() != null ? schedule.getRoute().getId() : null)
                .route(toRouteDTO(schedule.getRoute()))
                .travelDate(schedule.getTravelDate())
                .departureTime(schedule.getDepartureTime())
                .arrivalTime(schedule.getArrivalTime())
                .ticketPrice(schedule.getTicketPrice())
                .availableSeats(schedule.getAvailableSeats())
                .boardingPoint(schedule.getBoardingPoint())
                .droppingPoint(schedule.getDroppingPoint())
                .status(schedule.getStatus())
                .build();
    }

    public static Schedule toScheduleEntity(ScheduleDTO dto, Bus bus, Route route) {
        if (dto == null) return null;
        return Schedule.builder()
                .id(dto.getId())
                .bus(bus)
                .route(route)
                .travelDate(dto.getTravelDate())
                .departureTime(dto.getDepartureTime())
                .arrivalTime(dto.getArrivalTime())
                .ticketPrice(dto.getTicketPrice())
                .availableSeats(dto.getAvailableSeats() != null ? dto.getAvailableSeats() : (bus != null ? bus.getTotalSeats() : 0))
                .boardingPoint(dto.getBoardingPoint())
                .droppingPoint(dto.getDroppingPoint())
                .status(dto.getStatus() != null ? dto.getStatus() : "ACTIVE")
                .build();
    }

    public static BookingDTO toBookingDTO(Booking booking, boolean isCancellable) {
        if (booking == null) return null;

        List<String> seats = booking.getSeatNumbers() != null 
                ? Arrays.asList(booking.getSeatNumbers().split(",")) 
                : Collections.emptyList();

        List<PassengerDetail> passengers = new ArrayList<>();
        if (booking.getPassengerNames() != null) {
            String[] names = booking.getPassengerNames().split(",");
            String[] ages = booking.getPassengerAges() != null ? booking.getPassengerAges().split(",") : new String[0];
            String[] genders = booking.getPassengerGenders() != null ? booking.getPassengerGenders().split(",") : new String[0];
            
            for (int i = 0; i < names.length; i++) {
                String name = names[i];
                int age = (i < ages.length) ? Integer.parseInt(ages[i].trim()) : 0;
                String gender = (i < genders.length) ? genders[i].trim() : "";
                String seat = (i < seats.size()) ? seats.get(i).trim() : "";
                
                passengers.add(PassengerDetail.builder()
                        .name(name)
                        .age(age)
                        .gender(gender)
                        .seatNumber(seat)
                        .build());
            }
        }

        return BookingDTO.builder()
                .id(booking.getId())
                .bookingReference(booking.getBookingReference())
                .user(toUserDTO(booking.getUser()))
                .schedule(toScheduleDTO(booking.getSchedule()))
                .seatNumbers(seats)
                .passengers(passengers)
                .bookingStatus(booking.getBookingStatus())
                .totalAmount(booking.getTotalAmount())
                .bookingTime(booking.getBookingTime())
                .cancellable(isCancellable)
                .build();
    }
}
