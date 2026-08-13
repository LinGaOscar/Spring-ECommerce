# Spring-ECommerce

A practice e-commerce system built with Spring Boot, split into three independent applications: a REST API/data layer, an admin back-office, and a customer-facing storefront.

## Tech stack

- Java 11, Spring Boot 2.7 (Spring MVC, Spring Data JPA, Spring Data Redis)
- MariaDB (relational storage), Redis (caching, `database` module only)
- Thymeleaf + Bootstrap + jQuery/Vue 2 (server-rendered UI for `manage` and `market`)
- Lombok, springdoc-openapi (Swagger UI)
- Maven (each module builds independently via its own `mvnw`)
- JUnit 5 + Mockito for tests (currently only in the `database` module)

## Modules

| Module | Port | Role |
|---|---|---|
| `database` | 8082 (context path `/restfulapi`) | REST API + JPA/MariaDB + Redis cache for products, product categories, nav bar, and web page content |
| `manage` | 8081 | Admin/back-office UI (Thymeleaf) with its own MariaDB schema for nav bar data; exposes `/restfulApi/mainPage` and `/rest/navbar` |
| `market` | 8080 | Customer-facing storefront (Thymeleaf); calls `manage`'s `/restfulApi/mainPage` for header/nav data; product list and shopping cart endpoints are still stubbed |

## How to run

Prerequisites: JDK 11, MariaDB running locally, Redis running locally (for `database`). See `dev.md` for full setup steps, including database creation and known local defaults.

```bash
# each module is a separate app, run in its own terminal
cd database && ./mvnw spring-boot:run   # http://localhost:8082/restfulapi
cd manage   && ./mvnw spring-boot:run   # http://localhost:8081
cd market   && ./mvnw spring-boot:run   # http://localhost:8080
```

Open `http://localhost:8080` for the storefront and `http://localhost:8081` for the admin app. `database`'s Swagger UI is at `http://localhost:8082/restfulapi/swagger-ui.html`.

## Status

This is a work-in-progress learning project. `market`'s product list and shopping cart REST endpoints currently return empty/mock data, and `database` is not yet wired up as the backend for `manage`/`market` (they use their own separate MariaDB schemas).
