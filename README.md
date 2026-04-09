# SoftwareGaze HR - Backend System

Welcome to the backend repository of the **SoftwareGaze HR Management Portal**. This project is a robust, enterprise-grade Employee and HR administration API built with **Spring Boot 3**, **Java 17**, and **PostgreSQL**. 

## 📖 About The Project

SoftwareGaze HR is designed to be the central truth-system for a company's workforce. It was developed to eliminate scattered spreadsheets and disconnected databases by providing a single, highly-secure backend that handles onboarding, directory tracking, salary frameworks, and document storage securely. 

Rather than treating employees as flat data tables, this system links them intelligently into the organization's greater hierarchy—tracking which Location they work in, what Shift they are assigned, their specific Department/Designation, and the Manager they report to.

---

## 🧩 Core Modules Explained

### 1. Unified Employee Lifecycle 
At the heart of the system is the Employee lifecycle architecture. We break down the heavy Employee schema into logical segments:
* **Basic & Personal Info:** Demographics, addresses, contact information.
* **Company Relations:** Hierarchy tracking, location deployment, shift tracking, and manager linking (`reportTo` structure).
* **Work Logistics & Notice Ranges:** Start dates, probationary timelines, notice periods, and termination bounds.
* **Financials & Bank:** Annual CTC mapped against dynamically calculated basic salaries, holding a 1-to-many relationship with multiple bank accounts (identifying Primary accounts).

### 2. Global Lookups (The Building Blocks)
Before onboarding employees, administrators setup the organizational blocks. The `Lookup Management` logic controls:
* **Locations:** Global or Multi-office locations.
* **Departments & Designations:** Categorization of teams (e.g., Engineering -> Junior Developer).
* **Shifts:** Time boundaries for operations tracking.
* **Salary Groups:** Advanced template mapping that automatically extracts the "Basic Salary Percentage" out of the Annual CTC for accounting endpoints.

### 3. Role-Based Identity & Authentication
The system seamlessly merges HR records with digital software access:
* **Stateless JWT Security:** Utilizing Bearer tokens with strict expiration and refresh capabilities.
* **Integrated Auto-Creation:** If `allowLogin` is set during employee creation, the backend automatically provisions a secure, encrypted `User` identity for them to authenticate with.
* **RBAC Controls:** Endpoints are heavily guarded behind `ADMIN`, `MANAGER`, and `EMPLOYEE` hierarchies—protecting sensitive mutations while allowing cross-reading where permitted.

### 4. Bulk Operations & Document Safety 
* **CSV Importer:** Rapidly onboard an entire team or legacy database via the `/import` endpoint, which parses standard HR columns instantly into full database hierarchies.
* **Stateful Document Vaults:** Specific KYC (Know Your Customer) upload endpoints designed to capture image processing of highly sensitive documents (PAN, Voter ID, Driving License) exclusively allowing vetted manager supervision.

---

## 🛠️ Tech Stack & Requirements

* **Language**: Java 17+
* **Framework**: Spring Boot 3.x
* **Build Tool**: Gradle
* **Database**: PostgreSQL (Relational)
* **ORM:** Hibernate / Spring Data JPA
* **Security**: Spring Security with JSON Web Tokens (JWT)
* **API Documentation**: Springdoc OpenAPI (Swagger UI)

---

## ⚙️ Environment Configuration

The application requires environment variables for secure database matching and JWT secrets. 

You need to provide a `.env` file at the root level, or configure system variables matching these exact keys:

```yaml
DATASOURCE_URL=jdbc:postgresql://<HOST>:<PORT>/<DATABASE_NAME>
DATASOURCE_USER=<YOUR_DB_USER>
DATASOURCE_PASSWORD=<YOUR_DB_PASSWORD>
DATASOURCE_DRIVER=org.postgresql.Driver
JWT_SECRET=<YOUR_LONG_256_BIT_SECRET_KEY>
```

---

## 🏃 Getting Started

### 1. Build the Project
Uses Gradle to build the project and assemble into an executable output.
```bash
./gradlew build -x test
```

### 2. Run the Server
Boots the application on your local machine using the Spring Boot gradle plugin.
```bash
./gradlew bootrun
```

By default, the server runs on port **8081**:
`http://localhost:8081/api/v1`

---

## 📚 API Documentation

Once the server is running, you can access the beautiful standard Swagger UI to test and interact with the endpoints safely without needing a REST client.

* **Swagger UI Path:** `http://localhost:8081/api/v1/swagger-ui.html`
* **Raw JSON Mapping:** `http://localhost:8081/api/v1/api-docs`

---

## 🗃️ Application Architecture Details

### Important Request Note (FetchType fixes)
The backend leverages lazy loading extensively for high performance. However, due to JSON serialization loops and detached proxies resulting in `LazyInitializationException`, some critical relation mappings (like `Designation -> Department`) specify `FetchType.EAGER` and employ `@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})` on `BaseEntity`.

### Rich Pagination & Filtering Specs
The `GET /employees` endpoint supports rich paginated querying allowing the frontend table elements to sort natively:
* `status` (`ACTIVE`/`INACTIVE`)
* `locationId`, `departmentId`, `designationId`, `shiftId`
* `search` (*matches: name, email, phone, or employeeId dynamically*)

*Developed and Maintained for the SoftwareGaze Ecosystem.*
