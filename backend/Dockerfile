# ---------- Etapa 1: compilación (JDK + Maven Wrapper) ----------
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# Primero solo el wrapper y el pom: la capa de dependencias se reutiliza
# mientras el pom.xml no cambie (builds mucho más rápidos).
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -ntp dependency:go-offline

# Luego el código fuente; las pruebas ya corren en el pipeline de CI
COPY src/ src/
RUN ./mvnw -B -ntp -DskipTests package && cp target/*.jar app.jar

# ---------- Etapa 2: ejecución (solo JRE, sin Maven ni código fuente) ----------
FROM eclipse-temurin:21-jre
WORKDIR /app

# Usuario sin privilegios
RUN groupadd --system bibliotech && useradd --system --gid bibliotech bibliotech
COPY --from=build /app/app.jar app.jar
USER bibliotech

ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
