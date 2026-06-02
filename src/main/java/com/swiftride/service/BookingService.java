package com.swiftride.service;

import com.swiftride.dto.BookingDTO;
import com.swiftride.dto.BookingRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface BookingService {
    BookingDTO createBooking(BookingRequest request);
    BookingDTO getBookingByReference(String bookingRef);
    Page<BookingDTO> getUserBookings(Pageable pageable);
    BookingDTO cancelBooking(String bookingRef);
    Page<BookingDTO> getAllBookingsAdmin(String query, Pageable pageable);
}
