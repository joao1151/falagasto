FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -ntp dependency:resolve dependency:resolve-plugins
COPY src src
RUN mvn -B -ntp -DskipTests package \
    && java -Djarmode=tools -jar target/falagasto-api-*.jar extract --destination out \
    && mv out/falagasto-api-*.jar out/app.jar

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system app
COPY --from=build /app/out .
# Start once while building and keep the loaded classes: free servers have little CPU and sleep often.
RUN java -XX:ArchiveClassesAtExit=app.jsa -XX:+UseSerialGC -Dspring.context.exit=onRefresh -jar app.jar
USER app
EXPOSE 8080
# Sized for a 512 MB instance.
ENTRYPOINT ["java", "-XX:SharedArchiveFile=app.jsa", "-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1", "-XX:MaxRAMPercentage=50", "-jar", "app.jar"]
