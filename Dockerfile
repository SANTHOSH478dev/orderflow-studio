# ---- Stage 1: Build WAR with Maven & Java 17 ----
FROM maven:3.9.9-eclipse-temurin-17 AS builder
WORKDIR /build

COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B clean package -DskipTests

# ---- Stage 2: Runtime on Apache Tomcat 10.1 (Java 17) ----
FROM tomcat:10.1-jdk17-temurin

# Install curl for healthchecks and download Azure Monitor OpenTelemetry Java Agent 3.7.10
RUN apt-get update && apt-get install -y --no-install-recommends curl ca-certificates \
    && rm -rf /var/lib/apt/lists/* \
    && mkdir -p /opt/azure \
    && curl -fsSL -o /opt/azure/applicationinsights-agent-3.7.10.jar \
       https://github.com/microsoft/ApplicationInsights-Java/releases/download/3.7.10/applicationinsights-agent-3.7.10.jar

# Copy Application Insights agent config and Tomcat setenv.sh
COPY azure/applicationinsights.json /opt/azure/applicationinsights.json
COPY azure/setenv.sh /usr/local/tomcat/bin/setenv.sh
RUN chmod +x /usr/local/tomcat/bin/setenv.sh

# Remove default Tomcat webapps and deploy OrderPulse as ROOT.war
RUN rm -rf /usr/local/tomcat/webapps/*
COPY --from=builder /build/target/orderpulse.war /usr/local/tomcat/webapps/ROOT.war

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=30s --retries=3 \
    CMD sh -c 'curl -fsS "http://localhost:${PORT:-8080}/health" || exit 1'

CMD ["sh", "-c", "if [ -n \"$PORT\" ] && [ \"$PORT\" != \"8080\" ]; then sed -i \"s/port=\\\"8080\\\"/port=\\\"$PORT\\\"/\" /usr/local/tomcat/conf/server.xml; fi && exec catalina.sh run"]
