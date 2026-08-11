# Vehicle Service and Maintenance System

## Overview

The Vehicle Service and Maintenance System is a desktop application developed using Java, JavaFX, and MySQL. The system is designed to help manage vehicle servicing operations efficiently by providing features for customer management, vehicle records, service tracking, invoicing, and user authentication.

The application follows a structured software architecture with clear separation of responsibilities through dedicated packages for the user interface, business models, database access, session management, and utility functions.
This application is mostly used for after sales services by vehicle authorized dealerships. Their is also a mission to add warranty claiming system. 

---

## Technology stack Used

* Java
* JavaFX
* MySQL Database
* JDBC (Java Database Connectivity)
* IntelliJ IDEA / Eclipse (Development Environment)
* Git & GitHub

---

## Project Structure

### UI Package

Contains all JavaFX user interface components, screens, controllers, and user interaction logic.

### Model Package

Contains the data models and entity classes representing system objects such as users, vehicles, services, invoices, and customers.

### DAO Package

Contains Data Access Objects responsible for database operations including Create, Read, Update, and Delete (CRUD) functionality.

### Session Package

Manages user sessions, authentication status, and logged-in user information throughout the application.

### Util Package

Contains utility classes and helper functions used across the application, including validation, formatting, and common operations.

---

## Database Files

The project includes the following SQL files:

### create_tables.sql

Creates all required database tables and relationships for the system.

### login_setup.sql

Creates and configures user login credentials and authentication-related data.

### file2.sql

Contains the SQL scripts for initializing the Triggers, Alerts, and Procedures required for the project.

---

## Features

* User Authentication and Login System
* Customer Management
* Vehicle Registration and Management
* Service Record Management
* Maintenance Tracking
* Invoice Generation and Management
* Database Integration with MySQL
* JavaFX Graphical User Interface
* Structured Layered Architecture
* Session Management

---

## Installation and Setup

### Prerequisites

* Java JDK 17 or later
* JavaFX SDK
* MySQL Server
* IntelliJ IDEA or Eclipse IDE

### Database Setup

1. Create a new MySQL database.
2. Execute the `create_tables.sql` script.
3. Execute the `login_setup.sql` script.
4. Execute `file2.sql` if required.
5. Verify that all tables are created successfully.

### Application Setup

1. Clone the repository:

```bash
git clone <repository-url>
```

2. Open the project in IntelliJ IDEA or Eclipse.
3. Configure JavaFX libraries.
4. Configure database connection settings.
5. Build and run the application.

---

## System Architecture

The project follows a layered architecture to ensure maintainability and scalability.

```text
User Interface (UI)
        |
        v
     Models
        |
        v
       DAO
        |
        v
     MySQL Database
```

Supporting layers:

* Session Management
* Utility Classes


**This project was developed for academic and educational purposes.**
