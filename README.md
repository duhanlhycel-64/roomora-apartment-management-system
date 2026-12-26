# Roomora — Apartment & Rent Management System

A full-stack web application built with **Java Spring Boot** and a responsive **HTML/CSS/JavaScript** SPA frontend for managing multi-floor apartment units, tenant onboarding, monthly rent billing, announcements, complaints, and move-out requests.

## Core Features
- **Role-Based Access (`ROLE_ADMIN` & `ROLE_TENANT`):** Spring Security HTTP Basic authentication with tenant registration approval workflow.
- **Interactive 4-Floor Unit Map:** Real-time slot availability across 1st–4th floors with automatic Roomora email generation (`f<floor>-u<unit>.<surname>@roomora.ph`).
- **Monthly Rent & Payment Verification:** Automated/manual billing cycles, payment method submission (Cash, GCash, Maya), and admin confirmation queue.
- **Tenant Engagement:** General and unit-specific announcements, maintenance complaint tracking, and move-out/leave request management.

## Tech Stack
- **Backend:** Java, Spring Boot, Spring Security, Spring Data JPA
- **Database:** MySQL
- **Frontend:** HTML5, CSS3, Vanilla JavaScript (SPA)

## Running Locally
1. Configure your database credentials in `src/main/resources/application.properties`.
2. Run the application:
   ```bash
   ./mvnw spring-boot:run
