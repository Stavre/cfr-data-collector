# Build Logic

## Overview

`build-logic/` is a Gradle included build that provides two convention plugins applied by both
application modules. It uses the Kotlin DSL and declares the Spring Boot and Spring Dependency
Management Gradle plugins as its own dependencies.

## Convention Plugins

### `cfr.java-conventions`

Applied to all Java subprojects. Sets:

| Setting | Value |
|---|---|
| Java toolchain | Java 25 |
| Group | `com.stavre` |
| Version | `0.0.1-SNAPSHOT` |
| JaCoCo version | 0.8.14 |
| Checkstyle version | 13.2.0 |
| PMD version | 7.16.0 |
| Checkstyle config | `config/checkstyle/checkstyle.xml` (resolved relative to the subproject) |
| PMD ruleset | `config/pmd/ruleset.xml` (resolved relative to the subproject) |
| Checkstyle `isIgnoreFailures` | `false` — violations block the build |
| Checkstyle `maxWarnings` | 0 |
| PMD `isIgnoreFailures` | `false` |
| PMD `isConsoleOutput` | `true` |

Test tasks use JUnit Platform and are finalized by `jacocoTestReport`.

`jacocoTestCoverageVerification` requires minimum **70% instruction coverage** across all classes.
It is wired into the `check` lifecycle along with `pmdTest`.

### `cfr.spring-conventions`

Extends `cfr.java-conventions` and additionally applies:
- `org.springframework.boot` — enables Spring Boot packaging and BOM imports
- `io.spring.dependency-management` — enables `dependencyManagement { imports { mavenBom(...) } }`

Also disables the plain `jar` task (`enabled = false`) so only the fat/boot jar is produced.

## Version Catalog

`gradle/libs.versions.toml` is the single source of truth for all dependency versions. Both
application modules and `build-logic` reference it. `build-logic/settings.gradle.kts` re-creates
the catalog from `../gradle/libs.versions.toml` so convention plugins can use `libs.*` accessors.

## Per-Module Quality Config

Each application module has its own `config/` directory:

```
cfr-api-adapter/config/
    checkstyle/checkstyle.xml    ← max line length 120
    pmd/ruleset.xml

cfr-scheduler/config/
    checkstyle/checkstyle.xml    ← max line length 100; stricter Javadoc rules
    pmd/ruleset.xml
```

Both checkstyle configs are based on Google Java Style. Both PMD rulesets include the same
quickstart categories: Best Practices, Code Style, Design, Error Prone, Multithreading,
Performance.

## Running Quality Checks

```bash
# Full build with all checks
./gradlew build

# Quality checks only (Checkstyle + PMD + JaCoCo coverage enforcement)
./gradlew check

# Individual tools
./gradlew checkstyleMain checkstyleTest
./gradlew pmdMain pmdTest
./gradlew jacocoTestReport
./gradlew jacocoTestCoverageVerification
```

## Notes for Agent

- The Gradle 9.x version catalog in `build-logic` does not auto-resolve version catalogs from the
  root project — the explicit `versionCatalogs { create("libs") { from(files("../gradle/libs.versions.toml")) } }`
  in `build-logic/settings.gradle.kts` is required and must not be removed.
- Do not add `version.ref` to library aliases that come from a Spring Boot BOM (e.g.
  `spring-boot-test`, `postgresql`) — their versions are managed by the BOM and adding an
  explicit version will cause dependency management conflicts.
