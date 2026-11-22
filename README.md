# DIGITAL SUGGESTION BOX – CITIZEN SUGGESTION & FEEDBACK PORTAL FOR BBMP AND LOCAL GOVERNANCE

An enterprise-grade, secure, database-driven civic-tech web platform engineered for **Bruhat Bengaluru Mahanagara Palike (BBMP)** and municipal local governance bodies.

This centralized digital portal bridges the gap between citizens and municipal authorities, replacing paper-based suggestion boxes with real-time GPS-tagged civic reporting, automatic department triage, photo evidence verification, mobile OTP authentication, and transparent complaint lifecycle tracking.

---

## 1. System Architecture

```mermaid
flowchart TD
    subgraph Citizens["Citizens (Mobile & Desktop)"]
        C1["Mobile Number OTP Login"]
        C2["Submit Grievance / Suggestion"]
        C3["GPS Pinpoint & EXIF Photo Tagging"]
        C4["Track Live Status by ID"]
        C5["Public Grievance Feed"]
    end

    subgraph Frontend["Frontend Layer (Bootstrap 5, Leaflet, Chart.js)"]
        F1["Responsive UI & AJAX Fetch API"]
        F2["Interactive Leaflet OSM Maps"]
        F3["Binary Client EXIF GPS Reader"]
        F4["Real-Time OTP Timer & Cooldown"]
    end

    subgraph Backend["Backend Layer (Spring Boot / Java 17-26)"]
        B1["Spring Security & JWT Filter"]
        B2["OTP Service (SHA-256 Hashed, Rate-Limited)"]
        B3["Automatic Department Routing Engine"]
        B4["File Storage & EXIF Sanitation"]
        B5["Reporting & Analytics Engine (CSV/Charts)"]
        B6["Security Audit Trail Service"]
    end

    subgraph Database["Persistence Layer (MySQL 8+ / H2)"]
        D1[("users")]
        D2[("otp_verifications")]
        D3[("departments")]
        D4[("wards")]
        D5[("categories & subcategories")]
        D6[("suggestions & suggestion_locations")]
        D7[("suggestion_images")]
        D8[("status_history & official_responses")]
        D9[("notifications & audit_logs")]
    end

    subgraph Officials["Municipal Governance"]
        O1["Ward Officers (Review & Field Action)"]
        O2["Chief Engineers (Zonal Triage)"]
        O3["Municipal Admin (Departments & Categories)"]
        O4["Super Admin (Cross-Zone Audit Logs)"]
    end

    Citizens --> Frontend
    Frontend --> Backend
    Backend --> Database
    Backend --> Officials
```

---

## Use the Built-In Real-Time Simulator (Recommended — 100% Free & Instant)

This is the recommended way to demonstrate the portal:

1. Open http://localhost:8080/citizen-login.html.
2. Enter your mobile number (`7483788227`) and click **Send Verification OTP**.
3. A realistic smartphone notification banner slides down from the top with an incoming SMS sound chime:

   **MESSAGES • VK-BBMPGOV:** Your BBMP Citizen Redressal Portal OTP is: **`[6-DIGIT CODE]`**

4. Type that six-digit code into the box and click **Verify OTP & Continue**, or press Enter.
5. The demo simulates the normal OTP lifecycle: secure OTP hashing, five-minute expiry, 45-second resend cooldown, five-attempt lockout, and JWT session.

“Demo Simulator is intended for local demonstrations. A production deployment must use a configured SMS provider, production secrets, and secure infrastructure.”

---

## 2. Technology Stack

| Layer | Technologies Used |
|---|---|
| **Frontend** | HTML5, CSS3, JavaScript (ES6+), Bootstrap 5.3, Bootstrap Icons, Leaflet.js (OpenStreetMap), Chart.js |
| **Backend** | Java 17/21/26, Spring Boot 3.3, Spring Security, Spring Data JPA, REST APIs, Maven |
| **Database** | MySQL 8.0+ / H2 (In-memory dual profile for instant local execution) |
| **Authentication** | Indian Mobile Number OTP (Random 6-digit, SHA-256 hashed, 5-min validity, 45s cooldown, max 5 attempts), JWT Tokens, BCrypt password hashing for officials |
| **Integrations** | Browser HTML5 Geolocation API, Pure JS Client EXIF parser + Drew Noakes Metadata Extractor, SMS Gateway Interface (Mock/Twilio/Fast2SMS) |
| **Styling** | Government Civic Palette (Deep Navy Blue `#0B2545`, Karnataka Forest Green `#006B38`) |

---

## 3. User Roles & Access Control Matrix

