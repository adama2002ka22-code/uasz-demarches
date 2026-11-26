# ============================================================
# Dockerfile tout-en-un : Angular 21 + Spring Boot 3 + Modèle IA
# Compatible Render.com, Railway, Fly.io ou Docker local
# ============================================================

# 1. Build du Frontend Angular
FROM node:22-alpine AS frontend-build
WORKDIR /app/frontend
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

# 2. Build du Backend Spring Boot avec le Frontend embarqué dans static/
FROM maven:3.9-eclipse-temurin-17 AS backend-build
WORKDIR /app/demarches
COPY demarches/pom.xml ./
RUN mvn -B dependency:go-offline
COPY demarches/src ./src
COPY --from=frontend-build /app/frontend/dist/frontend/browser ./src/main/resources/static
RUN mvn -B -DskipTests package

# 3. Image d'exécution légère (JRE 17)
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=backend-build /app/demarches/target/*.jar app.jar
RUN mkdir -p /app/uploads
EXPOSE 8081
ENV PORT=8081
ENTRYPOINT ["java", "-Xmx384m", "-jar", "/app/app.jar"]
