FROM eclipse-temurin:25-jdk AS build

WORKDIR /workspace

COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw
RUN ./mvnw -q -DskipTests dependency:go-offline

COPY src src
RUN ./mvnw -q -DskipTests clean package

FROM eclipse-temurin:25-jre AS runtime

RUN useradd --system --uid 10001 --create-home appuser

WORKDIR /app

COPY --from=build /workspace/target/clicktotranslate-*.jar /app/app.jar

USER 10001

EXPOSE 8080

ENV SPRING_CONFIG_ADDITIONAL_LOCATION=optional:file:/config/

ENTRYPOINT ["java", "--enable-preview", "-jar", "/app/app.jar"]