| Role | Permissions & Capabilities |
|---|---|
| **CITIZEN** | • Mobile OTP registration & login<br>• Submit suggestions, feedback, civic complaints, and safety hazards<br>• Choose public, private, or anonymous public submission<br>• Upload up to 5 photos with automatic GPS EXIF extraction<br>• Pinpoint exact GPS coordinates on interactive Leaflet map<br>• Track submission by unique tracking ID (e.g., `BBMP-2026-000101`)<br>• View 5-step visual progress timeline and official responses<br>• Receive in-app notifications and SMS updates |
| **DEPARTMENT OFFICER** | • View assigned grievances for their specific municipal department<br>• Inspect submitted photographs, GPS coordinates, and landmark details<br>• Update workflow status (Under Review, Assigned, In Progress, Resolved, Closed)<br>• Enter public remarks (dispatched to citizen) and restricted internal notes<br>• Publish official responses on the public grievance portal |
| **ADMIN** | • Access administrative dashboard with citywide real-time metrics<br>• Reassign departments and re-route complaints with audit logging<br>• CRUD management for Municipal Departments, Categories, Subcategories, and Wards<br>• Generate executive analytics reports with Chart.js visualizations<br>• Export full grievance data to CSV for departmental reviews |
| **SUPER ADMIN** | • Full system administration across all 8 BBMP zones<br>• User & officer role configuration<br>• Complete system-wide security audit trail monitoring |

---

## 4. Mobile OTP Authentication Workflow

```
Citizen enters 10-digit Indian mobile number
    │
    ▼
Validates mobile number: /^[6-9]\d{9}$/
    │
    ▼
Checks rate limiting (max 5 requests per 10 minutes) & resend cooldown (45s)
    │
    ▼
Generates cryptographic 6-digit random OTP
    │
    ▼
Stores SHA-256 hashed OTP in `otp_verifications` table (valid for 5 minutes)
    │
    ▼
Dispatches SMS via integrated SMS gateway (Mock mode displays code in dev banner/console)
    │
    ▼
Citizen enters 6-digit OTP
    │
    ▼
Backend verifies OTP hash, checks expiry, tracks attempt count (max 5)
    │
    ▼
On success: marks OTP as verified to prevent reuse, issues JWT session token
    │
    ▼
Redirects to Citizen Dashboard!
```

---

## 5. Automatic Department Routing Engine

The routing engine dynamically inspects the **Category**, **Subcategory**, and **Ward** upon grievance creation and automatically assigns the designated BBMP municipal department:

| Category | Subcategory | Road Classification | Routed Department | Priority |
|---|---|---|---|---|
| **Roads** | Potholes | Local Streets & Arterial Roads | Roads & Infrastructure Department | HIGH |
| **Roads** | Damaged Roads | Sub-Arterial Roads | Roads & Infrastructure Department | MEDIUM |
| **Roads** | Waterlogging on Road | Flyovers and Underpasses | Roads & Infrastructure Department | HIGH |
| **Roads** | Traffic-related Issues | Service Roads | Public Safety & Traffic Engineering | MEDIUM |
| **Water Supply & Sanitation** | Water Pipe Leakage | N/A | Water Supply & Sewerage Board (BWSSB) | HIGH |
| **Water Supply & Sanitation** | Contaminated Water | N/A | Water Supply & Sewerage Board (BWSSB) | EMERGENCY |
| **Water Supply & Sanitation** | Sewage Overflow | N/A | Water Supply & Sewerage Board (BWSSB) | HIGH |
| **Water Supply & Sanitation** | Blocked Drainage / Open Drains | N/A | Storm Water Drains (SWD) Department | HIGH |
| **Waste Management** | Garbage Not Collected | N/A | Solid Waste Management Department | MEDIUM |
| **Waste Management** | Illegal Garbage Dumping | N/A | Solid Waste Management Department | HIGH |
| **Infrastructure & Works** | Broken Streetlights | N/A | Electrical & Public Lighting Department | MEDIUM |
| **Infrastructure & Works** | Park Maintenance | N/A | Horticulture & Public Property | LOW |
| **Safety** | Open Manholes | N/A | Storm Water Drains (SWD) Department | EMERGENCY |
| **Safety** | Exposed Electrical Wires | N/A | Electrical & Public Lighting Department | EMERGENCY |
| **Safety** | Unsafe Public Areas | N/A | Public Safety & Traffic Engineering | HIGH |

---

## 6. Project Structure

