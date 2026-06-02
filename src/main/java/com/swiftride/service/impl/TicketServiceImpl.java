package com.swiftride.service.impl;

import com.itextpdf.text.*;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import com.swiftride.entity.Booking;
import com.swiftride.entity.Ticket;
import com.swiftride.exception.BadRequestException;
import com.swiftride.exception.ResourceNotFoundException;
import com.swiftride.repository.TicketRepository;
import com.swiftride.service.TicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
public class TicketServiceImpl implements TicketService {

    private final TicketRepository ticketRepository;

    @Value("${app.ticket.dir}")
    private String ticketDir;

    @Override
    @Transactional
    public Ticket generateTicket(Booking booking) {
        try {
            // Ensure ticket directory exists
            Path ticketPathDir = Paths.get(ticketDir).toAbsolutePath().normalize();
            Files.createDirectories(ticketPathDir);

            String fileName = "ticket_" + booking.getBookingReference() + ".pdf";
            Path targetLocation = ticketPathDir.resolve(fileName);

            // Generate the PDF
            writePdfTicket(booking, targetLocation.toString());

            // Save Ticket Entity
            Ticket ticket = Ticket.builder()
                    .booking(booking)
                    .ticketPath(fileName)
                    .build();

            // Check if ticket already exists (updates in case of retry)
            Ticket existingTicket = ticketRepository.findByBookingId(booking.getId()).orElse(null);
            if (existingTicket != null) {
                existingTicket.setTicketPath(fileName);
                return ticketRepository.save(existingTicket);
            }

            return ticketRepository.save(ticket);
        } catch (Exception e) {
            throw new BadRequestException("Could not generate PDF ticket: " + e.getMessage());
        }
    }

    @Override
    public byte[] getTicketPdf(String bookingRef) {
        Ticket ticket = ticketRepository.findByBookingBookingReference(bookingRef)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found for booking reference: " + bookingRef));

        try {
            Path path = Paths.get(ticketDir).toAbsolutePath().normalize().resolve(ticket.getTicketPath());
            if (!Files.exists(path)) {
                // If PDF file does not exist on disk for some reason, attempt to regenerate it
                writePdfTicket(ticket.getBooking(), path.toString());
            }
            return Files.readAllBytes(path);
        } catch (IOException e) {
            throw new BadRequestException("Failed to read ticket PDF file: " + e.getMessage());
        } catch (Exception e) {
            throw new BadRequestException("Failed to generate ticket PDF file on-the-fly: " + e.getMessage());
        }
    }

