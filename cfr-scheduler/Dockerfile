FROM amazoncorretto:25-alpine AS build

WORKDIR /app

COPY gradlew gradlew.bat ./
COPY gradle/ gradle/
COPY settings.gradle.kts build.gradle.kts ./
COPY build-logic/ build-logic/

COPY cfr-scheduler/build.gradle.kts cfr-scheduler/
COPY cfr-scheduler/src/ cfr-scheduler/src/
COPY cfr-api-adapter/build.gradle.kts cfr-api-adapter/

RUN chmod +x gradlew && ./gradlew :cfr-scheduler:bootJar -x test -x checkstyleMain -x checkstyleTest -x pmdMain -x pmdTest --no-daemon

FROM amazoncorretto:25-alpine

WORKDIR /app

COPY --from=build /app/cfr-scheduler/build/libs/*.jar app.jar

ENTRYPOINT ["java", "-jar", "app.jar"]
