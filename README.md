<div align="center">

# SoftwareGaze HR — Backend API

A comprehensive Human Resource Management System built with Spring Boot, providing secure employee lifecycle management, automated payroll processing, real-time client support, and role-based access control.

![Java](https://img.shields.io/badge/Java-17-orange?style=flat-square&logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.0.5-brightgreen?style=flat-square&logo=springboot)
![Gradle](https://img.shields.io/badge/Gradle-9.4.1-02303A?style=flat-square&logo=gradle)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Latest-336791?style=flat-square&logo=postgresql)
![JWT](https://img.shields.io/badge/JWT-0.12.6-black?style=flat-square&logo=jsonwebtokens)
![License](https://img.shields.io/badge/License-Proprietary-red?style=flat-square)

**Base URL:** `http://localhost:8081/api/v1` &nbsp;|&nbsp; **Swagger UI:** `http://localhost:8081/api/v1/swagger-ui.html`

</div>

---

## Table of Contents

- [Overview](#overview)
- [Tech Stack](#tech-stack)
- [Prerequisites](#prerequisites)
- [Getting Started](#getting-started)
- [Environment Configuration](#environment-configuration)
- [Core Modules](#core-modules)
  - [Authentication & Authorization](#1-authentication--authorization)
  - [Employee Lifecycle Management](#2-employee-lifecycle-management)
  - [Organizational Lookups](#3-organizational-lookups)
  - [Payroll Management](#4-payroll-management)
  - [Client Management](#5-client-management)
  - [Support Ticket System](#6-support-ticket-system)
  - [Expense Management](#7-expense-management)
- [API Reference](#api-reference)
- [WebSocket Integration](#websocket-integration)
- [Workflows](#workflows)
  - [Payroll Workflow](#payroll-workflow)
  - [Client Support Workflow](#client-support-workflow)
- [Architecture Notes](#architecture-notes)

---

## Overview

SoftwareGaze HR is the central system of record for workforce administration. It replaces scattered spreadsheets and disconnected tools with a unified, secure API covering the full employee lifecycle — from onboarding and document storage to salary processing, payslip generation, and external client support.

Key capabilities at a glance:

- **Employee Management** — Complete employee profiles with organizational structure, KYC documents, and bulk CSV import
- **Payroll Engine** — Monthly payroll runs with configurable salary components, automated calculations, and PDF payslip generation
- **Support Ticket System** — Real-time WebSocket-powered client support with role-based access, image attachments, and email notifications
- **Expense Tracking** — Expense logging with categorization, slip uploads, and PDF report generation
- **Role-Based Security** — Five-tier JWT authentication with method and endpoint-level authorization

---

## Tech Stack

| Category | Technology | Version |
|---|---|---|
| Language | Java | 17 |
| Framework | Spring Boot | 4.0.5 |
| Build Tool | Gradle | 9.4.1 |
| Database | PostgreSQL | Latest |
| ORM | Spring Data JPA / Hibernate | (BOM managed) |
| Security | Spring Security + JJWT | 0.12.6 |
| Real-time | Spring WebSocket + STOMP | (BOM managed) |
| DTO Mapping | MapStruct | 1.5.5.Final |
| PDF Generation | Apache PDFBox | 3.0.3 |
| API Docs | SpringDoc OpenAPI (Swagger UI) | 2.8.6 |
| Email | Spring Mail | (BOM managed) |
| Boilerplate | Lombok | (BOM managed) |

---

## Prerequisites

Before running the application, ensure the following are installed and available:

- **Java 17+** — [Download OpenJDK](https://adoptium.net/)
- **PostgreSQL** — A running instance with a database created (e.g., `SoftGazeHR`)
- **Gradle** — The project ships with the Gradle Wrapper (`gradlew`); no separate installation required
- **SMTP Server** — Gmail or any SMTP provider for email notifications (optional but recommended)

---

## Getting Started

### 1. Clone the Repository

```bash
git clone <repository-url>
cd SoftwareGazeHR
```

### 2. Configure Environment Variables

Create a `.env` file at the project root (see [Environment Configuration](#environment-configuration) for all required variables).

### 3. Create the Database

```sql
CREATE DATABASE "SoftGazeHR";
```

The application uses `spring.jpa.hibernate.ddl-auto: update`, so all tables are created automatically on first run.

### 4. Build the Project

```bash
# Windows
gradlew.bat build -x test

# Linux / macOS
./gradlew build -x test
```

### 5. Run the Server

```bash
# Windows
gradlew.bat bootRun

# Linux / macOS
./gradlew bootRun
```

The server starts on port **8081** with context path `/api/v1`:

```
http://localhost:8081/api/v1
```

Swagger UI is available at:

```
http://localhost:8081/api/v1/swagger-ui.html
```

---

## Environment Configuration

Create a `.env` file at the project root. The `build.gradle` bootRun task automatically injects these values as environment variables:

```env
# Database
DATASOURCE_URL=jdbc:postgresql://localhost:5432/SoftGazeHR
DATASOURCE_USER=postgres
DATASOURCE_PASSWORD=your_db_password
DATASOURCE_DRIVER=org.postgresql.Driver

# JWT
JWT_SECRET=your_256_bit_hex_secret_key

# Email (SMTP)
MAIL_HOST=smtp.gmail.com
MAIL_PORT=587
MAIL_USERNAME=your-email@gmail.com
MAIL_PASSWORD=your-gmail-app-password
SUPPORT_EMAIL=support@yourcompany.com

# CORS
FRONTEND_URL=http://localhost:5173
```

> **Note on Gmail:** Use an [App Password](https://support.google.com/accounts/answer/185833), not your account password. Two-factor authentication must be enabled on your Google account.

> **Note on JWT Secret:** The secret must be at least 256 bits (64 hex characters) for HS256 signing. Example: `404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970`

---

## Core Modules

### 1. Authentication & Authorization

JWT-based stateless authentication with a 5-tier role system.

**Roles:**

| Role | Description |
|---|---|
| `ROLE_ADMIN` | Full system access |
| `ROLE_MANAGER` | Employee and payroll visibility; cannot modify system config |
| `ROLE_EMPLOYEE` | Self-service profile and payslip access only |
| `ROLE_SUPPORT_STAFF` | Client and support ticket management; no HR/payroll access |
| `ROLE_CLIENT` | Own support tickets and profile only |

**Token configuration:**
- Access token TTL: **1 day**
- Refresh token TTL: **7 days**

**Public endpoints** (no authentication required):

```
POST   /auth/login
POST   /auth/refresh-token
POST   /auth/logout
POST   /auth/register          (initial admin setup)
GET    /actuator/health
GET    /swagger-ui/**
GET    /v3/api-docs/**
WS     /ws/**
```

---

### 2. Employee Lifecycle Management

A comprehensive employee record organized into six sections:

| Section | Fields |
|---|---|
| **Basic Info** | Employee ID (auto-generated), full name, personal email, work email, phone, joining date, status |
| **Personal Info** | Gender, date of birth, address, marital status |
| **Company Relations** | Location, shift, department, designation, reporting manager, manager flag |
| **Work Logistics** | Probation start/end, notice date, employment status, end date |
| **Financials** | Annual CTC, salary group assignment |
| **Bank & Documents** | Multiple bank accounts (primary support), KYC documents (profile image, PAN, driving license, voter ID) |

**Employee IDs** are auto-generated in the format `EMP-0001`, `EMP-0002`, etc.

**Bulk import:** Admins can import multiple employees via CSV using `POST /employees/import`.

**Document storage:** Documents are stored as binary data in PostgreSQL and served with correct MIME type headers for inline viewing or download.

---

### 3. Organizational Lookups

Shared reference data used across employee records and payroll:

- **Locations** — Physical or remote work locations
- **Departments** — Organizational units
- **Designations** — Job titles and positions
- **Shifts** — Work shift schedules
- **Salary Groups** — Salary frameworks containing a `basicSalaryPercentage` used to derive monthly basic salary from annual CTC

---

### 4. Payroll Management

A structured monthly payroll process from setup to employee payslip download.

**Salary Components** define the building blocks of compensation:

| Type | Examples |
|---|---|
| `EARNING` | Basic Salary, House Rent, Medical Allowance, Conveyance |
| `DEDUCTION` | Employee PF, Income Tax |
| `EMPLOYER_CONTRIBUTION` | Employer PF, Gratuity |

**Calculation types:**

| Type | Description |
|---|---|
| `FIXED` | Fixed amount per month |
| `PERCENTAGE_OF_BASIC` | Percentage of derived basic salary |
| `PERCENTAGE_OF_GROSS` | Percentage of gross salary |
| `PERCENTAGE_OF_CTC` | Percentage of annual CTC / 12 |

**Payroll Run States:** `DRAFT` → `PROCESSED` → `APPROVED`

**Salary Calculation Example (BDT):**

```
Annual CTC:       600,000
Basic (50%):       30,000  ← basicSalaryPercentage applied to CTC/12

Earnings:
  Basic Salary:   30,000
  House Rent:     15,000   (50% of Basic)
  Medical:         3,000   (Fixed)
  Conveyance:      2,000   (Fixed)
  ─────────────────────
  Gross:          50,000

Deductions:
  Employee PF:     3,000   (10% of Basic)
  Income Tax:      2,000   (Fixed)
  ─────────────────────
  Total Deductions: 5,000

Net Salary:       45,000
Employer PF:       3,000   (10% of Basic)
CTC:              53,000   (Gross + Employer PF)
```

Approved payroll runs generate PDF payslips downloadable by admins, managers, and employees themselves via `/my-profile/payslips`.

---

### 5. Client Management

External client organizations that consume support services are managed here.

**Client IDs** are auto-generated (e.g., `CLT-0001`).

**Client profile fields:** Name, company name, contact email, phone, address, active status.

**Access tiers:**
- `ROLE_ADMIN` and `ROLE_SUPPORT_STAFF` — Full CRUD, status toggle, client ID generation
- `ROLE_CLIENT` — Self-service profile view and update via `/client-profile`

Clients authenticate using their `contactEmail` as the login email. The standard `POST /auth/login` endpoint handles both employee and client logins.

---

### 6. Support Ticket System

A full-featured client support module with real-time WebSocket messaging.

**Ticket lifecycle:**

```
OPEN → IN_PROGRESS → WAITING_FOR_CLIENT → RESOLVED → CLOSED
                                   ↑                      |
                                   └──────── REOPENED ─────┘
```

**Ticket fields:**

| Field | Description |
|---|---|
| Title | Short summary of the issue |
| Description | Detailed problem description |
| Category | `GENERAL`, `BILLING`, `TECHNICAL`, `BUG`, `FEATURE_REQUEST`, `OTHER` |
| Priority | `LOW`, `MEDIUM`, `HIGH`, `CRITICAL` — set by support staff, not client |
| Status | Current lifecycle stage |
| Assignee | Support staff or admin assigned to the ticket |
| Resolution Note | Summary added when resolving |
| Tags | Freeform tags added at resolution |

**Role capabilities:**

| Action | CLIENT | SUPPORT_STAFF | MANAGER | ADMIN |
|---|:---:|:---:|:---:|:---:|
| Create ticket | ✓ | | | |
| View own tickets | ✓ | | | |
| View all tickets | | ✓ | ✓ | ✓ |
| Assign & set priority | | ✓ | ✓ | ✓ |
| Message via REST / WS | ✓ | ✓ | ✓ | ✓ |
| Upload picture attachments | ✓ | ✓ | ✓ | ✓ |
| Resolve ticket | | ✓ | ✓ | ✓ |
| Close ticket | ✓ | | | |
| Reopen ticket | ✓ | | | |

**Picture attachment rules:**
- Maximum **3 images** per message
- Allowed types: `image/jpeg`, `image/jpg`, `image/png`, `image/webp`
- Maximum size: **5 MB** per image
- Pictures cannot be uploaded to a `CLOSED` ticket
- An uploaded picture can only be linked to a message by the same user who uploaded it

**Email notifications** are triggered on ticket creation, resolution, and admin replies.

---

### 7. Expense Management

Internal expense tracking for the organization with PDF reporting.

**Expense fields:** Amount, bill type, expense tag, date, optional transaction slip (image upload).

**Expense tags:** Categorized by an `ExpenseTag` enum (e.g., office supplies, travel, utilities).

**Reporting capabilities:**

| Report Type | Endpoint |
|---|---|
| Current month summary | `GET /expenses/summary/current-month` |
| Current year summary | `GET /expenses/summary/current-year` |
| Custom date range summary | `GET /expenses/summary` |
| Daily PDF report | `GET /expenses/reports/daily` |
| Monthly PDF report | `GET /expenses/reports/monthly` |
| Yearly PDF report | `GET /expenses/reports/yearly` |
| Current month PDF | `GET /expenses/reports/current-month` |
| Current year PDF | `GET /expenses/reports/current-year` |
| Custom range PDF | `GET /expenses/reports/range` |

All expense endpoints are restricted to `ROLE_ADMIN`.

---

## API Reference

All endpoints are prefixed with `/api/v1`. For interactive testing, use Swagger UI at `http://localhost:8081/api/v1/swagger-ui.html`.

### Authentication (`/auth`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `POST` | `/auth/register` | Public | Initial admin registration |
| `POST` | `/auth/login` | Public | Email + password login (employees, clients, support staff) |
| `POST` | `/auth/refresh-token` | Public | Exchange refresh token for new access token |
| `POST` | `/auth/logout` | Public | Invalidate refresh token |
| `POST` | `/auth/support-staff/register` | ADMIN | Register a new support staff user |
| `GET` | `/auth/support-staff` | ADMIN | List all support staff users |

**Login request:**
```json
{
  "email": "user@example.com",
  "password": "password123"
}
```

**Register support staff:**
```json
{
  "name": "Support Agent",
  "email": "support-agent@example.com",
  "password": "support123"
}
```

---

### Employees (`/employees`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `GET` | `/employees` | ADMIN, MANAGER | List employees (paginated, filterable) |
| `GET` | `/employees/{id}` | ADMIN, MANAGER, EMPLOYEE | Get employee by database ID |
| `GET` | `/employees/by-employee-id/{employeeId}` | ADMIN, MANAGER | Get by employee ID (e.g., EMP-0001) |
| `GET` | `/employees/next-employee-id` | ADMIN | Get next auto-generated employee ID |
| `POST` | `/employees` | ADMIN | Create employee |
| `PUT` | `/employees/{id}` | ADMIN | Update employee |
| `PATCH` | `/employees/{id}/status` | ADMIN | Toggle employee active/inactive status |
| `DELETE` | `/employees/{id}` | ADMIN | Delete employee |
| `POST` | `/employees/import` | ADMIN | Bulk import employees via CSV |
| `POST` | `/employees/{id}/documents/{documentType}` | ADMIN, MANAGER | Upload KYC document |
| `GET` | `/employees/{id}/documents` | ADMIN, MANAGER, EMPLOYEE | List document metadata |
| `GET` | `/employees/{id}/documents/{documentType}/download` | ADMIN, MANAGER, EMPLOYEE | Download document |
| `DELETE` | `/employees/{id}/documents/{documentType}` | ADMIN | Delete document |

**Employee list query parameters:**

| Parameter | Type | Description |
|---|---|---|
| `status` | String | Filter by `ACTIVE` or `INACTIVE` |
| `locationId` | Long | Filter by location |
| `departmentId` | Long | Filter by department |
| `designationId` | Long | Filter by designation |
| `shiftId` | Long | Filter by shift |
| `search` | String | Full-text search on name or employee ID |
| `page` | Integer | Page number (0-indexed) |
| `size` | Integer | Page size |
| `sortBy` | String | Field to sort by |
| `sortDir` | String | `asc` or `desc` |

---

### My Profile (`/my-profile`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `GET` | `/my-profile` | ADMIN, MANAGER, EMPLOYEE | Get own profile |
| `PUT` | `/my-profile` | ADMIN, MANAGER, EMPLOYEE | Update own personal fields |
| `PATCH` | `/my-profile/change-password` | ADMIN, MANAGER, EMPLOYEE | Change own password |
| `POST` | `/my-profile/documents/{documentType}` | ADMIN, MANAGER, EMPLOYEE | Upload own document |
| `GET` | `/my-profile/documents` | ADMIN, MANAGER, EMPLOYEE | List own documents |
| `GET` | `/my-profile/documents/{documentType}/download` | ADMIN, MANAGER, EMPLOYEE | Download own document |
| `GET` | `/my-profile/payslips` | ADMIN, MANAGER, EMPLOYEE | List own payslips |
| `GET` | `/my-profile/payslips/{id}/download` | ADMIN, MANAGER, EMPLOYEE | Download own payslip PDF |

---

### Lookups

| Method | Endpoint | Description |
|---|---|---|
| `GET / POST / PUT / DELETE` | `/departments` | Department management |
| `GET / POST / PUT / DELETE` | `/designations` | Designation management |
| `GET / POST / PUT / DELETE` | `/locations` | Location management |
| `GET / POST / PUT / DELETE` | `/shifts` | Shift management |
| `GET / POST / PUT / DELETE` | `/salary-groups` | Salary group management |

Listing endpoints are available to `ADMIN`, `MANAGER`, and `EMPLOYEE`. Create / update / delete operations are restricted to `ADMIN`.

---

### Salary Components (`/salary-components`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `GET` | `/salary-components` | ADMIN, MANAGER | List global salary components |
| `POST` | `/salary-components` | ADMIN | Create salary component |
| `PUT` | `/salary-components/{id}` | ADMIN | Update salary component |
| `DELETE` | `/salary-components/{id}` | ADMIN | Delete salary component |
| `GET` | `/salary-groups/{id}/components` | ADMIN, MANAGER | List components for a salary group |
| `POST` | `/salary-groups/{id}/components` | ADMIN | Assign component to salary group |

**Salary component payload:**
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

---

### Payroll Runs (`/payroll-runs`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `POST` | `/payroll-runs` | ADMIN | Create a payroll run |
| `GET` | `/payroll-runs` | ADMIN, MANAGER | List payroll runs |
| `GET` | `/payroll-runs/{id}` | ADMIN, MANAGER | Get payroll run details |
| `POST` | `/payroll-runs/{id}/process` | ADMIN | Process payroll (generate payslips) |
| `POST` | `/payroll-runs/{id}/approve` | ADMIN | Approve processed payroll |
| `GET` | `/payroll-runs/{id}/payslips` | ADMIN, MANAGER | List payslips in a run |
| `GET` | `/employees/{id}/payslips` | ADMIN, MANAGER | Get payslips for a specific employee |
| `GET` | `/payslips/{id}` | ADMIN, MANAGER | Get payslip detail |
| `GET` | `/payslips/{id}/download` | ADMIN, MANAGER | Download payslip PDF |

**Payroll run payload:**
```json
{
  "month": 4,
  "year": 2026,
  "notes": "April 2026 payroll",
  "processImmediately": true
}
```

---

### Clients (`/clients`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `POST` | `/clients` | ADMIN, SUPPORT_STAFF | Create client |
| `GET` | `/clients` | ADMIN, SUPPORT_STAFF | List clients (paginated) |
| `GET` | `/clients/{id}` | ADMIN, SUPPORT_STAFF | Get client details |
| `PUT` | `/clients/{id}` | ADMIN, SUPPORT_STAFF | Update client |
| `PATCH` | `/clients/{id}/status` | ADMIN, SUPPORT_STAFF | Activate or deactivate client |
| `DELETE` | `/clients/{id}` | ADMIN, SUPPORT_STAFF | Delete client |
| `GET` | `/clients/next-client-id` | ADMIN, SUPPORT_STAFF | Get next auto-generated client ID |
| `GET` | `/client-profile` | CLIENT | Get own client profile |
| `PUT` | `/client-profile` | CLIENT | Update own client profile |

**Create client payload:**
```json
{
  "name": "Md Altaf",
  "companyName": "SoftwareGaze Client Ltd",
  "contactEmail": "client@example.com",
  "phone": "01712345678",
  "address": "Dhaka, Bangladesh",
  "password": "client123"
}
```

---

### Support Tickets (`/support-tickets`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `POST` | `/support-tickets` | CLIENT | Create a new ticket |
| `GET` | `/support-tickets` | ADMIN, MANAGER, SUPPORT_STAFF, CLIENT | List tickets (filtered by role) |
| `GET` | `/support-tickets/{id}` | ADMIN, MANAGER, SUPPORT_STAFF, CLIENT | Get ticket details |
| `PATCH` | `/support-tickets/{id}/assign` | ADMIN, MANAGER, SUPPORT_STAFF | Assign ticket and set priority |
| `PATCH` | `/support-tickets/{id}/resolve` | ADMIN, MANAGER, SUPPORT_STAFF | Resolve ticket with notes and tags |
| `PATCH` | `/support-tickets/{id}/close` | CLIENT | Close a resolved ticket |
| `PATCH` | `/support-tickets/{id}/reopen` | CLIENT | Reopen a resolved or closed ticket |
| `POST` | `/support-tickets/{id}/messages` | All authenticated | Send message on ticket |
| `GET` | `/support-tickets/{id}/messages` | All authenticated | List messages on ticket |
| `POST` | `/support-tickets/{ticketId}/message-attachments` | All authenticated | Upload picture attachments (up to 3) |
| `GET` | `/support-tickets/{ticketId}/attachments/{attachmentId}/download` | All authenticated | Download attachment |

**Create ticket payload:**
```json
{
  "title": "Cannot access payslip",
  "description": "The download button is not working for my April payslip.",
  "category": "TECHNICAL"
}
```

**Assign ticket payload:**
```json
{
  "assignedToId": 10,
  "priority": "HIGH"
}
```

Priority values: `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`

**Send message payload:**
```json
{
  "message": "The issue happens after I click the download button.",
  "attachmentIds": [1, 2]
}
```

**Resolve ticket payload:**
```json
{
  "resolutionNote": "Fixed the payslip download response and verified PDF generation.",
  "tags": "PDF, Payroll, Backend"
}
```

**Picture upload request:**
```
POST /support-tickets/{id}/message-attachments
Content-Type: multipart/form-data

files=<image1>
files=<image2>
```

**Picture upload response:**
```json
{
  "success": true,
  "message": "Pictures uploaded successfully",
  "data": [
    {
      "id": 1,
      "fileName": "screenshot.png",
      "contentType": "image/png",
      "fileSize": 123456,
      "downloadUrl": "/api/v1/support-tickets/5/attachments/1/download",
      "createdAt": "2026-06-02T14:30:00"
    }
  ]
}
```

---

### Expenses (`/expenses`)

All expense endpoints require `ROLE_ADMIN`.

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/expenses` | Create expense (optional slip upload via multipart) |
| `GET` | `/expenses` | List expenses (filterable by date, tag, bill type) |
| `GET` | `/expenses/{id}` | Get expense details |
| `PUT` | `/expenses/{id}` | Update expense |
| `DELETE` | `/expenses/{id}` | Delete expense |
| `GET` | `/expenses/{id}/slip` | Download expense transaction slip |
| `DELETE` | `/expenses/{id}/slip` | Delete expense slip only |
| `GET` | `/expenses/summary` | Summary for a custom date range |
| `GET` | `/expenses/summary/current-month` | Summary for the current month |
| `GET` | `/expenses/summary/current-year` | Summary for the current year |
| `GET` | `/expenses/reports/daily` | Download daily PDF report |
| `GET` | `/expenses/reports/monthly` | Download monthly PDF report |
| `GET` | `/expenses/reports/yearly` | Download yearly PDF report |
| `GET` | `/expenses/reports/current-month` | Download current month PDF |
| `GET` | `/expenses/reports/current-year` | Download current year PDF |
| `GET` | `/expenses/reports/range` | Download custom date range PDF |

---

## WebSocket Integration

The support ticket chat system uses STOMP over WebSocket for real-time messaging.

**Connection:**
```
ws://localhost:8081/api/v1/ws?token=<JWT_ACCESS_TOKEN>
```

**Message broker destinations:**
- Simple broker prefixes: `/topic`, `/queue`
- Application destination prefix: `/app`
- User destination prefix: `/user`

**Subscribe to ticket messages:**
```
/topic/support-tickets/{ticketId}/messages
```

**Send a ticket message:**
```
/app/support-tickets/{ticketId}/messages
```

**Frontend example (using `@stomp/stompjs`):**

```js
import { Client } from "@stomp/stompjs";

const stomp = new Client({
  brokerURL: `ws://localhost:8081/api/v1/ws?token=${accessToken}`,
  reconnectDelay: 5000,
  onConnect: () => {
    stomp.subscribe(`/topic/support-tickets/${ticketId}/messages`, (frame) => {
      const message = JSON.parse(frame.body);
      console.log("New message:", message);
    });
  }
});

stomp.activate();

function sendMessage(ticketId, text, attachmentIds = []) {
  stomp.publish({
    destination: `/app/support-tickets/${ticketId}/messages`,
    body: JSON.stringify({ message: text, attachmentIds })
  });
}
```

**Recommended frontend message send flow:**

1. Validate selected files: max 3 images, JPEG/PNG/WEBP, max 5 MB each
2. Upload files via `POST /support-tickets/{id}/message-attachments`
3. Collect returned attachment `id` values
4. Send the WebSocket message with `message` and `attachmentIds`
5. Render the incoming broadcast as the confirmed message (do not create local fake messages)

> **Note:** Swagger UI can test all REST endpoints including message creation, picture upload, and download. It cannot test the live STOMP subscription. Use the frontend, Postman STOMP tooling, or a dedicated STOMP test client for WebSocket testing.

---

## Workflows

### Payroll Workflow

```
1. Create or update a salary group with a basicSalaryPercentage
2. Add salary components (earnings, deductions, employer contributions) to the group
3. Assign the salary group and annual CTC to each employee
4. Create a payroll run for a specific month and year
5. Process the run → payslips are generated per active employee
6. Review gross salary, deductions, net salary, employer contributions, and CTC
7. Approve the payroll run
8. Employees view and download payslips via /my-profile/payslips
```

---

### Client Support Workflow

```
1.  Admin creates a client profile with contact email and password
2.  Client logs in via POST /auth/login using their contact email
3.  Client views their profile via GET /client-profile
4.  Client creates a ticket via POST /support-tickets
5.  Admin/manager/support-staff views all tickets via GET /support-tickets
6.  Staff assigns the ticket and sets priority via PATCH /support-tickets/{id}/assign
7.  Frontend loads conversation history via GET /support-tickets/{id}/messages
8.  Frontend connects to WebSocket: ws://.../ws?token=<TOKEN>
9.  Frontend subscribes to /topic/support-tickets/{id}/messages
10. If sending pictures, frontend uploads them first via POST /support-tickets/{id}/message-attachments
11. Frontend sends the message via /app/support-tickets/{id}/messages with optional attachmentIds
12. Backend saves the message, links pictures, updates ticket status, and broadcasts to all subscribers
13. Staff resolves the ticket with a resolution note via PATCH /support-tickets/{id}/resolve
14. Client closes the ticket via PATCH /support-tickets/{id}/close, or reopens it if the issue persists
```

**Status transition reference:**

```
OPEN → IN_PROGRESS → WAITING_FOR_CLIENT → RESOLVED → CLOSED
                              ↑                           |
                              └────────── REOPENED ───────┘
```

Client replies automatically move a `WAITING_FOR_CLIENT` ticket back to `IN_PROGRESS`.

---

## Architecture Notes

### Role Schema Compatibility

`ROLE_CLIENT` and `ROLE_SUPPORT_STAFF` were added after initial deployment. On startup, the application runs a compatibility check that updates the PostgreSQL check constraints on `app_users.role` and `ticket_messages.sender_role` so older databases created before these roles can accept the new values without a manual migration.

### Lazy Loading Strategy

Entity relationships use lazy loading where possible. Service methods that require related data use explicit JPA entity graphs on `SupportTicket` reads (e.g., `client`, `assignedTo`, and ticket message `sender`) to avoid `LazyInitializationException` issues with `open-in-view: false`.

### File Upload Limits

| Limit | Value |
|---|---|
| Maximum file size | 10 MB |
| Maximum request size | 10 MB |
| Maximum pictures per ticket message | 3 |
| Maximum picture file size | 5 MB |

### Running Tests

The default `contextLoads` test requires the datasource environment variables to be present. If tests fail with:

```
Cannot load driver class: ${DATASOURCE_DRIVER}
```

Ensure the test runtime receives the same datasource variables used by `bootRun`, or configure an in-memory H2 datasource in `src/test/resources/application-test.yml`.

---

<div align="center">

Developed and maintained for the **SoftwareGaze** ecosystem.

</div>