```
voice of citizen2/
├── backend/
│   ├── pom.xml                               # Maven project definition
│   └── src/
│       ├── main/
│       │   ├── java/com/bbmp/suggestionbox/
│       │   │   ├── SuggestionBoxApplication.java  # Spring Boot Main Entry
│       │   │   ├── config/                   # SecurityConfig, WebMvcConfig
│       │   │   ├── security/                 # JwtTokenProvider, JwtFilter
│       │   │   ├── entity/                   # 15 Normalized JPA Entities
│       │   │   ├── repository/               # 15 Spring Data JPA Repositories
│       │   │   ├── dto/                      # Request / Response DTOs
│       │   │   ├── service/                  # OtpService, Routing, Reporting
│       │   │   ├── controller/               # 6 REST Controllers
│       │   │   ├── exception/                # GlobalExceptionHandler
│       │   │   └── util/                     # TrackingIdGenerator, ExifExtractor
│       │   └── resources/
│       │       ├── application.properties    # H2 dev profile
│       │       ├── application-mysql.properties # MySQL 8 production profile
│       │       ├── schema.sql                # Complete DDL Schema
│       │       └── data.sql                  # Seed data
│       └── test/                             # JUnit 5 & Mockito test suites
├── frontend/
│   ├── index.html                            # Public Portal Landing Page
│   ├── citizen-login.html                    # Mobile OTP Authentication
│   ├── citizen-dashboard.html                # Citizen Metrics & Submissions
│   ├── submit-suggestion.html                # Grievance Submission Form
│   ├── submission-confirmation.html          # Confirmation & Tracking Card
│   ├── my-submissions.html                   # Citizen Submission History
│   ├── track-status.html                     # Visual 5-Step Status Timeline
│   ├── public-feed.html                      # Public Grievance Feed
│   ├── notifications.html                    # Notifications Center
│   ├── citizen-profile.html                  # Citizen Profile Management
│   ├── official-login.html                   # Official Staff Login
│   ├── official-dashboard.html               # Officer Government Dashboard
│   ├── complaint-review.html                 # Review, Remarks & Actions
│   ├── department-management.html            # Admin Department CRUD
│   ├── category-management.html              # Admin Category CRUD
│   ├── ward-management.html                  # Admin Ward CRUD
│   ├── analytics-reports.html                # Executive Analytics & Charts
│   ├── user-management.html                  # User Accounts Management
│   ├── audit-logs.html                       # Security Audit Trail
│   ├── css/                                  # main.css, dashboard.css
│   ├── js/                                   # api.js, auth.js, map.js, exif-helper.js, submission.js, official.js, reports.js
│   └── assets/                               # logo.svg
├── server/
│   └── AppServer.java                        # Standalone pure Java Web & REST Server
├── database/
│   ├── 01_schema.sql                         # MySQL 8+ DDL
│   └── 02_seed_data.sql                      # Bangalore Seed Data
├── uploads/                                  # Directory for uploaded images
├── .env.example                              # Environment configuration template
├── run.bat                                   # 1-Click Windows Launcher
└── run.sh                                    # 1-Click Linux / macOS Launcher
```

---

## 7. How to Run the Application

The **Spring Boot backend** serves as the single application runtime, delivering both the static frontend and all secure REST APIs on port 8080.

### Option A: 1-Click Launch (Recommended)
On Linux / macOS:
```bash
./run.sh
```

On Windows (Command Prompt or PowerShell):
```cmd
.\run.bat
```

This boots the Spring Boot backend with the `demo` profile enabled, serving both the complete civic frontend and all REST endpoints at `http://localhost:8080/index.html`.

### Option B: Maven CLI Directly
```bash
cd backend
mvn spring-boot:run
```

To run against a local MySQL database in production profile:
```bash
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=prod
```

---

## 8. Demo Credentials & Simulator

### Citizen Mobile OTP Login (Demo Simulator)
- **Mobile Number:** `7483788227` (or any valid 10-digit Indian mobile number)
- **Demo Simulator:** Click **Send Verification OTP**. A realistic smartphone notification banner slides down from the top with an incoming SMS sound chime displaying your cryptographically generated 6-digit OTP.

### Official & Administrative Logins
All official accounts are pre-configured with secure BCrypt-hashed passwords:
- **Central Administrator:** `admin@bbmp.gov.in` / Password: `Admin@123`
- **Roads Division Engineer:** `officer.roads@bbmp.gov.in` / Password: `Officer@123`
- **BWSSB Water Board Officer:** `officer.water@bbmp.gov.in` / Password: `Officer@123`
- **Solid Waste Health Officer:** `officer.waste@bbmp.gov.in` / Password: `Officer@123`
- **Super Administrator:** `superadmin@bbmp.gov.in` / Password: `Admin@123`

---

## 9. Sample Tracking IDs for Instant Testing
- **`BBMP-2026-000101`** – Severe Potholes on 80 Feet Road (Status: In Progress)
- **`BBMP-2026-000102`** – Exposed High-Voltage Cable (Status: Assigned / EMERGENCY)
- **`BBMP-2026-000103`** – Sewage Overflow near Bellandur (Status: Under Review)
- **`BBMP-2026-000104`** – Smart Segregation Bins in HSR Park (Status: Resolved)
- **`BBMP-2026-000105`** – Broken Streetlights in Indiranagar (Status: Submitted / Anonymous)
