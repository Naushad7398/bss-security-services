FROM maven:3.10-eclipse-temurin-26 AS build

WORKDIR /workspace

COPY settings.xml /workspace/settings.xml
COPY pom.xml .

RUN mvn -s /workspace/settings.xml -B -ntp dependency:go-offline

COPY src ./src

RUN mvn -s /workspace/settings.xml -B -ntp clean package -DskipTests

FROM eclipse-temurin:26-jre

WORKDIR /app

ENV JAVA_OPTS=""

COPY --from=build /workspace/target/*.jar /app/app.jar

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]