    private void writePdfTicket(Booking booking, String filePath) throws Exception {
        Document document = new Document(PageSize.A4, 36, 36, 36, 36);
        PdfWriter.getInstance(document, new FileOutputStream(filePath));
        document.open();

        // Colors
        BaseColor primaryColor = new BaseColor(67, 97, 238); // SwiftRide Blue
        BaseColor secondaryColor = new BaseColor(76, 201, 240); // Teal
        BaseColor darkText = new BaseColor(15, 23, 42); // Dark slate
        BaseColor grayText = new BaseColor(100, 116, 139); // Gray slate
        BaseColor alertGreen = new BaseColor(16, 185, 129); // Green
        BaseColor borderGray = new BaseColor(226, 232, 240); // border color

        // Fonts
        Font taglineFont = new Font(Font.FontFamily.HELVETICA, 10, Font.NORMAL, grayText);
        Font labelFont = new Font(Font.FontFamily.HELVETICA, 8, Font.BOLD, grayText);
        Font valFont = new Font(Font.FontFamily.HELVETICA, 9, Font.NORMAL, darkText);
        Font boldValFont = new Font(Font.FontFamily.HELVETICA, 9, Font.BOLD, darkText);
        Font supportLabelFont = new Font(Font.FontFamily.HELVETICA, 8, Font.NORMAL, grayText);
        Font supportPhoneFont = new Font(Font.FontFamily.HELVETICA, 14, Font.BOLD, new BaseColor(239, 68, 68)); // Orange-Red

        // 1. TOP HEADER TABLE
        PdfPTable headerTable = new PdfPTable(2);
        headerTable.setWidthPercentage(100);
        headerTable.setWidths(new float[]{1f, 1f});

        PdfPCell logoCell = new PdfPCell();
        logoCell.setBorder(Rectangle.NO_BORDER);
        Paragraph logoPara = new Paragraph();
        logoPara.add(new Chunk("Swift", new Font(Font.FontFamily.HELVETICA, 20, Font.BOLD, primaryColor)));
        logoPara.add(new Chunk("Ride", new Font(Font.FontFamily.HELVETICA, 20, Font.BOLD, secondaryColor)));
        logoCell.addElement(logoPara);
        logoCell.addElement(new Paragraph("Search.feel.book", taglineFont));
        headerTable.addCell(logoCell);

        PdfPCell supportCell = new PdfPCell();
        supportCell.setBorder(Rectangle.NO_BORDER);
        supportCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        Paragraph supportPara = new Paragraph();
        supportPara.setAlignment(Element.ALIGN_RIGHT);
        supportPara.add(new Chunk("Customer Support\n", supportLabelFont));
        supportPara.add(new Chunk("+91 86-888-34567\n", supportPhoneFont));
        supportPara.add(new Chunk("(24/7 Helpline Support)", new Font(Font.FontFamily.HELVETICA, 8, Font.ITALIC, grayText)));
        supportCell.addElement(supportPara);
        headerTable.addCell(supportCell);

        document.add(headerTable);
        document.add(new Paragraph("\n"));

        // 2. CONFIRMED BANNER
        PdfPTable alertTable = new PdfPTable(1);
        alertTable.setWidthPercentage(100);
        PdfPCell alertCell = new PdfPCell();
        alertCell.setBorderColor(borderGray);
        alertCell.setBorderWidth(1f);
        alertCell.setPadding(10);
        alertCell.setBackgroundColor(new BaseColor(240, 253, 250)); // very light mint green
        
        Paragraph alertPara = new Paragraph();
        alertPara.add(new Chunk("[✔] TICKET CONFIRMED\n", new Font(Font.FontFamily.HELVETICA, 11, Font.BOLD, alertGreen)));
        alertPara.add(new Chunk("Congratulations your ticket(s) have been booked. Safe travels!", new Font(Font.FontFamily.HELVETICA, 9, Font.NORMAL, darkText)));
        alertCell.addElement(alertPara);
        alertTable.addCell(alertCell);
        
        document.add(alertTable);
        document.add(new Paragraph("\n"));

        // 3. TRIP BANNER CARD
        PdfPTable tripTable = new PdfPTable(1);
        tripTable.setWidthPercentage(100);
        PdfPCell tripCell = new PdfPCell();
        tripCell.setBorderColor(borderGray);
        tripCell.setBorderWidth(1f);
        tripCell.setPadding(12);
        tripCell.setBackgroundColor(new BaseColor(248, 250, 252)); // light slate

        // Trip header line
        PdfPTable tripHeaderTable = new PdfPTable(2);
        tripHeaderTable.setWidthPercentage(100);
        
        PdfPCell dateCell = new PdfPCell(new Paragraph("Travel Date: " + booking.getSchedule().getTravelDate().format(DateTimeFormatter.ofPattern("EEE, dd-MMM-yyyy")), boldValFont));
        dateCell.setBorder(Rectangle.NO_BORDER);
        tripHeaderTable.addCell(dateCell);

        PdfPCell pnrCell = new PdfPCell(new Paragraph("PNR No: " + booking.getBookingReference(), boldValFont));
        pnrCell.setBorder(Rectangle.NO_BORDER);
        pnrCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        tripHeaderTable.addCell(pnrCell);
        tripCell.addElement(tripHeaderTable);

        // Cities Jumbo Title
        Paragraph citiesPara = new Paragraph(booking.getSchedule().getRoute().getSourceCity().toUpperCase() + " - " + booking.getSchedule().getRoute().getDestinationCity().toUpperCase(), new Font(Font.FontFamily.HELVETICA, 16, Font.BOLD, primaryColor));
        citiesPara.setAlignment(Element.ALIGN_CENTER);
        citiesPara.setSpacingBefore(8);
        citiesPara.setSpacingAfter(8);
        tripCell.addElement(citiesPara);

        // Ticket No Line
        PdfPTable tripFooterTable = new PdfPTable(2);
        tripFooterTable.setWidthPercentage(100);
        
        PdfPCell spaceCell = new PdfPCell(new Paragraph("Boarding: " + booking.getSchedule().getDepartureTime().format(DateTimeFormatter.ofPattern("hh:mm a")), valFont));
        spaceCell.setBorder(Rectangle.NO_BORDER);
        tripFooterTable.addCell(spaceCell);

        PdfPCell ticketCell = new PdfPCell(new Paragraph("Ticket No: SR-" + booking.getId() * 7492, boldValFont));
        ticketCell.setBorder(Rectangle.NO_BORDER);
        ticketCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        tripFooterTable.addCell(ticketCell);
        tripCell.addElement(tripFooterTable);

        tripTable.addCell(tripCell);
        document.add(tripTable);
        document.add(new Paragraph("\n"));

        // 4. OPERATOR INFO TABLE
        PdfPTable operatorTable = new PdfPTable(2);
        operatorTable.setWidthPercentage(100);
        operatorTable.setWidths(new float[]{1f, 1f});
        
        addOperatorCell(operatorTable, "Bus Operator", booking.getSchedule().getBus().getOperatorName(), labelFont, boldValFont);
        addOperatorCell(operatorTable, "Bus Type", booking.getSchedule().getBus().getBusType().replace("_", " "), labelFont, boldValFont);
        
        document.add(operatorTable);
        document.add(new Paragraph("\n"));

        // 5. MAIN DETAILS TWO-COLUMN SECTION
        PdfPTable mainLayoutTable = new PdfPTable(2);
        mainLayoutTable.setWidthPercentage(100);
        mainLayoutTable.setWidths(new float[]{1.05f, 0.95f});

        // --- LEFT COLUMN ---
        PdfPCell leftLayoutCell = new PdfPCell();
        leftLayoutCell.setBorder(Rectangle.NO_BORDER);
        leftLayoutCell.setPaddingRight(10);

        // Traveller Details Header
        Paragraph travellerTitle = new Paragraph("TRAVELLER DETAILS", new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD, primaryColor));
        travellerTitle.setSpacingAfter(6);
        leftLayoutCell.addElement(travellerTitle);

