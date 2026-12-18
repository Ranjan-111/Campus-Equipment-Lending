FROM eclipse-temurin:21-jre
WORKDIR /app
COPY target/campus-equipment-lending-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8080
VOLUME /app/data
ENTRYPOINT ["java", "-jar", "app.jar"]
