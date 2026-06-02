package com.swiftride.service.impl;

import com.swiftride.dto.BusDTO;
import com.swiftride.entity.Bus;
import com.swiftride.exception.DuplicateResourceException;
import com.swiftride.exception.ResourceNotFoundException;
import com.swiftride.mapper.EntityDtoMapper;
import com.swiftride.repository.BusRepository;
import com.swiftride.service.BusService;
import com.swiftride.util.AuditLogger;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BusServiceImpl implements BusService {

    private final BusRepository busRepository;
    private final AuditLogger auditLogger;

    @Override
    @Transactional
    public BusDTO createBus(BusDTO busDTO) {
        if (busRepository.existsByBusNumber(busDTO.getBusNumber())) {
            throw new DuplicateResourceException("Bus number " + busDTO.getBusNumber() + " is already registered.");
        }

        Bus bus = EntityDtoMapper.toBusEntity(busDTO);
        Bus savedBus = busRepository.save(bus);
        auditLogger.log("CREATE_BUS", "Created new bus: " + savedBus.getBusNumber() + " (" + savedBus.getBusName() + ")");
        return EntityDtoMapper.toBusDTO(savedBus);
    }

    @Override
    @Transactional
    public BusDTO updateBus(Long id, BusDTO busDTO) {
        Bus bus = busRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bus not found with id: " + id));

        // Check unique bus number if changed
        if (!bus.getBusNumber().equals(busDTO.getBusNumber()) && busRepository.existsByBusNumber(busDTO.getBusNumber())) {
            throw new DuplicateResourceException("Bus number " + busDTO.getBusNumber() + " is already registered.");
        }

        bus.setBusName(busDTO.getBusName());
        bus.setBusNumber(busDTO.getBusNumber());
        bus.setOperatorName(busDTO.getOperatorName());
        bus.setBusType(busDTO.getBusType());
        bus.setTotalSeats(busDTO.getTotalSeats());
        bus.setAmenities(busDTO.getAmenities());
        
        Bus updatedBus = busRepository.save(bus);
        auditLogger.log("UPDATE_BUS", "Updated bus id: " + id + ", details: " + updatedBus.getBusNumber());
        return EntityDtoMapper.toBusDTO(updatedBus);
    }

    @Override
    @Transactional
    public void deleteBus(Long id) {
        Bus bus = busRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bus not found with id: " + id));
        busRepository.delete(bus);
        auditLogger.log("DELETE_BUS", "Deleted bus id: " + id + ", number: " + bus.getBusNumber());
    }

    @Override
    @Transactional
    public BusDTO updateBusStatus(Long id, String status) {
        Bus bus = busRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bus not found with id: " + id));
        bus.setStatus(status);
        Bus updatedBus = busRepository.save(bus);
        auditLogger.log("UPDATE_BUS_STATUS", "Updated bus status for " + updatedBus.getBusNumber() + " to " + status);
        return EntityDtoMapper.toBusDTO(updatedBus);
    }

    @Override
    public Page<BusDTO> getAllBuses(String query, Pageable pageable) {
        Page<Bus> busesPage;
        if (query != null && !query.trim().isEmpty()) {
            busesPage = busRepository.searchBuses(query.trim(), pageable);
        } else {
            busesPage = busRepository.findAll(pageable);
        }
        return busesPage.map(EntityDtoMapper::toBusDTO);
    }

    @Override
    public BusDTO getBusById(Long id) {
        Bus bus = busRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bus not found with id: " + id));
        return EntityDtoMapper.toBusDTO(bus);
    }
}
