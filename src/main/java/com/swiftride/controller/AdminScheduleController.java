package com.swiftride.controller;

import com.swiftride.dto.ApiResponse;
import com.swiftride.dto.ScheduleDTO;
import com.swiftride.service.ScheduleService;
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
@RequestMapping("/api/admin/schedules")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Schedule Controller", description = "Endpoints for administrator scheduling management")
public class AdminScheduleController {

    private final ScheduleService scheduleService;

    @PostMapping
    @Operation(summary = "Create a schedule", description = "Schedule an existing bus on a specific route for a specific date/time")
    public ResponseEntity<ApiResponse<ScheduleDTO>> createSchedule(@Valid @RequestBody ScheduleDTO scheduleDTO) {
        ScheduleDTO created = scheduleService.createSchedule(scheduleDTO);
        return ResponseEntity.ok(ApiResponse.success("Schedule created successfully", created));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update schedule", description = "Modify details of an existing schedule")
    public ResponseEntity<ApiResponse<ScheduleDTO>> updateSchedule(
            @PathVariable Long id,
            @Valid @RequestBody ScheduleDTO scheduleDTO
    ) {
        ScheduleDTO updated = scheduleService.updateSchedule(id, scheduleDTO);
        return ResponseEntity.ok(ApiResponse.success("Schedule updated successfully", updated));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete schedule", description = "Delete a schedule from the system")
    public ResponseEntity<ApiResponse<String>> deleteSchedule(@PathVariable Long id) {
        scheduleService.deleteSchedule(id);
        return ResponseEntity.ok(ApiResponse.success("Schedule deleted successfully", "Deleted schedule with ID: " + id));
    }

    @GetMapping
    @Operation(summary = "List schedules", description = "Retrieve a paginated, filterable, and searchable list of schedules")
    public ResponseEntity<ApiResponse<Page<ScheduleDTO>>> getAllSchedules(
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
        Page<ScheduleDTO> schedules = scheduleService.getAllSchedules(query, pageable);
        return ResponseEntity.ok(ApiResponse.success("Schedules retrieved successfully", schedules));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get schedule by ID", description = "Retrieve details for a single schedule")
    public ResponseEntity<ApiResponse<ScheduleDTO>> getScheduleById(@PathVariable Long id) {
        ScheduleDTO schedule = scheduleService.getScheduleById(id);
        return ResponseEntity.ok(ApiResponse.success("Schedule retrieved successfully", schedule));
    }
}
