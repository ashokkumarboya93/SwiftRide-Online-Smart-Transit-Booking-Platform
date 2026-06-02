package com.swiftride.controller;

import com.swiftride.dto.ApiResponse;
import com.swiftride.dto.BookingDTO;
import com.swiftride.dto.DashboardStats;
import com.swiftride.entity.AuditLog;
import com.swiftride.repository.*;
import com.swiftride.service.BookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Core Controller", description = "Endpoints for administrator analytics dashboard, bookings and system audit logs")
public class AdminController {

    private final BookingRepository bookingRepository;
    private final RouteRepository routeRepository;
    private final BusRepository busRepository;
    private final AuditLogRepository auditLogRepository;
    private final BookingService bookingService;

    @GetMapping("/dashboard")
    @Operation(summary = "Get admin dashboard statistics", description = "Retrieve summary metrics and charts trend data for dashboard widgets")
    public ResponseEntity<ApiResponse<DashboardStats>> getDashboardStats() {
        long totalBookings = bookingRepository.count();
        Double totalRev = bookingRepository.calculateTotalRevenue();
        double totalRevenue = totalRev != null ? totalRev : 0.0;
        long totalRoutes = routeRepository.count();
        long totalBuses = busRepository.count();

        // 1. Bookings Trend
        List<Object[]> bookingsTrendRaw = bookingRepository.getMonthlyBookingsTrend();
        List<Map<String, Object>> bookingsTrend = new ArrayList<>();
        for (Object[] row : bookingsTrendRaw) {
            Map<String, Object> map = new HashMap<>();
            map.put("month", row[0]);
            map.put("count", row[1]);
            bookingsTrend.add(map);
        }

        // 2. Route Popularity
        List<Object[]> routePopularityRaw = bookingRepository.getRoutePopularityTrend();
        List<Map<String, Object>> routePopularity = new ArrayList<>();
        for (Object[] row : routePopularityRaw) {
            Map<String, Object> map = new HashMap<>();
            map.put("route", row[0]);
            map.put("count", row[1]);
            routePopularity.add(map);
        }

        // 3. Revenue Trend
        List<Object[]> revenueTrendRaw = bookingRepository.getMonthlyRevenueTrend();
        List<Map<String, Object>> revenueTrend = new ArrayList<>();
        for (Object[] row : revenueTrendRaw) {
            Map<String, Object> map = new HashMap<>();
            map.put("month", row[0]);
            map.put("revenue", row[1]);
            revenueTrend.add(map);
        }

        DashboardStats stats = DashboardStats.builder()
                .totalBookings(totalBookings)
                .totalRevenue(totalRevenue)
                .totalRoutes(totalRoutes)
                .totalBuses(totalBuses)
                .bookingsTrend(bookingsTrend)
                .routePopularity(routePopularity)
                .revenueTrend(revenueTrend)
                .build();

        return ResponseEntity.ok(ApiResponse.success("Dashboard statistics loaded", stats));
    }

    @GetMapping("/bookings")
    @Operation(summary = "List all bookings", description = "Retrieve paginated list of all bookings in the system with filter capabilities")
    public ResponseEntity<ApiResponse<Page<BookingDTO>>> getAllBookings(
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "bookingTime") String sortBy,
            @RequestParam(defaultValue = "desc") String direction
    ) {
        Sort sort = direction.equalsIgnoreCase("desc") 
                ? Sort.by(sortBy).descending() 
                : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        Page<BookingDTO> bookings = bookingService.getAllBookingsAdmin(query, pageable);
        return ResponseEntity.ok(ApiResponse.success("Bookings retrieved successfully", bookings));
    }

    @GetMapping("/audit-logs")
    @Operation(summary = "Get audit logs", description = "Retrieve a list of administrative and system action records")
    public ResponseEntity<ApiResponse<Page<AuditLog>>> getAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        Page<AuditLog> logs = auditLogRepository.findAllByOrderByTimestampDesc(pageable);
        return ResponseEntity.ok(ApiResponse.success("Audit logs retrieved successfully", logs));
    }
}
