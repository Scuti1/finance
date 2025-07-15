
FROM eclipse-temurin:17-jdk-alpine as builder

WORKDIR /app
COPY . .

RUN ./gradlew build -x test --no-daemon

FROM eclipse-temurin:17-jdk-alpine

COPY --from=builder /app/build/libs/*.jar app.jar

ENTRYPOINT ["java", "-jar", "/app.jar"]
