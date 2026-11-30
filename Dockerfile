# Etapa de compilación
FROM eclipse-temurin:21-jdk-jammy AS build
WORKDIR /app

# Copiamos los archivos de gradle
COPY gradle/ gradle/
COPY gradlew .
COPY build.gradle .
COPY settings.gradle .

# Hacemos gradlew ejecutable para evitar problemas de permisos
RUN chmod +x ./gradlew

# Descargamos las dependencias de gradle
RUN ./gradlew dependencies --no-daemon

# Copiamos el código fuente y compilamos
COPY src/ src/
RUN ./gradlew clean bootJar -x test --no-daemon

# Etapa de ejecución
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app

# Copiamos el JAR generado desde la etapa de compilación
COPY --from=build /app/build/libs/*.jar app.jar

# Exponemos el puerto (por defecto Spring Boot usa el 8080)
EXPOSE 8080

# Comando para ejecutar la aplicación (limita heap al 75% de RAM del contenedor en Render)
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