        // Traveller Table
        PdfPTable travellersGrid = new PdfPTable(4);
        travellersGrid.setWidthPercentage(100);
        travellersGrid.setWidths(new float[]{2.5f, 0.8f, 0.7f, 1f});
        
        addPassengerTableHeader(travellersGrid, "Name", labelFont, new BaseColor(241, 245, 249), borderGray);
        addPassengerTableHeader(travellersGrid, "Seat", labelFont, new BaseColor(241, 245, 249), borderGray);
        addPassengerTableHeader(travellersGrid, "Age", labelFont, new BaseColor(241, 245, 249), borderGray);
        addPassengerTableHeader(travellersGrid, "Gender", labelFont, new BaseColor(241, 245, 249), borderGray);

        String[] names = booking.getPassengerNames().split(",");
        String[] seats = booking.getSeatNumbers().split(",");
        String[] ages = booking.getPassengerAges().split(",");
        String[] genders = booking.getPassengerGenders().split(",");

        for (int i = 0; i < names.length; i++) {
            addPassengerTableCell(travellersGrid, names[i].trim(), valFont, borderGray);
            addPassengerTableCell(travellersGrid, i < seats.length ? seats[i].trim() : "-", boldValFont, borderGray);
            addPassengerTableCell(travellersGrid, i < ages.length ? ages[i].trim() : "-", valFont, borderGray);
            addPassengerTableCell(travellersGrid, i < genders.length ? genders[i].trim() : "-", valFont, borderGray);
        }
        leftLayoutCell.addElement(travellersGrid);
        leftLayoutCell.addElement(new Paragraph("\n"));

