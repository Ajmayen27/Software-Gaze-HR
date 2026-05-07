# SoftwareGaze HR - Backend System

Welcome to the backend repository of the **SoftwareGaze HR Management Portal**. This project is an Employee and HR administration API built with **Spring Boot**, **Java 17**, **Gradle**, and **PostgreSQL**.

## About The Project

SoftwareGaze HR is designed to be the central system of record for a company's workforce. It helps replace scattered spreadsheets and disconnected databases with a secure backend for onboarding, employee directory management, salary frameworks, payroll processing, payslips, and document storage.

The system links employee records into the organization's structure by tracking location, shift, department, designation, manager, salary group, annual CTC, bank accounts, and login identity.

---

## Core Modules

### 1. Unified Employee Lifecycle

The employee module stores HR data in practical sections:

* **Basic and Personal Info:** Name, employee ID, contact details, demographics, address, and joining date.
* **Company Relations:** Location, shift, department, designation, manager reporting line, and manager flag.
* **Work Logistics:** Probation dates, notice dates, employment status, and end date.
* **Financials and Bank:** Annual CTC, salary group, and multiple employee bank accounts with primary account support.
* **Documents:** Employee profile and KYC-style document metadata and binary storage.

### 2. Global Lookups

Lookup management provides the organizational building blocks used by employees and payroll:

* **Locations**
* **Departments**
* **Designations**
* **Shifts**
* **Salary Groups**

Salary groups include a `basicSalaryPercentage`, which is used by payroll to derive monthly basic salary from annual CTC.

### 3. Payroll Management

Payroll is implemented as a monthly process that converts employee CTC and assigned salary group components into payslips.

Main payroll entities:

* **SalaryComponent:** Earnings, deductions, taxes, and employer contributions.
* **PayrollRun:** Monthly payroll batch with `DRAFT`, `PROCESSED`, and `APPROVED` states.
* **EmployeePayroll:** Per-employee payslip totals for a payroll run.
* **PayrollItem:** Line items for each earning, deduction, or employer contribution.

Supported component types:

* `EARNING`
* `DEDUCTION`
* `EMPLOYER_CONTRIBUTION`

Supported calculation types:

* `FIXED`
* `PERCENTAGE_OF_BASIC`
* `PERCENTAGE_OF_GROSS`
* `PERCENTAGE_OF_CTC`

#### Salary Calculation Example

Example monthly salary in BDT:

* Basic Salary: `30,000`
* House Rent: `15,000`
* Medical Allowance: `3,000`
* Conveyance: `2,000`

Gross Salary:

```text
30,000 + 15,000 + 3,000 + 2,000 = 50,000
```

Deductions:

```text
Employee PF, 10% of Basic = 3,000
Income Tax = 2,000
Total Deductions = 5,000
```

Net Salary:

```text
50,000 - 5,000 = 45,000
```

CTC:

```text
Gross Salary + Employer PF
50,000 + 3,000 = 53,000
```

### 4. Role-Based Identity and Authentication

The system connects HR records with authenticated software access:

* **JWT Authentication:** Stateless Bearer token authentication with refresh token support.
* **User Provisioning:** Employees can be linked to application users for login.
* **RBAC Controls:** API access is guarded by `ADMIN`, `MANAGER`, and `EMPLOYEE` roles.

### 5. Bulk Operations and Document Safety

* **CSV Import:** Admins can import employees through `/employees/import`.
* **Document Uploads:** Employee documents can be uploaded, listed, downloaded, and deleted based on role permissions.

---

## Tech Stack and Requirements

* **Language:** Java 17+
* **Framework:** Spring Boot
* **Build Tool:** Gradle
* **Database:** PostgreSQL
* **ORM:** Hibernate / Spring Data JPA
* **Security:** Spring Security with JWT
* **API Documentation:** Springdoc OpenAPI / Swagger UI

---

## Environment Configuration

The application requires environment variables for database access and JWT signing. Provide a `.env` file at the project root, or configure matching system environment variables:

```env
DATASOURCE_URL=jdbc:postgresql://<HOST>:<PORT>/<DATABASE_NAME>
DATASOURCE_USER=<YOUR_DB_USER>
DATASOURCE_PASSWORD=<YOUR_DB_PASSWORD>
DATASOURCE_DRIVER=org.postgresql.Driver
JWT_SECRET=<YOUR_LONG_256_BIT_SECRET_KEY>
```

---

## Getting Started

### 1. Build the Project

```bash
./gradlew build -x test
```

### 2. Run the Server

```bash
./gradlew bootRun
```

By default, the server runs on port **8081**:

```text
http://localhost:8081/api/v1
```

---

## API Documentation

Once the server is running, Swagger UI is available at:

* **Swagger UI:** `http://localhost:8081/api/v1/swagger-ui.html`
* **OpenAPI JSON:** `http://localhost:8081/api/v1/api-docs`

---

## Main API Areas

### Authentication

* `POST /auth/login`
* `POST /auth/refresh-token`

### Employees

* `GET /employees`
* `POST /employees`
* `GET /employees/{id}`
* `PUT /employees/{id}`
* `PATCH /employees/{id}/status`
* `DELETE /employees/{id}`
* `POST /employees/import`

### My Profile

* `GET /my-profile`
* `PUT /my-profile`
* `PATCH /my-profile/change-password`
* `GET /my-profile/documents`
* `POST /my-profile/documents/{documentType}`
* `GET /my-profile/payslips`
* `GET /my-profile/payslips/{id}/download`

### Lookups

* `GET /departments`
* `GET /designations`
* `GET /locations`
* `GET /shifts`
* `GET /salary-groups`

### Salary Components

* `GET /salary-components`
* `POST /salary-components`
* `PUT /salary-components/{id}`
* `DELETE /salary-components/{id}`
* `GET /salary-groups/{id}/components`
* `POST /salary-groups/{id}/components`

### Payroll Runs

* `POST /payroll-runs`
* `GET /payroll-runs`
* `GET /payroll-runs/{id}`
* `POST /payroll-runs/{id}/process`
* `POST /payroll-runs/{id}/approve`
* `GET /payroll-runs/{id}/payslips`

### Payslips

* `GET /employees/{id}/payslips`
* `GET /payslips/{id}`
* `GET /payslips/{id}/download`
* `GET /my-profile/payslips/{id}/download`

---

## Payroll Workflow

1. Create or update a salary group with a basic salary percentage.
2. Add salary components to that salary group.
3. Assign the salary group and annual CTC to employees.
4. Create a monthly payroll run.
5. Process the payroll run to generate employee payslips.
6. Review generated gross salary, deductions, net salary, employer contributions, and CTC.
7. Approve the payroll run.
8. Employees can view their payslips through `/my-profile/payslips`.

Example salary group component payload:

```json
{
  "name": "Employee PF",
  "description": "Provident fund employee contribution",
  "type": "DEDUCTION",
  "calculationType": "PERCENTAGE_OF_BASIC",
  "value": 10,
  "displayOrder": 10,
  "active": true
}
```

Example payroll run payload:

```json
{
  "month": 4,
  "year": 2026,
  "notes": "April 2026 payroll",
  "processImmediately": true
}
```

---

## Application Architecture Notes

### Lazy Loading

The backend uses lazy loading for entity relations where possible. Some mappings and DTO conversion paths avoid exposing lazy proxies directly to API consumers.

### Pagination and Filtering

`GET /employees` supports paginated filtering with:

* `status`
* `locationId`
* `departmentId`
* `designationId`
* `shiftId`
* `search`
* `page`
* `size`
* `sortBy`
* `sortDir`

### Tests

The default `contextLoads` test requires datasource environment variables. If tests fail with `Cannot load driver class: ${DATASOURCE_DRIVER}`, ensure the test runtime receives the same datasource variables used by `bootRun`.

---

Developed and maintained for the SoftwareGaze ecosystem.
