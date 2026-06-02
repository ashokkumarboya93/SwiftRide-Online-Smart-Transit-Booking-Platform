# ⚡ SwiftRide — Online Smart Transit Booking Platform

SwiftRide is an enterprise-grade, smart transit bus ticketing application designed with a high-performance startup aesthetic (inspired by Rapido's vibrant tech layout) and a seamless redBus-style interactive seat mapping and checkout process.

---

## 🛠️ Technology Stack
*   **Backend Core**: Java 21, Spring Boot 3.3.5, Spring Security (JWT-based token authorization)
*   **Database layer**: MySQL, Spring Data JPA (Hibernate)
*   **PDF Generation engine**: iTextPDF 5.x
*   **Frontend logic**: Vanilla ES6 JavaScript (token-based fetch client), Bootstrap 5, FontAwesome 6 icons
*   **Styling**: Premium custom Vanilla CSS (featuring glassmorphism, responsive grid forms, and transition shadows)

---

## 🚀 Key Features

*   **Interactive Seat Selector**: A realistic, modern bus cabin representation showing occupied and available slots. Elements are styled specifically with headrests, lower cushions, and status indicators.
*   **Glassmorphic Search Widget**: Rich auto-completing inputs that dynamically query cities and highlight matched characters anywhere inside the string.
*   **Polished Checkout Overlay**: A compact modal presenting three payment pathways:
    1.  **UPI QR Code**: Renders a dynamic payment code based on your checkout total.
    2.  **Credit/Debit Card**: Secure dummy gateway processing form.
    3.  **Net Banking**: Selection dropdown for popular banks.
*   **Secure Payment Verification**: Interactive progress indicators displaying state authorization animations before final seat allocation.
*   **Premium Boarding Pass Generator**: Instantly downloads a clean digital boarding pass ticket featuring flight-style headers, passenger manifests, boarding information, and a vector-drawn mock barcode.
*   **Admin Analytics Hub**: Administrative stats console with dynamic chart data reporting on active bookings, route yields, and capacity ratios.

---

## 🏗️ Architecture Design

```mermaid
graph TD
    User[Client Browser] -->|REST Request + JWT| AuthController[Auth Controller /api/auth/*]
    User -->|REST Request + JWT| SearchController[Search Controller /api/search/*]
    User -->|REST Request + JWT| BookingController[Booking Controller /api/booking/*]
    
    subgraph Spring Boot Application Layer
        AuthController --> AuthService[Auth Service]
        SearchController --> RouteService[Route Service]
        BookingController --> BookingService[Booking Service]
        BookingService --> TicketService[Ticket Service]
    end
    
    subgraph Data & Storage Layer
        AuthService --> DB[(MySQL Database)]
        RouteService --> DB
        BookingService --> DB
        TicketService -->|iText PDF| LocalFilesystem[Local Directory /tickets]
    end
```

---

## 🔑 Default Credentials

### Administrator Dashboard
*   **URL**: `http://localhost:8080/admin/dashboard.html`
*   **Username (Email)**: `admin@swiftride.com`
*   **Password**: `Admin@123`

### Seeded Transit Routes
The application starts pre-seeded with routes and schedules across **10+ major cities**:
*   *Hyderabad ⇄ Bangalore*
*   *Bangalore ⇄ Chennai*
*   *Mumbai ⇄ Pune*
*   *Delhi ⇄ Jaipur*
*   *Hyderabad ⇄ Vijayawada*
*   *Bangalore ⇄ Kochi*

---

## ⚡ Setup & Execution

### 1. Database Setup
Ensure you have MySQL running locally. Create the target schema:
```sql
CREATE DATABASE swiftride_db;
```
Configure your connection properties inside `src/main/resources/application.properties` (defaults to username `root` and password `root`).

### 2. Launching the App
Build and start the Spring Boot application using Maven:
```bash
mvn clean spring-boot:run
```
The database structure will initialize automatically, and the application's built-in seeder will populate the schedules.

### 3. Verify & Access
Open your browser and navigate to:
```url
http://localhost:8080
```
Try searching for **"Bangalore"** to **"Kochi"** on any date this week to select seats and experience the secure animated UPI payment flow.
