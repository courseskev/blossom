# ---------- Compilacion ----------
# Las dependencias se resuelven en una capa propia: mientras el pom no cambie,
# Docker la reutiliza y una recompilacion solo vuelve a procesar el codigo.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build

COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
# Los tests se omiten aqui a proposito: necesitan Docker para Testcontainers y no
# puede haber un demonio dentro de la imagen. Se ejecutan con `mvn verify`.
RUN mvn -B clean package -DskipTests

# ---------- Ejecucion ----------
FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app

# Usuario sin privilegios: un proceso comprometido no deberia ser root.
RUN addgroup -S blossom && adduser -S blossom -G blossom

COPY --from=build /build/target/*.jar app.jar
USER blossom

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
