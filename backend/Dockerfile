FROM maven:3.9.16-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src src
RUN mvn -q -B package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system app && mkdir -p /data/media && chown app /data/media
ENV MEDIA_DIR=/data/media
USER app
COPY --from=build /app/target/backend-*.jar app.jar
EXPOSE 8080
# The default is a quarter of the memory, too little for decoding a large photo.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=50", "-jar", "app.jar"]
