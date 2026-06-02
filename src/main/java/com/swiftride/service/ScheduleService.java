package com.swiftride.service;

import com.swiftride.dto.ScheduleDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ScheduleService {
    ScheduleDTO createSchedule(ScheduleDTO scheduleDTO);
    ScheduleDTO updateSchedule(Long id, ScheduleDTO scheduleDTO);
    void deleteSchedule(Long id);
    Page<ScheduleDTO> getAllSchedules(String query, Pageable pageable);
    ScheduleDTO getScheduleById(Long id);
}
