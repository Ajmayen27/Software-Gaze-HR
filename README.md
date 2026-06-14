# SoftwareGaze HR - Backend System

Welcome to the backend repository of the **SoftwareGaze HR Management Portal**. This project is an Employee and HR administration API built with **Spring Boot**, **Java 17**, **Gradle**, and **PostgreSQL**.

## About The Project

SoftwareGaze HR is designed to be the central system of record for a company's workforce. It helps replace scattered spreadsheets and disconnected databases with a secure backend for onboarding, employee directory management, salary frameworks, payroll processing, payslips, client support tickets, and document storage.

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
* **RBAC Controls:** API access is guarded by `ADMIN`, `MANAGER`, `SUPPORT_STAFF`, `EMPLOYEE`, and `CLIENT` roles.

### 5. Client Support Ticket System

The support module lets external clients log in, create support tickets, exchange real-time messages with admins, managers, and support staff, upload issue screenshots, and track ticket status through a controlled workflow.

Main support entities:

* **Client:** External client profile linked to a `ROLE_CLIENT` user account.
* **SupportTicket:** Main issue record with title, description, category, support-side priority, status, assignee, resolution note, and tags.
* **TicketMessage:** Conversation messages between client and admin/manager.
* **TicketMessageAttachment:** Image attachments linked to support messages.

Support system capabilities:

* **Client Portal Access:** Clients can log in using their contact email and password.
* **Support Staff Access:** Support staff users can manage clients and handle support tickets without employee, payroll, or lookup administration access.
* **Ticket Creation:** Clients can create tickets with title, description, and category. Clients do not choose priority.
* **Scoped Ticket Visibility:** Clients see only their own tickets. Admins, managers, and support staff see all tickets.
* **Ticket Assignment:** Admins, managers, and support staff can assign tickets to support users and set priority.
* **Real-Time Messaging:** Clients and support team members can exchange messages over STOMP WebSocket.
* **REST Messaging Fallback:** The existing REST message API still works and broadcasts new messages live.
* **Picture Attachments:** Each message can include up to 3 uploaded pictures.
* **Secure Attachment Download:** Ticket pictures can only be accessed by authorized users.
* **Resolution Workflow:** Admins, managers, and support staff resolve tickets with resolution notes and tags.
* **Client Closure/Reopen:** Clients close resolved tickets or reopen resolved/closed issues.
* **Email Notifications:** Ticket creation, resolution, and admin replies can trigger email notifications.

Ticket statuses:

* `OPEN`
* `IN_PROGRESS`
* `WAITING_FOR_CLIENT`
* `RESOLVED`
* `CLOSED`
* `REOPENED`

Ticket categories:

* `GENERAL`
* `BILLING`
* `TECHNICAL`
* `BUG`
* `FEATURE_REQUEST`
* `OTHER`

### 6. Bulk Operations and Document Safety

* **CSV Import:** Admins can import employees through `/employees/import`.
* **Document Uploads:** Employee documents can be uploaded, listed, downloaded, and deleted based on role permissions.
* **Support Notifications:** Ticket-created, ticket-resolved, and admin-reply events can send email notifications through the configured mail service.
* **Support Attachments:** Support-ticket message pictures are validated and stored securely in PostgreSQL binary columns.

---

## Tech Stack and Requirements

* **Language:** Java 17+
* **Framework:** Spring Boot
* **Build Tool:** Gradle
* **Database:** PostgreSQL
* **ORM:** Hibernate / Spring Data JPA
* **Security:** Spring Security with JWT
* **Realtime Messaging:** Spring WebSocket with STOMP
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
MAIL_HOST=smtp.gmail.com
MAIL_PORT=587
MAIL_USERNAME=<YOUR_MAIL_USERNAME>
MAIL_PASSWORD=<YOUR_MAIL_APP_PASSWORD>
SUPPORT_EMAIL=<ADMIN_SUPPORT_INBOX>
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
* `POST /auth/support-staff/register`
* `GET /auth/support-staff`

Clients log in through the same endpoint with their `contactEmail` and password. The login response includes client identity fields when the user role is `ROLE_CLIENT`.

Support staff users are created by admins only:

```http
POST /auth/support-staff/register
Authorization: Bearer <ADMIN_ACCESS_TOKEN>
```

```json
{
  "name": "Support Agent",
  "email": "support-agent@example.com",
  "password": "support123"
}
```

Successful response returns a user profile with:

```json
{
  "id": 10,
  "email": "support-agent@example.com",
  "role": "ROLE_SUPPORT_STAFF"
}
```

Admins can list all support staff users:

```http
GET /auth/support-staff
Authorization: Bearer <ADMIN_ACCESS_TOKEN>
```

