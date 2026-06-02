package com.swiftride.service.impl;

import com.swiftride.dto.ScheduleDTO;
import com.swiftride.entity.Bus;
import com.swiftride.entity.Route;
import com.swiftride.entity.Schedule;
import com.swiftride.exception.ResourceNotFoundException;
import com.swiftride.mapper.EntityDtoMapper;
import com.swiftride.repository.BusRepository;
import com.swiftride.repository.RouteRepository;
import com.swiftride.repository.ScheduleRepository;
import com.swiftride.service.ScheduleService;
import com.swiftride.util.AuditLogger;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ScheduleServiceImpl implements ScheduleService {

    private final ScheduleRepository scheduleRepository;
    private final BusRepository busRepository;
    private final RouteRepository routeRepository;
    private final AuditLogger auditLogger;

    @Override
    @Transactional
    public ScheduleDTO createSchedule(ScheduleDTO scheduleDTO) {
        Bus bus = busRepository.findById(scheduleDTO.getBusId())
                .orElseThrow(() -> new ResourceNotFoundException("Bus not found with id: " + scheduleDTO.getBusId()));

        Route route = routeRepository.findById(scheduleDTO.getRouteId())
                .orElseThrow(() -> new ResourceNotFoundException("Route not found with id: " + scheduleDTO.getRouteId()));

        Schedule schedule = EntityDtoMapper.toScheduleEntity(scheduleDTO, bus, route);
        
        // Default available seats to the total bus seats
        schedule.setAvailableSeats(bus.getTotalSeats());

        Schedule savedSchedule = scheduleRepository.save(schedule);
        auditLogger.log("CREATE_SCHEDULE", "Created schedule ID: " + savedSchedule.getId() + " for bus: " 
                + bus.getBusNumber() + " on route: " + route.getSourceCity() + " to " + route.getDestinationCity());
        return EntityDtoMapper.toScheduleDTO(savedSchedule);
    }

    @Override
    @Transactional
    public ScheduleDTO updateSchedule(Long id, ScheduleDTO scheduleDTO) {
        Schedule schedule = scheduleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule not found with id: " + id));

        Bus bus = busRepository.findById(scheduleDTO.getBusId())
                .orElseThrow(() -> new ResourceNotFoundException("Bus not found with id: " + scheduleDTO.getBusId()));

        Route route = routeRepository.findById(scheduleDTO.getRouteId())
                .orElseThrow(() -> new ResourceNotFoundException("Route not found with id: " + scheduleDTO.getRouteId()));

        schedule.setBus(bus);
        schedule.setRoute(route);
        schedule.setTravelDate(scheduleDTO.getTravelDate());
        schedule.setDepartureTime(scheduleDTO.getDepartureTime());
        schedule.setArrivalTime(scheduleDTO.getArrivalTime());
        schedule.setTicketPrice(scheduleDTO.getTicketPrice());
        schedule.setBoardingPoint(scheduleDTO.getBoardingPoint());
        schedule.setDroppingPoint(scheduleDTO.getDroppingPoint());
        
        if (scheduleDTO.getStatus() != null) {
            schedule.setStatus(scheduleDTO.getStatus());
        }

        // Adjust available seats if the bus has changed and no bookings exist yet 
        // (For simplicity we just set it to the new bus seats, but in production we'd verify bookings)
        if (scheduleDTO.getAvailableSeats() != null) {
            schedule.setAvailableSeats(scheduleDTO.getAvailableSeats());
        }

        Schedule updatedSchedule = scheduleRepository.save(schedule);
        auditLogger.log("UPDATE_SCHEDULE", "Updated schedule ID: " + id);
        return EntityDtoMapper.toScheduleDTO(updatedSchedule);
    }

    @Override
    @Transactional
    public void deleteSchedule(Long id) {
        Schedule schedule = scheduleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule not found with id: " + id));
        scheduleRepository.delete(schedule);
        auditLogger.log("DELETE_SCHEDULE", "Deleted schedule ID: " + id);
    }

    @Override
    public Page<ScheduleDTO> getAllSchedules(String query, Pageable pageable) {
        Page<Schedule> schedulesPage;
        if (query != null && !query.trim().isEmpty()) {
            schedulesPage = scheduleRepository.searchSchedulesAdmin(query.trim(), pageable);
        } else {
            schedulesPage = scheduleRepository.findAll(pageable);
        }
        return schedulesPage.map(EntityDtoMapper::toScheduleDTO);
    }

    @Override
    public ScheduleDTO getScheduleById(Long id) {
        Schedule schedule = scheduleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule not found with id: " + id));
        return EntityDtoMapper.toScheduleDTO(schedule);
    }
}
