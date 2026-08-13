# CLAUDE.md

Spring-ECommerce is a learning project made of three independent Spring Boot 2.7 apps (`database`, `manage`, `market`) that together prototype a simple e-commerce site with an admin backend and a storefront.

## Commands

Each module is a standalone Maven project (no root aggregator `pom.xml`) — run commands inside the module directory.

```bash
# build / test a module
cd database && ./mvnw clean install
cd manage   && ./mvnw clean install
cd market   && ./mvnw clean install

# run a module
cd database && ./mvnw spring-boot:run   # http://localhost:8082/restfulapi
cd manage   && ./mvnw spring-boot:run   # http://localhost:8081
cd market   && ./mvnw spring-boot:run   # http://localhost:8080

# run tests only
./mvnw test
```

There is no shared build script; each module must be built/run separately, and `database` + `manage` require a running MariaDB instance (see `dev.md`) before they start successfully.

## Architecture

Three separate Spring Boot applications, each with its own `pom.xml`, `mvnw`, and `src/main/resources/config/application.yml`:

- **`database/`** (port 8082, context path `/restfulapi`) — the data/REST-API layer. Spring Data JPA + MariaDB (`springec_database` schema) with Spring Data Redis for caching. Exposes REST controllers for `Product`, `ProductCategory`, `WebNavbar`, `WebPage` under `com.oscar.database.controller`, backed by `server` (service) and `domain` (JPA entity + repository) packages. Has a `LogAspect` (AOP) for request logging and a global `ControllerExceptionHandler`. Only module with real automated tests (controller/service/repository tests under `src/test`). Swagger UI is enabled at `/swagger-ui.html`.
- **`manage/`** (port 8081) — admin/back-office app. Thymeleaf server-rendered pages (`templates/`, `static/`) plus its own JPA + MariaDB (`springec_manage` schema) for `Navbar` data (`com.oscar.manage.domain`). Also exposes small REST endpoints: `GET /restfulApi/mainPage` (`outbound/MainPageController`, used by `market`) and `GET /rest/navbar`. Page routing/templating is handled by `dispatch/PageController`.
- **`market/`** (port 8080) — customer-facing storefront. Thymeleaf server-rendered pages, no direct database access. Calls `manage`'s `/restfulApi/mainPage` endpoint via `RestTemplate` (`api/RestServiceUtil`, configured via `manage.server` in `application.yml`) to build nav/header data. REST controllers under `com.oscar.market.controller` (`productList`, `shoppingCart`, `productCategory`) are largely stubs/mock data at this stage — `productList` and `shoppingCart` return empty maps, `productCategory` returns hardcoded sample categories.

Data flow: `market` (storefront UI) → `manage` (`/restfulApi/mainPage`, admin/back-office + nav data) → MariaDB. `database` is a separate, more complete REST API over `Product`/`ProductCategory`/`WebNavbar`/`WebPage` but is not currently wired up as the backend for `market` or `manage` — `market` only talks to `manage`.

No API gateway, message broker, or containerization exists yet; each service is started independently on its fixed port.
