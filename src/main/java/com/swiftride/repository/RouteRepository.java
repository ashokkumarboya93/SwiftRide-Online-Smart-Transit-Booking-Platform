package com.swiftride.repository;

import com.swiftride.entity.Route;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RouteRepository extends JpaRepository<Route, Long> {
    
    @Query("SELECT DISTINCT r.sourceCity FROM Route r WHERE r.status = 'ACTIVE'")
    List<String> findDistinctSourceCities();

    @Query("SELECT DISTINCT r.destinationCity FROM Route r WHERE r.status = 'ACTIVE'")
    List<String> findDistinctDestinationCities();

    @Query("SELECT r FROM Route r WHERE " +
           "LOWER(r.sourceCity) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(r.destinationCity) LIKE LOWER(CONCAT('%', :query, '%'))")
    Page<Route> searchRoutes(@Param("query") String query, Pageable pageable);
}