        // Passenger Contact Details
        Paragraph passengerContactTitle = new Paragraph("PASSENGER DETAILS", new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD, primaryColor));
        passengerContactTitle.setSpacingAfter(6);
        leftLayoutCell.addElement(passengerContactTitle);

        PdfPTable contactsGrid = new PdfPTable(2);
        contactsGrid.setWidthPercentage(100);
        addPassengerTableHeader(contactsGrid, "Passenger Phone", labelFont, new BaseColor(241, 245, 249), borderGray);
        addPassengerTableHeader(contactsGrid, "Passenger Email", labelFont, new BaseColor(241, 245, 249), borderGray);
        
        addPassengerTableCell(contactsGrid, booking.getUser().getPhoneNumber(), valFont, borderGray);
        addPassengerTableCell(contactsGrid, booking.getUser().getEmail(), valFont, borderGray);
        leftLayoutCell.addElement(contactsGrid);

        mainLayoutTable.addCell(leftLayoutCell);

        // --- RIGHT COLUMN ---
        PdfPCell rightLayoutCell = new PdfPCell();
        rightLayoutCell.setBorder(Rectangle.NO_BORDER);
        rightLayoutCell.setPaddingLeft(10);

        // Payment Details Header
        Paragraph paymentTitle = new Paragraph("PAYMENT DETAILS", new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD, primaryColor));
        paymentTitle.setSpacingAfter(6);
        rightLayoutCell.addElement(paymentTitle);

        // Payment Grid Table
        PdfPTable paymentGrid = new PdfPTable(2);
        paymentGrid.setWidthPercentage(100);
        paymentGrid.setWidths(new float[]{1.3f, 1f});

        addDetailsRow(paymentGrid, "Total Actual Fare", "INR " + String.format("%.2f", booking.getTotalAmount() + 50.0), valFont, borderGray);
        addDetailsRow(paymentGrid, "Discount / Coupon Code", "INR 50.00", valFont, borderGray);
        addDetailsRow(paymentGrid, "Insurance Charge", "INR 0.00", valFont, borderGray);
        addDetailsRow(paymentGrid, "Total Paid Fare", "INR " + String.format("%.2f", booking.getTotalAmount()), boldValFont, borderGray);
        
        String paymentId = "SR" + Math.abs(booking.getBookingReference().hashCode());
        addDetailsRow(paymentGrid, "Payment ID (UPI)", paymentId, valFont, borderGray);
        rightLayoutCell.addElement(paymentGrid);
        rightLayoutCell.addElement(new Paragraph("\n"));

        // Rewards & Coupons
        Paragraph rewardTitle = new Paragraph("REWARD & COUPONS", new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD, primaryColor));
        rewardTitle.setSpacingAfter(6);
        rightLayoutCell.addElement(rewardTitle);

        PdfPTable rewardGrid = new PdfPTable(2);
        rewardGrid.setWidthPercentage(100);
        rewardGrid.setWidths(new float[]{1.3f, 1f});

        addDetailsRow(rewardGrid, "Rewards Gained", "8 Coins", valFont, borderGray);
        addDetailsRow(rewardGrid, "Current Rewards Balance", "18 Coins", valFont, borderGray);
        addDetailsRow(rewardGrid, "Coupon Applied", "SWIFTRIDE_SMART", valFont, borderGray);
        rightLayoutCell.addElement(rewardGrid);

        mainLayoutTable.addCell(rightLayoutCell);

        document.add(mainLayoutTable);
        document.add(new Paragraph("\n"));

        // 6. PICKUP / BOARDING SECTION
        PdfPTable pickupTable = new PdfPTable(1);
        pickupTable.setWidthPercentage(100);

        PdfPCell pickupCell = new PdfPCell();
        pickupCell.setBorderColor(borderGray);
        pickupCell.setBorderWidth(1f);
        pickupCell.setPadding(10);
        
        String depTimeStr = booking.getSchedule().getDepartureTime().format(DateTimeFormatter.ofPattern("hh:mm a"));
        pickupCell.addElement(new Paragraph("PICKUP LOCATION - " + depTimeStr, new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD, primaryColor)));
        pickupCell.addElement(new Paragraph(booking.getSchedule().getBoardingPoint() != null ? booking.getSchedule().getBoardingPoint() : "Main smart boarding point, HSR layout, near metro station", valFont));
        
        Paragraph contactHeader = new Paragraph("PICKUP CONTACT", new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD, primaryColor));
        contactHeader.setSpacingBefore(6);
        pickupCell.addElement(contactHeader);
        pickupCell.addElement(new Paragraph(booking.getSchedule().getBus().getOperatorName() + ", Help Line contact number: +91 86-888-34567", valFont));
        
        pickupTable.addCell(pickupCell);
        document.add(pickupTable);
        document.add(new Paragraph("\n"));

        // 7. BOTTOM SEAT LAYOUT & CANCELLATION MATRIX
        PdfPTable footerLayoutTable = new PdfPTable(2);
        footerLayoutTable.setWidthPercentage(100);
        footerLayoutTable.setWidths(new float[]{1.05f, 0.95f});

        // Bottom Left: Seat Layout
        PdfPCell leftFooterCell = new PdfPCell();
        leftFooterCell.setBorder(Rectangle.NO_BORDER);
        leftFooterCell.setPaddingRight(10);
        
        Paragraph seatTitle = new Paragraph("SEAT LAYOUT", new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD, primaryColor));
        seatTitle.setSpacingAfter(6);
        leftFooterCell.addElement(seatTitle);

        PdfPTable seatLayoutCard = new PdfPTable(7);
        seatLayoutCard.setWidthPercentage(100);
        
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 7; col++) {
                PdfPCell sCell = new PdfPCell();
                sCell.setHeight(18);
                sCell.setBorderColor(borderGray);
                sCell.setPadding(2);
                
                boolean isUserSeat = false;
                for (String s : seats) {
                    if (s.trim().equals(String.valueOf(row * 7 + col + 1))) {
                        isUserSeat = true;
                    }
                }
                
                if (isUserSeat) {
                    sCell.setBackgroundColor(new BaseColor(209, 250, 229)); // Mint Green
                    sCell.setPhrase(new Phrase("✔", new Font(Font.FontFamily.HELVETICA, 8, Font.BOLD, alertGreen)));
                } else if (col == 3) {
                    sCell.setBorder(Rectangle.NO_BORDER); // Aisle
                } else {
                    sCell.setPhrase(new Phrase(String.valueOf(row * 7 + col + 1), new Font(Font.FontFamily.HELVETICA, 7, Font.NORMAL, BaseColor.LIGHT_GRAY)));
                }
                seatLayoutCard.addCell(sCell);
            }
        }
        leftFooterCell.addElement(seatLayoutCard);
        footerLayoutTable.addCell(leftFooterCell);

        // Bottom Right: Cancellation policy matrix
        PdfPCell rightFooterCell = new PdfPCell();
        rightFooterCell.setBorder(Rectangle.NO_BORDER);
        rightFooterCell.setPaddingLeft(10);

        Paragraph cancelTitle = new Paragraph("CANCELLATION POLICY", new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD, primaryColor));
        cancelTitle.setSpacingAfter(6);
        rightFooterCell.addElement(cancelTitle);

        PdfPTable cancelGrid = new PdfPTable(2);
        cancelGrid.setWidthPercentage(100);
        cancelGrid.setWidths(new float[]{2.5f, 1f});

        addPassengerTableHeader(cancelGrid, "Cancellation Time (Before Departure)", labelFont, new BaseColor(254, 242, 242), borderGray);
        addPassengerTableHeader(cancelGrid, "Refund", labelFont, new BaseColor(254, 242, 242), borderGray);

        addPassengerTableCell(cancelGrid, "48+ Hours from departures", valFont, borderGray);
        addPassengerTableCell(cancelGrid, "80%", boldValFont, borderGray);

        addPassengerTableCell(cancelGrid, "24 - 48 Hours before departure", valFont, borderGray);
        addPassengerTableCell(cancelGrid, "60%", boldValFont, borderGray);

        addPassengerTableCell(cancelGrid, "12 - 24 Hours before departure", valFont, borderGray);
        addPassengerTableCell(cancelGrid, "40%", boldValFont, borderGray);

        addPassengerTableCell(cancelGrid, "0 - 12 Hours before departure", valFont, borderGray);
        addPassengerTableCell(cancelGrid, "0%", boldValFont, borderGray);

        rightFooterCell.addElement(cancelGrid);
        footerLayoutTable.addCell(rightFooterCell);

        document.add(footerLayoutTable);
        document.add(new Paragraph("\n"));

        // Dotted tear line and mock barcode at bottom
        Paragraph tearLine = new Paragraph();
        com.itextpdf.text.pdf.draw.DottedLineSeparator dashedLine = new com.itextpdf.text.pdf.draw.DottedLineSeparator();
        dashedLine.setLineColor(borderGray);
        dashedLine.setPercentage(100);
        dashedLine.setOffset(-2);
        tearLine.add(new Chunk(dashedLine));
        document.add(tearLine);

        Paragraph tearLabel = new Paragraph("✄   Tear along the line to separate Boarding pass stub", new Font(Font.FontFamily.HELVETICA, 7, Font.ITALIC, grayText));
        tearLabel.setAlignment(Element.ALIGN_CENTER);
        document.add(tearLabel);
        document.add(new Paragraph("\n"));

        // Barcode Generation
        PdfPTable barcodeTable = new PdfPTable(60);
        barcodeTable.setWidthPercentage(65);
        barcodeTable.setHorizontalAlignment(Element.ALIGN_CENTER);
        
        float[] columnWidths = new float[60];
        for (int i = 0; i < 60; i++) {
            columnWidths[i] = (i % 4 == 0) ? 3f : ((i % 3 == 0) ? 1.5f : ((i % 5 == 0) ? 4f : 1f));
        }
        barcodeTable.setWidths(columnWidths);

        for (int i = 0; i < 60; i++) {
            PdfPCell cell = new PdfPCell();
            cell.setFixedHeight(24f);
            cell.setBorder(Rectangle.NO_BORDER);
            if (i % 2 == 0 && i != 8 && i != 26 && i != 42 && i != 54) {
                cell.setBackgroundColor(BaseColor.BLACK);
            } else {
                cell.setBackgroundColor(BaseColor.WHITE);
            }
            barcodeTable.addCell(cell);
        }
        document.add(barcodeTable);

        Paragraph barcodeRefText = new Paragraph("*" + booking.getBookingReference() + "*", new Font(Font.FontFamily.COURIER, 8, Font.NORMAL, darkText));
        barcodeRefText.setAlignment(Element.ALIGN_CENTER);
        document.add(barcodeRefText);

        document.close();
    }

    private void addOperatorCell(PdfPTable table, String label, String value, Font labelFont, Font valFont) {
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.NO_BORDER);
        cell.addElement(new Paragraph(label, labelFont));
        cell.addElement(new Paragraph(value, valFont));
        table.addCell(cell);
    }

    private void addDetailsRow(PdfPTable table, String label, String value, Font font, BaseColor borderColor) {
        PdfPCell cellLabel = new PdfPCell(new Paragraph(label, font));
        cellLabel.setBorderColor(borderColor);
        cellLabel.setPadding(6);
        table.addCell(cellLabel);

        PdfPCell cellVal = new PdfPCell(new Paragraph(value, font));
        cellVal.setBorderColor(borderColor);
        cellVal.setPadding(6);
        cellVal.setHorizontalAlignment(Element.ALIGN_RIGHT);
        table.addCell(cellVal);
    }

    private void addPassengerTableHeader(PdfPTable table, String headerTitle, Font labelFont, BaseColor bg, BaseColor borderColor) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(bg);
        cell.setBorderColor(borderColor);
        cell.setPadding(6);
        cell.setPhrase(new Phrase(headerTitle, labelFont));
        table.addCell(cell);
    }

    private void addPassengerTableCell(PdfPTable table, String text, Font font, BaseColor borderColor) {
        PdfPCell cell = new PdfPCell();
        cell.setBorderColor(borderColor);
        cell.setPadding(6);
        cell.setPhrase(new Phrase(text, font));
        table.addCell(cell);
    }
}
