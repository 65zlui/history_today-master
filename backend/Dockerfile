# Stage 1: Build JAR + Layered Extraction + AppCDS Bytecode Archive
FROM eclipse-temurin:17-jdk-alpine AS builder
WORKDIR /workspace

COPY gradlew settings.gradle build.gradle ./
COPY gradle ./gradle
RUN chmod +x gradlew && ./gradlew --no-daemon dependencies || true

COPY src ./src
RUN ./gradlew --no-daemon bootJar -x test

WORKDIR /app
RUN cp /workspace/build/libs/app.jar ./app.jar \
    && java -Djarmode=tools -jar app.jar extract --layers --launcher --destination extracted \
    && mkdir -p runtime \
    && cp -R extracted/dependencies/. runtime/ \
    && cp -R extracted/spring-boot-loader/. runtime/ \
    && cp -R extracted/snapshot-dependencies/. runtime/ \
    && cp -R extracted/application/. runtime/ \
    && cd runtime \
    && java -XX:ArchiveClassesAtExit=/app/application.jsa -Dspring.context.exit=onRefresh org.springframework.boot.loader.launch.JarLauncher || true

# Stage 2: Minimal JRE Runtime with AppCDS + GC/JIT Tuning
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

COPY --from=builder /app/runtime/ ./
COPY --from=builder /app/application.jsa ./application.jsa
COPY entrypoint.sh ./entrypoint.sh
RUN chmod +x entrypoint.sh

ENV PORT=9000
ENV JVM_PROFILE=serverless
EXPOSE 9000

ENTRYPOINT ["./entrypoint.sh"]