Response:

```json
{
  "success": true,
  "data": [
    {
      "id": 10,
      "email": "support-agent@example.com",
      "role": "ROLE_SUPPORT_STAFF"
    }
  ]
}
```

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

### Clients

Admin and support-staff client profile management:

* `POST /clients`
* `GET /clients`
* `GET /clients/{id}`
* `PUT /clients/{id}`
* `PATCH /clients/{id}/status`
* `DELETE /clients/{id}`
* `GET /clients/next-client-id`

Logged-in client self-service:

* `GET /client-profile`
* `PUT /client-profile`

Create client payload:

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

Client login payload:

```json
{
  "email": "client@example.com",
  "password": "client123"
}
```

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

### Support Tickets

Client, admin, manager, and support-staff support workflow:

* `POST /support-tickets`
* `GET /support-tickets`
* `GET /support-tickets/{id}`
* `PATCH /support-tickets/{id}/assign`
* `PATCH /support-tickets/{id}/resolve`
* `PATCH /support-tickets/{id}/close`
* `PATCH /support-tickets/{id}/reopen`
* `POST /support-tickets/{id}/message-attachments`
* `GET /support-tickets/{id}/attachments/{attachmentId}/download`
* `POST /support-tickets/{id}/messages`
* `GET /support-tickets/{id}/messages`

Realtime support chat:

* WebSocket endpoint: `ws://localhost:8081/api/v1/ws?token=<JWT_ACCESS_TOKEN>`
* Subscribe destination: `/topic/support-tickets/{ticketId}/messages`
* Send destination: `/app/support-tickets/{ticketId}/messages`
* Support staff uses the same REST message API and WebSocket destinations as admin/manager.

Client permissions:

* Create tickets.
* View only their own tickets.
* Upload pictures for their own ticket messages.
* Send and read messages on their own tickets through REST or WebSocket.
* Download pictures attached to their own ticket messages.
* Close resolved tickets.
* Reopen resolved or closed tickets.

Admin/manager permissions:

* View all tickets.
* Assign tickets.
* Set ticket priority.
* Upload pictures for ticket messages.
* Reply to tickets through REST or WebSocket.
* Download support message pictures.
* Resolve tickets with resolution notes and tags.

Support staff permissions:

* Manage client profiles through `/clients`.
* View all support tickets.
* Assign tickets to support users and set ticket priority.
* Upload and download support message pictures.
* Reply to tickets through REST or WebSocket.
* Resolve tickets with resolution notes and tags.
* Cannot access employee management, payroll, salary setup, or lookup administration APIs unless another role is granted separately.

Support staff frontend routing:

```js
const canHandleSupport = [
  "ROLE_ADMIN",
  "ROLE_MANAGER",
  "ROLE_SUPPORT_STAFF"
].includes(user.role);

const canManageClients = [
  "ROLE_ADMIN",
  "ROLE_SUPPORT_STAFF"
].includes(user.role);
```

No separate support-staff chat API is required. For chat, use:

```text
POST /support-tickets/{id}/messages
GET /support-tickets/{id}/messages
POST /support-tickets/{id}/message-attachments
GET /support-tickets/{id}/attachments/{attachmentId}/download
/app/support-tickets/{ticketId}/messages
/topic/support-tickets/{ticketId}/messages
```

Create ticket payload:

```json
{
  "title": "Cannot access payslip",
  "description": "The download button is not working for my April payslip.",
  "category": "TECHNICAL"
}
```

Clients do not send priority during ticket creation. Admins, managers, and support staff set priority from the assignment/support handling UI:

```json
{
  "assignedToId": 10,
  "priority": "HIGH"
}
```

Allowed priority values:

```text
LOW, MEDIUM, HIGH, CRITICAL
```

Older databases may still have `support_tickets.priority` as `NOT NULL`. On startup, the backend runs a compatibility check that makes this column nullable so clients can create tickets without priority and support-side users can set it later.

Send ticket message payload:

```json
{
  "message": "The issue happens after I click the download button."
}
```

Send ticket message with uploaded pictures:

```json
{
  "message": "Please check these screenshots.",
  "attachmentIds": [1, 2, 3]
}
```

Picture-only message payload:

```json
{
  "attachmentIds": [1]
}
```

Support picture upload rules:

* Upload pictures before sending the message.
* Use multipart form-data key `files`.
* Maximum `3` pictures per message.
* Allowed MIME types: `image/jpeg`, `image/jpg`, `image/png`, `image/webp`.
* Maximum size: `5MB` per picture.
* Pictures cannot be uploaded to a `CLOSED` ticket.
* Uploaded pictures can only be linked to a message by the same user who uploaded them.

