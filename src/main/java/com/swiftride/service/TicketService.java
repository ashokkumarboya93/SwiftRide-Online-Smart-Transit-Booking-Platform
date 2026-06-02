package com.swiftride.service;

import com.swiftride.entity.Booking;
import com.swiftride.entity.Ticket;

public interface TicketService {
    Ticket generateTicket(Booking booking);
    byte[] getTicketPdf(String bookingRef);
}
