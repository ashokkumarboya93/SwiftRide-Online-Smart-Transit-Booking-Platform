package com.swiftride.controller;

import com.swiftride.dto.ApiResponse;
import com.swiftride.dto.RouteDTO;
import com.swiftride.service.RouteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/routes")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Route Controller", description = "Endpoints for administrator route configuration")
public class AdminRouteController {

    private final RouteService routeService;

    @PostMapping
    @Operation(summary = "Create a route", description = "Add a new route with source, destination, distance, and duration")
    public ResponseEntity<ApiResponse<RouteDTO>> createRoute(@Valid @RequestBody RouteDTO routeDTO) {
        RouteDTO created = routeService.createRoute(routeDTO);
        return ResponseEntity.ok(ApiResponse.success("Route created successfully", created));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update route", description = "Modify details of an existing route")
    public ResponseEntity<ApiResponse<RouteDTO>> updateRoute(
            @PathVariable Long id,
            @Valid @RequestBody RouteDTO routeDTO
    ) {
        RouteDTO updated = routeService.updateRoute(id, routeDTO);
        return ResponseEntity.ok(ApiResponse.success("Route updated successfully", updated));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete route", description = "Delete a route from the system")
    public ResponseEntity<ApiResponse<String>> deleteRoute(@PathVariable Long id) {
        routeService.deleteRoute(id);
        return ResponseEntity.ok(ApiResponse.success("Route deleted successfully", "Deleted route with ID: " + id));
    }

    @GetMapping
    @Operation(summary = "Get all routes", description = "Retrieve a paginated, filterable, and searchable list of routes")
    public ResponseEntity<ApiResponse<Page<RouteDTO>>> getAllRoutes(
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "desc") String direction
    ) {
        Sort sort = direction.equalsIgnoreCase("desc") 
                ? Sort.by(sortBy).descending() 
                : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        Page<RouteDTO> routes = routeService.getAllRoutes(query, pageable);
        return ResponseEntity.ok(ApiResponse.success("Routes retrieved successfully", routes));
    }
}