Upload pictures example:

```text
POST /support-tickets/{id}/message-attachments
Content-Type: multipart/form-data

files=<picture-1>
files=<picture-2>
files=<picture-3>
```

Upload pictures response:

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
  ],
  "timestamp": "2026-06-02T14:30:00"
}
```

Ticket message response with attachments:

```json
{
  "id": 10,
  "message": "Please check these screenshots.",
  "senderRole": "ROLE_CLIENT",
  "sender": {
    "id": 3,
    "email": "client@example.com"
  },
  "attachments": [
    {
      "id": 1,
      "fileName": "screenshot.png",
      "contentType": "image/png",
      "fileSize": 123456,
      "downloadUrl": "/api/v1/support-tickets/5/attachments/1/download",
      "createdAt": "2026-06-02T14:30:00"
    }
  ],
  "createdAt": "2026-06-02T14:35:00"
}
```

Resolve ticket payload:

```json
{
  "resolutionNote": "Fixed the payslip download response and verified PDF generation.",
  "tags": "PDF, Payroll, Backend"
}
```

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

## Client Support Workflow

1. Admin creates a client profile with contact email and password.
2. Client logs in with `POST /auth/login` using contact email as `email`.
3. Client opens their profile through `GET /client-profile`.
4. Client creates a support ticket using `POST /support-tickets`.
5. Admin, manager, or support staff sees the ticket in `GET /support-tickets`.
6. Admin, manager, or support staff assigns the ticket.
7. The ticket detail page loads old messages through `GET /support-tickets/{id}/messages`.
8. The frontend connects to the WebSocket endpoint `/ws` with the JWT token.
9. The frontend subscribes to `/topic/support-tickets/{id}/messages`.
10. If the user selects screenshots, the frontend uploads them first through `POST /support-tickets/{id}/message-attachments`.
11. The frontend sends the message through WebSocket destination `/app/support-tickets/{id}/messages` with optional `attachmentIds`.
12. The backend saves the message, links pictures, updates ticket status, and broadcasts the saved message to the subscribed ticket topic.
13. Admin, manager, or support staff resolves the ticket with a resolution note and tags.
14. Client closes the ticket if satisfied, or reopens it if the issue persists.

Status movement:

```text
OPEN -> IN_PROGRESS -> WAITING_FOR_CLIENT -> RESOLVED -> CLOSED
```

Client replies can move a waiting ticket back to `IN_PROGRESS`. Reopened tickets use `REOPENED`.

### Frontend WebSocket Example

Install a STOMP client in the frontend, for example `@stomp/stompjs`.

```js
import { Client } from "@stomp/stompjs";

const stomp = new Client({
  brokerURL: `ws://localhost:8081/api/v1/ws?token=${accessToken}`,
  reconnectDelay: 5000,
  onConnect: () => {
    stomp.subscribe(`/topic/support-tickets/${ticketId}/messages`, (frame) => {
      const message = JSON.parse(frame.body);
      console.log("New support message:", message);
    });
  }
});

stomp.activate();

function sendSupportMessage(ticketId, message, attachmentIds = []) {
  stomp.publish({
    destination: `/app/support-tickets/${ticketId}/messages`,
    body: JSON.stringify({
      message,
      attachmentIds
    })
  });
}
```

Recommended frontend message send flow:

1. Validate selected files: max 3 images, JPEG/PNG/WEBP, max 5MB each.
2. Upload selected files to `POST /support-tickets/{id}/message-attachments`.
3. Collect returned attachment `id` values.
4. Send WebSocket message with `message` and `attachmentIds`.
5. Render the WebSocket broadcast response instead of manually creating a local fake message.

Swagger can test all REST endpoints, including ticket creation, picture upload, message creation, message listing, and picture download. Swagger cannot test the live STOMP WebSocket subscription; use the frontend, Postman WebSocket/STOMP tooling, or a small STOMP test client.

---

## Application Architecture Notes

### Lazy Loading

The backend uses lazy loading for entity relations where possible. DTO conversion paths avoid exposing lazy proxies directly to API consumers.

Support ticket reads use transactional read boundaries and entity graphs for `client`, `assignedTo`, and ticket message `sender` so ticket detail and message APIs work correctly with `open-in-view: false`.

### Role Schema Compatibility

The `ROLE_CLIENT` and `ROLE_SUPPORT_STAFF` values are included in the `Role` enum. A startup compatibility check refreshes PostgreSQL role check constraints for `app_users.role` and `ticket_messages.sender_role` so older databases created before newer roles can accept those users and store support staff ticket messages.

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
