# Technologies

## Language and Runtime

- **Java 25** — used by all modules. Toolchain declared via `java { toolchain { languageVersion = JavaLanguageVersion.of(25) } }` in the `cfr.java-conventions` convention plugin.

## Build System

- **Gradle** (multi-module) with a `build-logic` included build that hosts convention plugins.
  Kotlin DSL is used for all build scripts (`.gradle.kts`).
- **Version catalog** at `gradle/libs.versions.toml` — all dependency versions and library
  aliases are declared here. Convention plugins reference the catalog via the `libs` accessor.

## Spring Ecosystem

| Dependency | Version | Role |
|---|---|---|
| Spring Boot | 4.0.6 | Application framework for both modules |
| Spring Cloud | 2025.1.1 | BOM that governs OpenFeign version |
| Spring Cloud OpenFeign | (via BOM) | HTTP client in both `cfr-scheduler` (calls adapter) and `cfr-api-adapter` (calls CFR site) |
| Spring Data JPA | (via Boot BOM) | ORM layer in `cfr-scheduler` |
| Spring Boot Web MVC | (via Boot BOM) | REST server in `cfr-api-adapter` |
| Spring Boot Actuator | (via Boot BOM) | Health endpoint (`/actuator/health`) in `cfr-api-adapter` |

`cfr-scheduler` sets `web-application-type: none` — it runs as a headless process with `keep-alive: true` to prevent the JVM from exiting after startup.

## Web Scraping

- **Jsoup 1.22.1** — used only in `cfr-api-adapter` to parse HTML responses from the CFR site.

## Database

- **PostgreSQL** — production database for `cfr-scheduler`. Driver version managed by the Spring Boot BOM.
- **H2** — in-memory database used only in `cfr-scheduler` tests (`MODE=PostgreSQL`).
- **schema.sql** — plain SQL DDL at `cfr-scheduler/src/main/resources/schema.sql`. Hibernate is set to `ddl-auto: validate`, so the schema must be applied manually before first run.

## API Documentation

- **Springdoc OpenAPI 2.8.9** — generates Swagger UI for `cfr-api-adapter`. The root path `/` redirects to `/swagger-ui.html`.

## Developer Utilities

- **ProgressBar 0.10.1** — renders terminal progress during long-running sync loops in `cfr-scheduler`.
- **Lombok** — reduces boilerplate (`@Builder`, `@Getter`, `@RequiredArgsConstructor`, `@Data`, `@Slf4j`). Declared as `compileOnly` + `annotationProcessor` in both modules.
- **Spring Boot DevTools** — hot reload for `cfr-scheduler` development builds only (`developmentOnly`).

## Code Quality

All modules inherit these quality settings from `cfr.java-conventions`:

| Tool | Version | Config |
|---|---|---|
| Checkstyle | 13.2.0 | `config/checkstyle/checkstyle.xml` per module (Google Java Style base; `cfr-api-adapter` allows 120-char lines, `cfr-scheduler` enforces 100) |
| PMD | 7.16.0 | `config/pmd/ruleset.xml` per module (quickstart ruleset: Best Practices, Code Style, Design, Error Prone, Multithreading, Performance) |
| JaCoCo | 0.8.14 | Minimum 70% instruction coverage enforced by `jacocoTestCoverageVerification` which runs as part of `check` |

`isIgnoreFailures = false` on both Checkstyle and PMD — violations block the build.

## Testing

- **JUnit 5** (via `spring-boot-starter-test`)
- **AssertJ 4.0.0-M1** — fluent assertions in `cfr-api-adapter` tests
- **commons-io 2.21.0** — file/stream helpers in `cfr-api-adapter` tests (loading HTML fixtures)
- Tests automatically trigger `jacocoTestReport` via `finalizedBy`
