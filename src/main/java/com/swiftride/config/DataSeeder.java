package com.swiftride.config;

import com.swiftride.entity.Bus;
import com.swiftride.entity.Route;
import com.swiftride.entity.Schedule;
import com.swiftride.entity.User;
import com.swiftride.repository.BusRepository;
import com.swiftride.repository.RouteRepository;
import com.swiftride.repository.ScheduleRepository;
import com.swiftride.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final BusRepository busRepository;
    private final RouteRepository routeRepository;
    private final ScheduleRepository scheduleRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        seedAdmin();
        seedBusesRoutesAndSchedules();
    }

    private void seedAdmin() {
        if (!userRepository.existsByEmail("admin@swiftride.com")) {
            User admin = User.builder()
                    .fullName("SwiftRide Administrator")
                    .email("admin@swiftride.com")
                    .phoneNumber("9999999999")
                    .password(passwordEncoder.encode("Admin@123"))
                    .role("ADMIN")
                    .build();
            userRepository.save(admin);
            System.out.println(">>> Seeded default admin account: admin@swiftride.com / Admin@123");
        }
    }

    private void seedBusesRoutesAndSchedules() {
        if (busRepository.count() == 0 && routeRepository.count() == 0) {
            // 1. Seed Buses
            List<Bus> buses = new ArrayList<>();
            
            buses.add(Bus.builder()
                    .busName("Swift Express AC Sleeper")
                    .busNumber("KA-01-F-1234")
                    .operatorName("SwiftRide Express")
                    .busType("AC_SLEEPER")
                    .totalSeats(30)
                    .amenities("Wi-Fi, Charging Point, Water Bottle, Blanket, Pillow")
                    .status("ACTIVE")
                    .build());

            buses.add(Bus.builder()
                    .busName("Deccan Luxury Multi-Axle")
                    .busNumber("MH-12-Q-9012")
                    .operatorName("Deccan Travels")
                    .busType("LUXURY")
                    .totalSeats(36)
                    .amenities("Wi-Fi, Charging Point, Pillow, Blanket, Water Bottle, Snack Pack, LCD Screen")
                    .status("ACTIVE")
                    .build());

            buses.add(Bus.builder()
                    .busName("Rajdhani Sleeper")
                    .busNumber("KA-02-H-5678")
                    .operatorName("Rajdhani Travels")
                    .busType("NON_AC_SLEEPER")
                    .totalSeats(30)
                    .amenities("Water Bottle, Charging Point, Reading Light")
                    .status("ACTIVE")
                    .build());

            buses.add(Bus.builder()
                    .busName("Express Semi Sleeper")
                    .busNumber("KA-03-P-3456")
                    .operatorName("SwiftRide Local")
                    .busType("SEMI_SLEEPER")
                    .totalSeats(40)
                    .amenities("Charging Point, Reading Light")
                    .status("ACTIVE")
                    .build());

            List<Bus> savedBuses = busRepository.saveAll(buses);

            // 2. Seed Routes
            List<Route> routes = new ArrayList<>();

            routes.add(Route.builder()
                    .sourceCity("Hyderabad")
                    .destinationCity("Bangalore")
                    .distance(570.0)
                    .duration("8h 30m")
                    .status("ACTIVE")
                    .build());

            routes.add(Route.builder()
                    .sourceCity("Bangalore")
                    .destinationCity("Hyderabad")
                    .distance(570.0)
                    .duration("8h 30m")
                    .status("ACTIVE")
                    .build());

            routes.add(Route.builder()
                    .sourceCity("Bangalore")
                    .destinationCity("Chennai")
                    .distance(350.0)
                    .duration("6h 15m")
                    .status("ACTIVE")
                    .build());

            routes.add(Route.builder()
                    .sourceCity("Chennai")
                    .destinationCity("Bangalore")
                    .distance(350.0)
                    .duration("6h 15m")
                    .status("ACTIVE")
                    .build());

            routes.add(Route.builder()
                    .sourceCity("Mumbai")
                    .destinationCity("Pune")
                    .distance(150.0)
                    .duration("3h 30m")
                    .status("ACTIVE")
                    .build());

            routes.add(Route.builder()
                    .sourceCity("Pune")
                    .destinationCity("Mumbai")
                    .distance(150.0)
                    .duration("3h 30m")
                    .status("ACTIVE")
                    .build());

            routes.add(Route.builder()
                    .sourceCity("Delhi")
                    .destinationCity("Jaipur")
                    .distance(270.0)
                    .duration("5h 00m")
                    .status("ACTIVE")
                    .build());

            routes.add(Route.builder()
                    .sourceCity("Jaipur")
                    .destinationCity("Delhi")
                    .distance(270.0)
                    .duration("5h 00m")
                    .status("ACTIVE")
                    .build());

            routes.add(Route.builder()
                    .sourceCity("Hyderabad")
                    .destinationCity("Vijayawada")
                    .distance(275.0)
                    .duration("5h 30m")
                    .status("ACTIVE")
                    .build());

            routes.add(Route.builder()
                    .sourceCity("Vijayawada")
                    .destinationCity("Hyderabad")
                    .distance(275.0)
                    .duration("5h 30m")
                    .status("ACTIVE")
                    .build());

            routes.add(Route.builder()
                    .sourceCity("Bangalore")
                    .destinationCity("Kochi")
                    .distance(550.0)
                    .duration("9h 30m")
                    .status("ACTIVE")
                    .build());

            routes.add(Route.builder()
                    .sourceCity("Kochi")
                    .destinationCity("Bangalore")
                    .distance(550.0)
                    .duration("9h 30m")
                    .status("ACTIVE")
                    .build());

            List<Route> savedRoutes = routeRepository.saveAll(routes);

            // 3. Seed Schedules for the next 7 days
            LocalDate today = LocalDate.now();
            List<Schedule> schedules = new ArrayList<>();

            for (int i = 0; i < 8; i++) {
                LocalDate travelDate = today.plusDays(i);

                // Hyderabad <-> Bangalore (Route 0 & 1)
                schedules.add(Schedule.builder()
                        .bus(savedBuses.get(0)) // AC Sleeper
                        .route(savedRoutes.get(0)) // Hyd -> Blr
                        .travelDate(travelDate)
                        .departureTime(LocalTime.of(21, 0))
                        .arrivalTime(LocalTime.of(5, 30))
                        .ticketPrice(1200.0)
                        .availableSeats(savedBuses.get(0).getTotalSeats())
                        .boardingPoint("Gachibowli, Ameerpet, Lakdikapul")
                        .droppingPoint("Hebbal, Majestic, Silk Board")
                        .status("ACTIVE")
                        .build());

                schedules.add(Schedule.builder()
                        .bus(savedBuses.get(1)) // Luxury
                        .route(savedRoutes.get(0)) // Hyd -> Blr
                        .travelDate(travelDate)
                        .departureTime(LocalTime.of(22, 15))
                        .arrivalTime(LocalTime.of(6, 45))
                        .ticketPrice(1500.0)
                        .availableSeats(savedBuses.get(1).getTotalSeats())
                        .boardingPoint("KPHB, Ameerpet, Lakdikapul")
                        .droppingPoint("Hebbal, Majestic, Silk Board, Electronic City")
                        .status("ACTIVE")
                        .build());

                schedules.add(Schedule.builder()
                        .bus(savedBuses.get(0)) // AC Sleeper
                        .route(savedRoutes.get(1)) // Blr -> Hyd
                        .travelDate(travelDate)
                        .departureTime(LocalTime.of(21, 30))
                        .arrivalTime(LocalTime.of(6, 0))
                        .ticketPrice(1200.0)
                        .availableSeats(savedBuses.get(0).getTotalSeats())
                        .boardingPoint("Majestic, Silk Board, Bellandur")
                        .droppingPoint("Lakdikapul, Ameerpet, Gachibowli")
                        .status("ACTIVE")
                        .build());

                // Bangalore <-> Chennai (Route 2 & 3)
                schedules.add(Schedule.builder()
                        .bus(savedBuses.get(0)) // AC Sleeper
                        .route(savedRoutes.get(2)) // Blr -> Chennai
                        .travelDate(travelDate)
                        .departureTime(LocalTime.of(22, 0))
                        .arrivalTime(LocalTime.of(4, 15))
                        .ticketPrice(850.0)
                        .availableSeats(savedBuses.get(0).getTotalSeats())
                        .boardingPoint("Majestic, Indiranagar, Electronic City")
                        .droppingPoint("Poonamallee, Koyambedu")
                        .status("ACTIVE")
                        .build());

                schedules.add(Schedule.builder()
                        .bus(savedBuses.get(2)) // Non AC Sleeper
                        .route(savedRoutes.get(2)) // Blr -> Chennai
                        .travelDate(travelDate)
                        .departureTime(LocalTime.of(14, 0))
                        .arrivalTime(LocalTime.of(20, 15))
                        .ticketPrice(600.0)
                        .availableSeats(savedBuses.get(2).getTotalSeats())
                        .boardingPoint("Majestic, Silk Board")
                        .droppingPoint("Koyambedu")
                        .status("ACTIVE")
                        .build());

                schedules.add(Schedule.builder()
                        .bus(savedBuses.get(1)) // Luxury
                        .route(savedRoutes.get(3)) // Chennai -> Blr
                        .travelDate(travelDate)
                        .departureTime(LocalTime.of(23, 0))
                        .arrivalTime(LocalTime.of(5, 15))
                        .ticketPrice(950.0)
                        .availableSeats(savedBuses.get(1).getTotalSeats())
                        .boardingPoint("Koyambedu, Poonamallee")
                        .droppingPoint("Electronic City, Silk Board, Majestic")
                        .status("ACTIVE")
                        .build());

                // Mumbai <-> Pune (Route 4 & 5)
                schedules.add(Schedule.builder()
                        .bus(savedBuses.get(3)) // Semi Sleeper
                        .route(savedRoutes.get(4)) // Mumbai -> Pune
                        .travelDate(travelDate)
                        .departureTime(LocalTime.of(8, 0))
                        .arrivalTime(LocalTime.of(11, 30))
                        .ticketPrice(350.0)
                        .availableSeats(savedBuses.get(3).getTotalSeats())
                        .boardingPoint("Borivali, Andheri, Dadar, Vashi")
                        .droppingPoint("Wakad, Chandni Chowk, Swargate")
                        .status("ACTIVE")
                        .build());

                schedules.add(Schedule.builder()
                        .bus(savedBuses.get(3)) // Semi Sleeper
                        .route(savedRoutes.get(5)) // Pune -> Mumbai
                        .travelDate(travelDate)
                        .departureTime(LocalTime.of(16, 0))
                        .arrivalTime(LocalTime.of(19, 30))
                        .ticketPrice(350.0)
                        .availableSeats(savedBuses.get(3).getTotalSeats())
                        .boardingPoint("Swargate, Chandni Chowk, Wakad")
                        .droppingPoint("Vashi, Dadar, Andheri, Borivali")
                        .status("ACTIVE")
                        .build());

                // Delhi <-> Jaipur (Route 6 & 7)
                schedules.add(Schedule.builder()
                        .bus(savedBuses.get(2)) // Non AC Sleeper
                        .route(savedRoutes.get(6)) // Delhi -> Jaipur
                        .travelDate(travelDate)
                        .departureTime(LocalTime.of(23, 0))
                        .arrivalTime(LocalTime.of(4, 0))
                        .ticketPrice(550.0)
                        .availableSeats(savedBuses.get(2).getTotalSeats())
                        .boardingPoint("ISBT Kashmiri Gate, Dhaula Kuan")
                        .droppingPoint("Sindhi Camp, Transport Nagar")
                        .status("ACTIVE")
                        .build());

                schedules.add(Schedule.builder()
                        .bus(savedBuses.get(2)) // Non AC Sleeper
                        .route(savedRoutes.get(7)) // Jaipur -> Delhi
                        .travelDate(travelDate)
                        .departureTime(LocalTime.of(13, 0))
                        .arrivalTime(LocalTime.of(18, 0))
                        .ticketPrice(550.0)
                        .availableSeats(savedBuses.get(2).getTotalSeats())
                        .boardingPoint("Sindhi Camp, Transport Nagar")
                        .droppingPoint("Dhaula Kuan, ISBT Kashmiri Gate")
                        .status("ACTIVE")
                        .build());

                // Hyderabad <-> Vijayawada (Route 8 & 9)
                schedules.add(Schedule.builder()
                        .bus(savedBuses.get(1)) // Luxury
                        .route(savedRoutes.get(8)) // Hyd -> Vijayawada
                        .travelDate(travelDate)
                        .departureTime(LocalTime.of(6, 30))
                        .arrivalTime(LocalTime.of(12, 0))
                        .ticketPrice(750.0)
                        .availableSeats(savedBuses.get(1).getTotalSeats())
                        .boardingPoint("Ameerpet, Lakdikapul, LB Nagar")
                        .droppingPoint("Benz Circle, PNBS")
                        .status("ACTIVE")
                        .build());

                schedules.add(Schedule.builder()
                        .bus(savedBuses.get(0)) // AC Sleeper
                        .route(savedRoutes.get(9)) // Vijayawada -> Hyd
                        .travelDate(travelDate)
                        .departureTime(LocalTime.of(23, 15))
                        .arrivalTime(LocalTime.of(4, 45))
                        .ticketPrice(800.0)
                        .availableSeats(savedBuses.get(0).getTotalSeats())
                        .boardingPoint("PNBS, Benz Circle")
                        .droppingPoint("LB Nagar, Lakdikapul, Ameerpet")
                        .status("ACTIVE")
                        .build());

                // Bangalore <-> Kochi (Route 10 & 11)
                schedules.add(Schedule.builder()
                        .bus(savedBuses.get(0)) // AC Sleeper
                        .route(savedRoutes.get(10)) // Blr -> Kochi
                        .travelDate(travelDate)
                        .departureTime(LocalTime.of(20, 30))
                        .arrivalTime(LocalTime.of(6, 0))
                        .ticketPrice(1350.0)
                        .availableSeats(savedBuses.get(0).getTotalSeats())
                        .boardingPoint("Majestic, Silk Board, Salem")
                        .droppingPoint("Aluva, Vytila, Ernakulam")
                        .status("ACTIVE")
                        .build());

                schedules.add(Schedule.builder()
                        .bus(savedBuses.get(1)) // Luxury
                        .route(savedRoutes.get(11)) // Kochi -> Blr
                        .travelDate(travelDate)
                        .departureTime(LocalTime.of(21, 0))
                        .arrivalTime(LocalTime.of(6, 30))
                        .ticketPrice(1600.0)
                        .availableSeats(savedBuses.get(1).getTotalSeats())
                        .boardingPoint("Ernakulam, Vytila, Aluva")
                        .droppingPoint("Electronic City, Silk Board, Majestic")
                        .status("ACTIVE")
                        .build());
            }

            scheduleRepository.saveAll(schedules);
            System.out.println(">>> Seeded default buses, routes, and schedules successfully!");
        }
    }
}
