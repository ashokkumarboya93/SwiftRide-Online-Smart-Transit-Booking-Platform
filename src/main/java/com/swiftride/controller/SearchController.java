package com.swiftride.controller;

import com.swiftride.dto.ApiResponse;
import com.swiftride.dto.RouteDTO;
import com.swiftride.dto.ScheduleDTO;
import com.swiftride.entity.Booking;
import com.swiftride.entity.Schedule;
import com.swiftride.exception.BadRequestException;
import com.swiftride.exception.ResourceNotFoundException;
import com.swiftride.mapper.EntityDtoMapper;
import com.swiftride.repository.BookingRepository;
import com.swiftride.repository.RouteRepository;
import com.swiftride.repository.ScheduleRepository;
import com.swiftride.service.RouteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
@Tag(name = "Public Search Controller", description = "Endpoints for searching routes, schedules, and active seats")
public class SearchController {

    private final ScheduleRepository scheduleRepository;
    private final RouteRepository routeRepository;
    private final BookingRepository bookingRepository;
    private final RouteService routeService;

    @GetMapping("/buses")
    @Operation(summary = "Search buses and schedules", description = "Search schedules by source, destination, and date with filtering and sorting")
    public ResponseEntity<ApiResponse<List<ScheduleDTO>>> searchBuses(
            @RequestParam String source,
            @RequestParam String destination,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String busType,
            @RequestParam(required = false) Double minPrice,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(required = false) String sortBy
    ) {
        if (source == null || destination == null || date == null) {
            throw new BadRequestException("Source, destination, and travel date are required.");
        }

        // Fetch schedules
        List<Schedule> schedules = scheduleRepository.searchSchedules(source, destination, date);

        // Apply filters
        List<ScheduleDTO> dtos = schedules.stream()
                .map(EntityDtoMapper::toScheduleDTO)
                .filter(s -> busType == null || busType.trim().isEmpty() || s.getBus().getBusType().equalsIgnoreCase(busType.trim()))
                .filter(s -> minPrice == null || s.getTicketPrice() >= minPrice)
                .filter(s -> maxPrice == null || s.getTicketPrice() <= maxPrice)
                .collect(Collectors.toList());

        // Sort schedules
        if (sortBy != null && !sortBy.trim().isEmpty()) {
            switch (sortBy.toLowerCase()) {
                case "price_asc":
                    dtos.sort(Comparator.comparing(ScheduleDTO::getTicketPrice));
                    break;
                case "price_desc":
                    dtos.sort(Comparator.comparing(ScheduleDTO::getTicketPrice).reversed());
                    break;
                case "departure_asc":
                    dtos.sort(Comparator.comparing(ScheduleDTO::getDepartureTime));
                    break;
                case "seats_desc":
                    dtos.sort(Comparator.comparing(ScheduleDTO::getAvailableSeats).reversed());
                    break;
                default:
                    // default sorting (by departure time)
                    dtos.sort(Comparator.comparing(ScheduleDTO::getDepartureTime));
                    break;
            }
        } else {
            dtos.sort(Comparator.comparing(ScheduleDTO::getDepartureTime));
        }

        return ResponseEntity.ok(ApiResponse.success("Search completed. Found " + dtos.size() + " matches.", dtos));
    }

    @GetMapping("/buses/{scheduleId}")
    @Operation(summary = "Get schedule details with seat layout", description = "Retrieve bus and route details along with currently booked and available seats")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getScheduleDetails(@PathVariable Long scheduleId) {
        Schedule schedule = scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule not found with ID: " + scheduleId));

        ScheduleDTO scheduleDTO = EntityDtoMapper.toScheduleDTO(schedule);

        // Find currently booked seat numbers for this active schedule
        List<Booking> activeBookings = bookingRepository.findByScheduleIdAndBookingStatus(scheduleId, "BOOKED");
        List<String> bookedSeats = new ArrayList<>();
        for (Booking booking : activeBookings) {
            if (booking.getSeatNumbers() != null) {
                bookedSeats.addAll(Arrays.asList(booking.getSeatNumbers().split(",")));
            }
        }
        
        // Clean whitespaces in seat numbers
        bookedSeats = bookedSeats.stream().map(String::trim).collect(Collectors.toList());

        Map<String, Object> response = new HashMap<>();
        response.put("schedule", scheduleDTO);
        response.put("totalSeats", schedule.getBus().getTotalSeats());
        response.put("bookedSeats", bookedSeats);

        return ResponseEntity.ok(ApiResponse.success("Schedule details and seats retrieved", response));
    }

    @GetMapping("/routes/popular")
    @Operation(summary = "Get popular routes", description = "Retrieve list of popular routes for landing page display")
    public ResponseEntity<ApiResponse<List<RouteDTO>>> getPopularRoutes() {
        List<RouteDTO> popular = routeRepository.findAll().stream()
                .limit(4)
                .map(EntityDtoMapper::toRouteDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success("Popular routes retrieved", popular));
    }

    @GetMapping("/routes/sources")
    @Operation(summary = "Get all distinct source cities", description = "Retrieve a list of cities where bus travel departs from")
    public ResponseEntity<ApiResponse<List<String>>> getSourceCities() {
        return ResponseEntity.ok(ApiResponse.success("Source cities retrieved", routeService.getSourceCities()));
    }

    @GetMapping("/routes/destinations")
    @Operation(summary = "Get all distinct destination cities", description = "Retrieve a list of cities where bus travel arrives")
    public ResponseEntity<ApiResponse<List<String>>> getDestinationCities() {
        return ResponseEntity.ok(ApiResponse.success("Destination cities retrieved", routeService.getDestinationCities()));
    }
}
