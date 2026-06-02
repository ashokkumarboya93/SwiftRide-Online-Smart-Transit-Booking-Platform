package com.swiftride.repository;

import com.swiftride.entity.Schedule;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface ScheduleRepository extends JpaRepository<Schedule, Long>, JpaSpecificationExecutor<Schedule> {

    @Query("SELECT s FROM Schedule s WHERE s.route.sourceCity = :source AND s.route.destinationCity = :dest AND s.travelDate = :date AND s.status = 'ACTIVE'")
    List<Schedule> searchSchedules(
            @Param("source") String source,
            @Param("dest") String dest,
            @Param("date") LocalDate date
    );

    @Query("SELECT s FROM Schedule s WHERE " +
           "LOWER(s.route.sourceCity) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(s.route.destinationCity) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(s.bus.busName) LIKE LOWER(CONCAT('%', :query, '%'))")
    Page<Schedule> searchSchedulesAdmin(@Param("query") String query, Pageable pageable);
}
