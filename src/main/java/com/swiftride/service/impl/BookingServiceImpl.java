package com.swiftride.service.impl;

import com.swiftride.dto.BookingDTO;
import com.swiftride.dto.BookingRequest;
import com.swiftride.dto.PassengerDetail;
import com.swiftride.entity.Booking;
import com.swiftride.entity.Schedule;
import com.swiftride.entity.User;
import com.swiftride.exception.BadRequestException;
import com.swiftride.exception.ResourceNotFoundException;
import com.swiftride.mapper.EntityDtoMapper;
import com.swiftride.repository.BookingRepository;
import com.swiftride.repository.ScheduleRepository;
import com.swiftride.repository.UserRepository;
import com.swiftride.service.BookingService;
import com.swiftride.service.TicketService;
import com.swiftride.util.AuditLogger;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {

    private final BookingRepository bookingRepository;
    private final ScheduleRepository scheduleRepository;
    private final UserRepository userRepository;
    private final TicketService ticketService;
    private final AuditLogger auditLogger;

    private User getCurrentAuthenticatedUser() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        String email;
        if (principal instanceof UserDetails) {
            email = ((UserDetails) principal).getUsername();
        } else {
            email = principal.toString();
        }
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User profile not found."));
    }

    @Override
    @Transactional
    public synchronized BookingDTO createBooking(BookingRequest request) {
        User user = getCurrentAuthenticatedUser();

        Schedule schedule = scheduleRepository.findById(request.getScheduleId())
                .orElseThrow(() -> new ResourceNotFoundException("Schedule not found with ID: " + request.getScheduleId()));

        if (!schedule.getStatus().equalsIgnoreCase("ACTIVE")) {
            throw new BadRequestException("This travel schedule is no longer active.");
        }

        if (schedule.getTravelDate().isBefore(LocalDate.now())) {
            throw new BadRequestException("Cannot book tickets for a past date.");
        }

        // Validate seats requested
        List<String> requestedSeats = request.getPassengers().stream()
                .map(PassengerDetail::getSeatNumber)
                .map(String::trim)
                .collect(Collectors.toList());

        if (requestedSeats.isEmpty()) {
            throw new BadRequestException("At least one seat must be selected.");
        }

        // Check for duplicate seats in the request itself
        Set<String> uniqueRequestedSeats = new HashSet<>(requestedSeats);
        if (uniqueRequestedSeats.size() < requestedSeats.size()) {
            throw new BadRequestException("Duplicate seats found in booking request.");
        }

        // Fetch active bookings for this schedule to verify double-booking
        List<Booking> activeBookings = bookingRepository.findByScheduleIdAndBookingStatus(schedule.getId(), "BOOKED");
        List<String> bookedSeats = new ArrayList<>();
        for (Booking b : activeBookings) {
            if (b.getSeatNumbers() != null) {
                bookedSeats.addAll(Arrays.asList(b.getSeatNumbers().split(",")));
            }
        }
        bookedSeats = bookedSeats.stream().map(String::trim).collect(Collectors.toList());

        // Check if any requested seats are already booked
        for (String seat : requestedSeats) {
            if (bookedSeats.contains(seat)) {
                throw new BadRequestException("Seat " + seat + " is already booked. Please choose another seat.");
            }
        }

        if (schedule.getAvailableSeats() < requestedSeats.size()) {
            throw new BadRequestException("Not enough available seats. Remaining seats: " + schedule.getAvailableSeats());
        }

        // Generate CSV lists
        String seatCsv = String.join(",", requestedSeats);
        String nameCsv = request.getPassengers().stream().map(PassengerDetail::getName).collect(Collectors.joining(","));
        String ageCsv = request.getPassengers().stream().map(p -> String.valueOf(p.getAge())).collect(Collectors.joining(","));
        String genderCsv = request.getPassengers().stream().map(PassengerDetail::getGender).collect(Collectors.joining(","));

        // Calculate pricing
        double totalAmount = schedule.getTicketPrice() * requestedSeats.size();

        // Generate Booking Reference SWR-YYYY-XXXXXX
        String bookingRef = generateBookingReference();

        Booking booking = Booking.builder()
                .bookingReference(bookingRef)
                .user(user)
                .schedule(schedule)
                .seatNumbers(seatCsv)
                .passengerNames(nameCsv)
                .passengerAges(ageCsv)
                .passengerGenders(genderCsv)
                .bookingStatus("BOOKED")
                .totalAmount(totalAmount)
                .build();

        Booking savedBooking = bookingRepository.save(booking);

        // Update schedule available seats
        schedule.setAvailableSeats(schedule.getAvailableSeats() - requestedSeats.size());
        scheduleRepository.save(schedule);

        // Generate PDF ticket asynchronously or synchronously
        try {
            ticketService.generateTicket(savedBooking);
        } catch (Exception e) {
            // Log ticket generation failure, but don't fail booking transaction
            auditLogger.log("TICKET_GEN_ERROR", user.getEmail(), "Failed to generate ticket PDF for: " + bookingRef + ". Error: " + e.getMessage());
        }

        auditLogger.log("CREATE_BOOKING", user.getEmail(), "Booked seats: [" + seatCsv + "] for schedule ID: " 
                + schedule.getId() + ", Ref: " + bookingRef);

        return EntityDtoMapper.toBookingDTO(savedBooking, true);
    }

    @Override
    public BookingDTO getBookingByReference(String bookingRef) {
        Booking booking = bookingRepository.findByBookingReference(bookingRef)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with reference: " + bookingRef));
        
        User currentUser = getCurrentAuthenticatedUser();
        
        // Ensure user is authorized to read this booking (either owns it or is Admin)
        if (!currentUser.getRole().equals("ADMIN") && !booking.getUser().getId().equals(currentUser.getId())) {
            throw new BadRequestException("Unauthorized access to this booking.");
        }

        boolean cancellable = isBookingCancellable(booking);
        return EntityDtoMapper.toBookingDTO(booking, cancellable);
    }

    @Override
    public Page<BookingDTO> getUserBookings(Pageable pageable) {
        User user = getCurrentAuthenticatedUser();
        Page<Booking> bookings = bookingRepository.findByUserIdOrderByBookingTimeDesc(user.getId(), pageable);
        return bookings.map(b -> EntityDtoMapper.toBookingDTO(b, isBookingCancellable(b)));
    }

    @Override
    @Transactional
    public BookingDTO cancelBooking(String bookingRef) {
        Booking booking = bookingRepository.findByBookingReference(bookingRef)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with reference: " + bookingRef));

        User currentUser = getCurrentAuthenticatedUser();

        // Check ownership/permissions
        if (!currentUser.getRole().equals("ADMIN") && !booking.getUser().getId().equals(currentUser.getId())) {
            throw new BadRequestException("Unauthorized access to cancel this booking.");
        }

        if (!booking.getBookingStatus().equalsIgnoreCase("BOOKED")) {
            throw new BadRequestException("Only active bookings can be cancelled.");
        }

        // Check 12 hours cancellation rule
        if (!isBookingCancellable(booking)) {
            throw new BadRequestException("Cancellation restricted. Bookings can only be cancelled at least 12 hours before departure.");
        }

        booking.setBookingStatus("CANCELLED");
        Booking updatedBooking = bookingRepository.save(booking);

        // Update schedule available seats
        Schedule schedule = booking.getSchedule();
        int releasedSeatsCount = booking.getSeatNumbers().split(",").length;
        schedule.setAvailableSeats(schedule.getAvailableSeats() + releasedSeatsCount);
        scheduleRepository.save(schedule);

        auditLogger.log("CANCEL_BOOKING", currentUser.getEmail(), "Cancelled booking Ref: " + bookingRef 
                + ", released " + releasedSeatsCount + " seats");

        return EntityDtoMapper.toBookingDTO(updatedBooking, false);
    }

    @Override
    public Page<BookingDTO> getAllBookingsAdmin(String query, Pageable pageable) {
        Page<Booking> bookings;
        if (query != null && !query.trim().isEmpty()) {
            bookings = bookingRepository.searchBookingsAdmin(query.trim(), pageable);
        } else {
            bookings = bookingRepository.findAll(pageable);
        }
        return bookings.map(b -> EntityDtoMapper.toBookingDTO(b, isBookingCancellable(b)));
    }

    private String generateBookingReference() {
        int currentYear = LocalDate.now().getYear();
        String prefix = "SWR-" + currentYear + "-";
        
        Random random = new Random();
        String reference;
        do {
            int num = 100000 + random.nextInt(900000); // 6-digit random number
            reference = prefix + num;
        } while (bookingRepository.existsByBookingReference(reference));
        
        return reference;
    }

    private boolean isBookingCancellable(Booking booking) {
        if (!booking.getBookingStatus().equalsIgnoreCase("BOOKED")) {
            return false;
        }
        
        Schedule schedule = booking.getSchedule();
        LocalDateTime departureDateTime = LocalDateTime.of(schedule.getTravelDate(), schedule.getDepartureTime());
        LocalDateTime now = LocalDateTime.now();

        if (now.isAfter(departureDateTime)) {
            return false;
        }

        Duration duration = Duration.between(now, departureDateTime);
        return duration.toHours() >= 12;
    }
}
