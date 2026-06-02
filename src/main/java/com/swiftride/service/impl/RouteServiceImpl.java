package com.swiftride.service.impl;

import com.swiftride.dto.RouteDTO;
import com.swiftride.entity.Route;
import com.swiftride.exception.ResourceNotFoundException;
import com.swiftride.mapper.EntityDtoMapper;
import com.swiftride.repository.RouteRepository;
import com.swiftride.service.RouteService;
import com.swiftride.util.AuditLogger;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RouteServiceImpl implements RouteService {

    private final RouteRepository routeRepository;
    private final AuditLogger auditLogger;

    @Override
    @Transactional
    public RouteDTO createRoute(RouteDTO routeDTO) {
        Route route = EntityDtoMapper.toRouteEntity(routeDTO);
        Route savedRoute = routeRepository.save(route);
        auditLogger.log("CREATE_ROUTE", "Created route: " + savedRoute.getSourceCity() + " to " + savedRoute.getDestinationCity());
        return EntityDtoMapper.toRouteDTO(savedRoute);
    }

    @Override
    @Transactional
    public RouteDTO updateRoute(Long id, RouteDTO routeDTO) {
        Route route = routeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Route not found with id: " + id));

        route.setSourceCity(routeDTO.getSourceCity());
        route.setDestinationCity(routeDTO.getDestinationCity());
        route.setDistance(routeDTO.getDistance());
        route.setDuration(routeDTO.getDuration());
        
        if (routeDTO.getStatus() != null) {
            route.setStatus(routeDTO.getStatus());
        }

        Route updatedRoute = routeRepository.save(route);
        auditLogger.log("UPDATE_ROUTE", "Updated route id: " + id + " (" + updatedRoute.getSourceCity() + " to " + updatedRoute.getDestinationCity() + ")");
        return EntityDtoMapper.toRouteDTO(updatedRoute);
    }

    @Override
    @Transactional
    public void deleteRoute(Long id) {
        Route route = routeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Route not found with id: " + id));
        routeRepository.delete(route);
        auditLogger.log("DELETE_ROUTE", "Deleted route id: " + id + " (" + route.getSourceCity() + " to " + route.getDestinationCity() + ")");
    }

    @Override
    public Page<RouteDTO> getAllRoutes(String query, Pageable pageable) {
        Page<Route> routesPage;
        if (query != null && !query.trim().isEmpty()) {
            routesPage = routeRepository.searchRoutes(query.trim(), pageable);
        } else {
            routesPage = routeRepository.findAll(pageable);
        }
        return routesPage.map(EntityDtoMapper::toRouteDTO);
    }

    @Override
    public List<String> getSourceCities() {
        return routeRepository.findDistinctSourceCities();
    }

    @Override
    public List<String> getDestinationCities() {
        return routeRepository.findDistinctDestinationCities();
    }
}
