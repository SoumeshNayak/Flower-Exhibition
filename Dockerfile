# ---- Stage 1: build the jar (Maven + Java 17). Tests are skipped here, CI runs them.
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
# copy pom.xml first: the dependency download is cached until pom.xml changes
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q -DskipTests package

# ---- Stage 2: small runtime image (Java 17 JRE only, no Maven, no source code)
FROM eclipse-temurin:17-jre
ENV TZ=Asia/Kolkata
WORKDIR /app
# run as a normal user, not root; the app writes logs/app.log
RUN useradd --system --uid 1001 app && mkdir /app/logs && chown app /app/logs
COPY --from=build /build/target/*.jar /app/app.jar
USER app
EXPOSE 8081
# use at most 65% of the container memory for the Java heap (the rest is for the JVM itself)
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=65", "-jar", "/app/app.jar"]
