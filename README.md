# 🏥 Healthcare Management System

A web-based Healthcare Management System built using **Java 21 and Spring Boot** to simplify hospital operations and manage patient care through role-based dashboards.

## 📌 Overview

The Healthcare Management System provides a centralized platform for managing doctors, patients, appointments, and medical records. It supports three types of users — Admin, Doctor, and Patient — with role-based access and dedicated dashboards.

The application also includes patient-focused features such as medication reminders, follow-up appointment tracking, and a personal health timeline.

## ✨ Key Features

### 🔐 Authentication & Security
- Secure user authentication.
- Role-based authorization for Admin, Doctor, and Patient.
- Protected endpoints and access control.
- Password encryption.

### 👨‍💼 Admin Dashboard
- Manage doctors and patients.
- Monitor appointments.
- View hospital-related information.
- Access database reports.

### 👨‍⚕️ Doctor Dashboard
- Dedicated doctor portal.
- Access doctor-specific dashboard functionality.
- Manage healthcare-related activities according to assigned permissions.

### 🧑‍⚕️ Patient Dashboard
- View patient-related information.
- Manage medication reminders.
- Track upcoming follow-up appointments.
- View a consolidated personal health timeline.

### 💊 Medication Reminders
- Add and manage medication reminders.
- Store dosage, schedule, instructions, and duration.
- Activate or deactivate reminders.

### 📅 Follow-up Appointment Reminders
- Identify upcoming follow-up appointments.
- Track appointment dates and statuses.
- Support explicit follow-up identification.

### 📈 Personal Health Timeline
Combines important patient events into a chronological timeline, including:
- Appointments.
- Medical records.
- Medication start dates.
- Medication end dates.

### 🔌 JDBC & Servlet Integration
- Direct JDBC implementation using `Connection`, `PreparedStatement`, and `ResultSet`.
- Custom Java Servlet for health-check demonstration.

## 🛠️ Technologies Used

| Technology | Purpose |
|---|---|
| Java 21 | Core programming language |
| Spring Boot | Backend framework |
| Spring MVC | Web application architecture |
| Spring Security | Authentication and authorization |
| Spring Data JPA | Database operations |
| Hibernate | ORM |
| MySQL | Relational database |
| JDBC | Direct database connectivity |
| Java Servlets | Custom servlet implementation |
| Thymeleaf | Server-side HTML rendering |
| HTML & CSS | Frontend |
| Maven | Dependency and build management |
| JUnit | Automated testing |

## 🏗️ Project Structure

```text
healthcare-management-system/
│
├── src/
│   ├── main/
│   │   ├── java/com/healthcare/
│   │   │   ├── config/
│   │   │   ├── controller/
│   │   │   ├── dto/
│   │   │   ├── entity/
│   │   │   ├── repository/
│   │   │   ├── security/
│   │   │   ├── service/
│   │   │   └── servlet/
│   │   │
│   │   └── resources/
│   │       ├── static/
│   │       ├── templates/
│   │       └── application.properties
│   │
│   └── test/
│       └── java/
│
├── pom.xml
└── README.md
```

## ⚙️ Prerequisites

Make sure the following are installed:

- Java JDK 21
- MySQL Server
- Git (optional, for cloning)

## 🚀 Setup and Installation

### 1. Clone the Repository

```bash
git clone https://github.com/namrata098-cc/healthcare-management-system.git
```

### 2. Open the Project

```bash
cd healthcare-management-system
```

### 3. Create the MySQL Database

Open MySQL Workbench and execute:

```sql
CREATE DATABASE healthcare_db;
```

### 4. Configure Database Credentials

Configure your local database connection in `src/main/resources/application.properties`.

The database password is supplied through the `DB_PASSWORD` environment variable. Do not commit database credentials to GitHub.

For PowerShell:

```powershell
$env:DB_PASSWORD = "your_mysql_password"
```

### 5. Run the Application

On Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

Or, if Maven is installed:

```bash
mvn spring-boot:run
```

### 6. Open the Application

Visit:

```text
http://localhost:8080
```

## 🔗 Demonstration Endpoints

| Endpoint | Description |
|---|---|
| `/` | Application homepage |
| `/login` | User authentication |
| `/admin/dashboard` | Admin dashboard |
| `/doctor/dashboard` | Doctor dashboard |
| `/patient/dashboard` | Patient dashboard |
| `/jdbc-report` | Direct JDBC report (Admin access) |
| `/servlet-demo` | Custom Servlet demonstration |

## 🧪 Running Tests

Run the automated test suite using:

```powershell
.\mvnw.cmd test
```

Or:

```bash
mvn test
```

## 🧩 Architecture

The application follows a layered architecture:

- **Presentation Layer:** Thymeleaf, HTML and CSS.
- **Controller Layer:** Handles HTTP requests and responses.
- **Service Layer:** Implements business logic.
- **Repository Layer:** Handles database operations through Spring Data JPA.
- **Database Layer:** MySQL stores application data.

Spring Security protects application resources through authentication and role-based authorization.

## 👩‍💻 Author

Developed as a college project using Java, Spring Boot, MySQL, JDBC, and Java Servlets.

---

**Healthcare Management System — Bringing hospital management and patient care together.**