package com.swiftride.constants;

/**
 * Application-wide constants for SwiftRide.
 */
public final class AppConstants {

    private AppConstants() {
        // Prevent instantiation
    }

    // Roles
    public static final String ROLE_USER = "USER";
    public static final String ROLE_ADMIN = "ADMIN";

    // Pagination defaults
    public static final int DEFAULT_PAGE_SIZE = 10;
    public static final int DEFAULT_PAGE_NUMBER = 0;

    // Booking reference prefix
    public static final String BOOKING_REF_PREFIX = "SWR";

    // Bus Status
    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_INACTIVE = "INACTIVE";

    // Booking Status
    public static final String BOOKING_BOOKED = "BOOKED";
    public static final String BOOKING_CANCELLED = "CANCELLED";
    public static final String BOOKING_COMPLETED = "COMPLETED";

    // Cancellation window in hours
    public static final int CANCELLATION_WINDOW_HOURS = 12;

    // Bus Types
    public static final String BUS_AC_SLEEPER = "AC_SLEEPER";
    public static final String BUS_NON_AC_SLEEPER = "NON_AC_SLEEPER";
    public static final String BUS_AC_SEATER = "AC_SEATER";
    public static final String BUS_LUXURY = "LUXURY";
    public static final String BUS_SEMI_SLEEPER = "SEMI_SLEEPER";
}
