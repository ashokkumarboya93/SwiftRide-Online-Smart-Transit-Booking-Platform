package com.swiftride.service;

import com.swiftride.dto.RouteDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface RouteService {
    RouteDTO createRoute(RouteDTO routeDTO);
    RouteDTO updateRoute(Long id, RouteDTO routeDTO);
    void deleteRoute(Long id);
    Page<RouteDTO> getAllRoutes(String query, Pageable pageable);
    List<String> getSourceCities();
    List<String> getDestinationCities();
}
