# Dev Notes

## Prerequisites

- JDK 11
- MariaDB running locally on `localhost:3306`
- Redis running locally on `localhost:6379` (only needed for `database`)

Each module ships its own Maven wrapper (`./mvnw`), so a separate Maven install is not required.

## Local database setup

There is no SQL init script in the repo; schemas are created automatically by Hibernate (`ddl-auto: update`) on first run. You just need the empty databases to exist:

```sql
CREATE DATABASE springec_database;  -- used by the `database` module
CREATE DATABASE springec_manage;    -- used by the `manage` module
```

`market` has no database of its own — it calls `manage` over HTTP instead.

Default local credentials read from each module's `application.yml` are MariaDB user `root` with a hardcoded local password. **Note:** this default password is currently committed in `database/src/main/resources/config/application.yml` and `manage/src/main/resources/config/application.yml` — see the security note in the top-level summary; treat it as a placeholder to override locally (e.g. via a MariaDB user with the same password, or by editing your local checkout), not as a production credential.

## Running locally

Each module is a standalone app — start whichever ones you need in separate terminals:

```bash
cd database && ./mvnw spring-boot:run   # REST API, http://localhost:8082/restfulapi (needs MariaDB + Redis)
cd manage   && ./mvnw spring-boot:run   # admin UI, http://localhost:8081 (needs MariaDB)
cd market   && ./mvnw spring-boot:run   # storefront, http://localhost:8080 (needs `manage` running for nav data)
```

`market`'s `application.yml` points at `manage.server: http://localhost:8081/restfulApi/` — if you change `manage`'s port, update this too.

## Running tests

```bash
cd database && ./mvnw test   # has real controller/service/repository tests
cd manage   && ./mvnw test   # only the default context-load smoke test
cd market   && ./mvnw test   # only the default context-load smoke test
```

## Structure notes

- No root/parent `pom.xml` — the three modules are independent Maven projects, not a Maven multi-module reactor. Build/run/test commands must be run from inside each module directory.
- `database` is the most complete module: layered `controller` → `server` (service) → `domain` (JPA entity + repository) packages, DTOs with a manual `Convert` mapper, a global `ControllerExceptionHandler`, an AOP `LogAspect` for request logging, and Swagger UI (`/swagger-ui.html`).
- `manage` and `market` both use Thymeleaf with a shared-looking layout convention (`templates/main.html` + `headers/`, `footers/`, `contents/` fragments) and duplicate static assets (Bootstrap, jQuery, Vue 2, product-category images) — the two are not sharing a common front-end module.
- `market`'s `productList` and `shoppingCart` REST controllers are stubs that return empty maps; `productCategory` returns hardcoded sample data — these are not yet backed by real persistence.
- `database`'s log output goes to `devlog/database.log`, which is currently committed to the repo (including a rotated `.gz` file).
- No CI config, Dockerfile, or docker-compose found — all three services run directly via the Maven wrapper.
