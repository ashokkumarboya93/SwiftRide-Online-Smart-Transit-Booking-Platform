package com.swiftride.controller;

import com.swiftride.dto.ApiResponse;
import com.swiftride.dto.BusDTO;
import com.swiftride.service.BusService;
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
@RequestMapping("/api/admin/buses")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Bus Controller", description = "Endpoints for administrator bus fleet management")
public class AdminBusController {

    private final BusService busService;

    @PostMapping
    @Operation(summary = "Add a new bus", description = "Register a new bus in the system")
    public ResponseEntity<ApiResponse<BusDTO>> createBus(@Valid @RequestBody BusDTO busDTO) {
        BusDTO created = busService.createBus(busDTO);
        return ResponseEntity.ok(ApiResponse.success("Bus created successfully", created));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update bus details", description = "Modify details of an existing bus")
    public ResponseEntity<ApiResponse<BusDTO>> updateBus(
            @PathVariable Long id,
            @Valid @RequestBody BusDTO busDTO
    ) {
        BusDTO updated = busService.updateBus(id, busDTO);
        return ResponseEntity.ok(ApiResponse.success("Bus updated successfully", updated));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a bus", description = "Remove a bus from the fleet repository")
    public ResponseEntity<ApiResponse<String>> deleteBus(@PathVariable Long id) {
        busService.deleteBus(id);
        return ResponseEntity.ok(ApiResponse.success("Bus deleted successfully", "Deleted bus with ID: " + id));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Toggle bus status", description = "Enable or disable a bus for scheduling operations")
    public ResponseEntity<ApiResponse<BusDTO>> updateStatus(
            @PathVariable Long id,
            @RequestParam String status
    ) {
        BusDTO updated = busService.updateBusStatus(id, status);
        return ResponseEntity.ok(ApiResponse.success("Bus status updated to " + status, updated));
    }

    @GetMapping
    @Operation(summary = "List buses", description = "Get a paginated, filterable, and searchable list of buses")
    public ResponseEntity<ApiResponse<Page<BusDTO>>> getAllBuses(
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
        Page<BusDTO> buses = busService.getAllBuses(query, pageable);
        return ResponseEntity.ok(ApiResponse.success("Buses retrieved successfully", buses));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get bus by ID", description = "Retrieve details for a single bus")
    public ResponseEntity<ApiResponse<BusDTO>> getBusById(@PathVariable Long id) {
        BusDTO bus = busService.getBusById(id);
        return ResponseEntity.ok(ApiResponse.success("Bus details retrieved successfully", bus));
    }
}
