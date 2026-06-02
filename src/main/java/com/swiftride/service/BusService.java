package com.swiftride.service;

import com.swiftride.dto.BusDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface BusService {
    BusDTO createBus(BusDTO busDTO);
    BusDTO updateBus(Long id, BusDTO busDTO);
    void deleteBus(Long id);
    BusDTO updateBusStatus(Long id, String status);
    Page<BusDTO> getAllBuses(String query, Pageable pageable);
    BusDTO getBusById(Long id);
}
