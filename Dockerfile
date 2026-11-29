# Etapa 1: compilar el jar con Maven
FROM maven:3.9-eclipse-temurin-17 AS compilacion
WORKDIR /app
COPY pom.xml .
COPY src ./src
# Las pruebas ya corren en GitHub Actions; aquí solo se empaqueta.
RUN mvn -B -q clean package -DskipTests

# Etapa 2: imagen ligera solo con el JRE
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd --system --no-create-home jaguar
COPY --from=compilacion /app/target/jaguar-retail-system.jar app.jar
USER jaguar
# Render y Railway inyectan PORT; la aplicación lo lee (8080 por defecto).
EXPOSE 8080
# 512 MB de RAM en capa gratuita: limitar el heap a una parte de la memoria del contenedor.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-jar", "app.jar"]