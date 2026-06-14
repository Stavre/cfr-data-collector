FROM amazoncorretto:25-alpine AS builder

WORKDIR /app

COPY gradlew gradlew.bat ./
COPY gradle/ gradle/
COPY settings.gradle.kts build.gradle.kts ./
COPY build-logic/ build-logic/

COPY cfr-api-adapter/build.gradle.kts cfr-api-adapter/
COPY cfr-api-adapter/src/ cfr-api-adapter/src/
COPY cfr-scheduler/build.gradle.kts cfr-scheduler/

RUN chmod +x gradlew && ./gradlew :cfr-api-adapter:bootJar -x test -x checkstyleMain -x checkstyleTest -x pmdMain -x pmdTest --no-daemon

FROM amazoncorretto:25-alpine

WORKDIR /app

COPY --from=builder /app/cfr-api-adapter/build/libs/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
