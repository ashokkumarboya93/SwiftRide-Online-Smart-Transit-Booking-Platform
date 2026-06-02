package com.swiftride.controller;

import com.swiftride.dto.ApiResponse;
import com.swiftride.dto.BookingDTO;
import com.swiftride.dto.BookingRequest;
import com.swiftride.service.BookingService;
import com.swiftride.service.TicketService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/booking")
@RequiredArgsConstructor
@Tag(name = "Booking Controller", description = "Endpoints for reserving seats, viewing and cancelling bookings")
public class BookingController {

    private final BookingService bookingService;
    private final TicketService ticketService;

    @PostMapping("/book")
    @Operation(summary = "Book bus seats", description = "Create a booking for selected seats with passenger details")
    public ResponseEntity<ApiResponse<BookingDTO>> createBooking(@Valid @RequestBody BookingRequest request) {
        BookingDTO booking = bookingService.createBooking(request);
        return ResponseEntity.ok(ApiResponse.success("Booking completed successfully", booking));
    }

    @GetMapping("/my-bookings")
    @Operation(summary = "Get user bookings", description = "Retrieve a list of bookings made by the authenticated user")
    public ResponseEntity<ApiResponse<Page<BookingDTO>>> getMyBookings(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        Page<BookingDTO> bookings = bookingService.getUserBookings(pageable);
        return ResponseEntity.ok(ApiResponse.success("My bookings retrieved successfully", bookings));
    }

    @GetMapping("/{bookingRef}")
    @Operation(summary = "Get booking details", description = "Retrieve details of a booking using its reference code")
    public ResponseEntity<ApiResponse<BookingDTO>> getBookingByRef(@PathVariable String bookingRef) {
        BookingDTO booking = bookingService.getBookingByReference(bookingRef);
        return ResponseEntity.ok(ApiResponse.success("Booking details retrieved", booking));
    }

    @PostMapping("/{bookingRef}/cancel")
    @Operation(summary = "Cancel booking", description = "Cancel booking before 12 hours of departure and release seats")
    public ResponseEntity<ApiResponse<BookingDTO>> cancelBooking(@PathVariable String bookingRef) {
        BookingDTO booking = bookingService.cancelBooking(bookingRef);
        return ResponseEntity.ok(ApiResponse.success("Booking cancelled successfully", booking));
    }

    @GetMapping("/{bookingRef}/ticket")
    @Operation(summary = "Download ticket PDF", description = "Retrieve the PDF ticket file for an active booking")
    public ResponseEntity<byte[]> downloadTicket(@PathVariable String bookingRef) {
        byte[] pdfBytes = ticketService.getTicketPdf(bookingRef);
        
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("attachment", "Ticket_" + bookingRef + ".pdf");
        headers.setCacheControl("must-revalidate, post-check=0, pre-check=0");
        
        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }
}
