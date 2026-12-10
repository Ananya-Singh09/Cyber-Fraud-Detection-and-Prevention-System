# ---- 1. build the React frontend ----
FROM node:22-alpine AS web
WORKDIR /web
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY frontend/ ./
RUN npm run build

# ---- 2. build the Spring Boot jar with the frontend inside ----
FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -q -B dependency:go-offline
COPY src src
COPY --from=web /web/dist src/main/resources/static
RUN ./mvnw -q -B -DskipTests package

# ---- 3. run ----
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --create-home app
COPY --from=build /src/target/cyber-fraud.jar app.jar
USER app
ENV PORT=10000
EXPOSE 10000
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-XX:+UseSerialGC", "-jar", "/app/app.jar"]
