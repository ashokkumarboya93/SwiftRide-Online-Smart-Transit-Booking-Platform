package com.swiftride.repository;

import com.swiftride.entity.Booking;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {
    Optional<Booking> findByBookingReference(String bookingReference);
    boolean existsByBookingReference(String bookingReference);
    
    Page<Booking> findByUserIdOrderByBookingTimeDesc(Long userId, Pageable pageable);
    
    List<Booking> findByScheduleIdAndBookingStatus(Long scheduleId, String bookingStatus);

    @Query("SELECT b FROM Booking b WHERE " +
           "LOWER(b.bookingReference) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(b.user.fullName) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(b.user.email) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(b.schedule.route.sourceCity) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(b.schedule.route.destinationCity) LIKE LOWER(CONCAT('%', :query, '%'))")
    Page<Booking> searchBookingsAdmin(@Param("query") String query, Pageable pageable);

    @Query("SELECT COUNT(b) FROM Booking b WHERE b.bookingStatus = 'BOOKED'")
    long countActiveBookings();

    @Query("SELECT SUM(b.totalAmount) FROM Booking b WHERE b.bookingStatus = 'BOOKED'")
    Double calculateTotalRevenue();

    // Chart aggregations
    @Query("SELECT DATE_FORMAT(b.bookingTime, '%Y-%m') as month, COUNT(b) as count " +
           "FROM Booking b GROUP BY DATE_FORMAT(b.bookingTime, '%Y-%m') ORDER BY month ASC")
    List<Object[]> getMonthlyBookingsTrend();

    @Query("SELECT CONCAT(b.schedule.route.sourceCity, ' to ', b.schedule.route.destinationCity) as routeName, COUNT(b) as count " +
           "FROM Booking b GROUP BY routeName ORDER BY count DESC")
    List<Object[]> getRoutePopularityTrend();

    @Query("SELECT DATE_FORMAT(b.bookingTime, '%Y-%m') as month, SUM(b.totalAmount) as revenue " +
           "FROM Booking b WHERE b.bookingStatus = 'BOOKED' GROUP BY DATE_FORMAT(b.bookingTime, '%Y-%m') ORDER BY month ASC")
    List<Object[]> getMonthlyRevenueTrend();
}
